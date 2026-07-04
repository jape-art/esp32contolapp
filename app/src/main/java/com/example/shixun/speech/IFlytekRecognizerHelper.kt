package com.example.shixun.speech

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.iflytek.sparkchain.core.SparkChain
import com.iflytek.sparkchain.core.SparkChainConfig
import com.iflytek.sparkchain.core.asr.ASR
import com.iflytek.sparkchain.core.asr.AsrCallbacks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 基于科大讯飞 SparkChain SDK 的语音识别助手。
 * 所有耗时操作在后台线程执行，不阻塞主线程。
 *
 * API 签名与 [SpeechRecognizerHelper] 完全兼容，可直接替换使用。
 */
class IFlytekRecognizerHelper(private val context: Context) {

    companion object {
        private const val TAG = "IFlytekRecognizer"
        private const val SAMPLE_RATE = 16000
        private const val AUDIO_FRAME_SIZE = 1280 // 40ms 的 16kHz 16bit mono PCM

        /** SDK 是否已完成全局初始化 */
        private var sdkInitialized = false

        /**
         * 全局初始化 SparkChain SDK（在 Application.onCreate 中调用一次即可）。
         * @return true 初始化成功
         */
        fun initSdk(app: Context, appId: String, apiKey: String, apiSecret: String): Boolean {
            if (sdkInitialized) return true
            return try {
                val config = SparkChainConfig.builder()
                    .appID(appId)
                    .apiKey(apiKey)
                    .apiSecret(apiSecret)
                val ret = SparkChain.getInst().init(app.applicationContext, config)
                sdkInitialized = (ret == 0)
                Log.d(TAG, "SparkChain init -> $ret, success=$sdkInitialized")
                sdkInitialized
            } catch (e: Throwable) {
                Log.e(TAG, "SparkChain init 失败: ${e.message}", e)
                false
            }
        }

        /**
         * 检测设备是否支持语音识别。
         * 对于讯飞 SDK，只要初始化成功且设备有网络即视为可用。
         */
        fun isAvailable(context: Context): Boolean {
            return sdkInitialized
        }
    }

    // ─── 内部协程作用域 ─────────────────────────────────
    /** 主线程驱动的协程作用域，使用 SupervisorJob 避免单个失败影响全局 */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    /** 当前正在进行的初始化任务（用于取消） */
    private var initJob: Job? = null

    // ─── 状态（@Volatile 确保跨线程可见性）─────────────
    @Volatile
    private var asr: ASR? = null
    @Volatile
    private var audioRecord: AudioRecord? = null
    @Volatile
    private var _isListening = false
    @Volatile
    private var isRecording = false
    private var recordThread: Thread? = null

    /** 是否正在收音 */
    val isListening: Boolean get() = _isListening

    // ─── 回调 ──────────────────────────────────────────────
    var onPartialResult: ((String) -> Unit)? = null
    var onFinalResult: ((String) -> Unit)? = null
    var onError: ((message: String, needsFallback: Boolean) -> Unit)? = null
    var onListeningStarted: (() -> Unit)? = null
    var onListeningStopped: (() -> Unit)? = null

    // ─── ASR SDK 回调 ─────────────────────────────────────
    private val asrCallbacks = object : AsrCallbacks {

        override fun onResult(result: ASR.ASRResult?, usrTag: Any?) {
            if (result == null) return

            val text = result.bestMatchText?.trim() ?: ""
            val status = result.status

            Log.d(TAG, "onResult: status=$status text=\"$text\"")

            when (status) {
                0 -> {
                    // 会话开始，首次返回
                    onListeningStarted?.invoke()
                }
                1 -> {
                    // 中间结果 / 部分结果
                    if (text.isNotBlank()) {
                        onPartialResult?.invoke(text)
                    }
                }
                2 -> {
                    // 最终结果 — 语音识别结束
                    _isListening = false
                    isRecording = false
                    releaseAudioRecord()
                    onListeningStopped?.invoke()
                    onFinalResult?.invoke(text)
                }
            }
        }

        override fun onError(error: ASR.ASRError?, usrTag: Any?) {
            val code = error?.code ?: -1
            val msg = error?.errMsg ?: "语音识别失败 (code=$code)"
            Log.e(TAG, "onError: code=$code msg=$msg")

            _isListening = false
            isRecording = false
            releaseAudioRecord()
            onListeningStopped?.invoke()

            // 讯飞 SDK 错误码：11200 未授权，10105 网络超时，这些不需要 fallback
            val needsFallback = code != 11200 && code != 10105
            onError?.invoke(msg, needsFallback)
        }
    }

    // ─── Public API ────────────────────────────────────────

    /**
     * 开始语音识别（异步，不阻塞主线程）。
     * ASR 建连和 AudioRecord 初始化迁移到 [Dispatchers.IO] 执行，
     * 主线程仅负责状态标记和回调派发，确保点击响应即时流畅。
     *
     * 调用前需确保已授予 RECORD_AUDIO 权限。
     */
    fun startListening() {
        if (_isListening) {
            Log.w(TAG, "startListening: 已经在收音中")
            return
        }
        if (!sdkInitialized) {
            onError?.invoke("语音引擎未初始化，请检查 AppID 配置", false)
            return
        }

        // 立即标记为"正在收听"并通知 UI，确保点击即响应
        _isListening = true
        onListeningStarted?.invoke()

        // 取消上一次未完成的初始化（防止资源泄漏）
        initJob?.cancel()
        initJob = scope.launch {
            try {
                // ── 后台线程：ASR 创建、配置、建连 ──
                val recognizer = withContext(Dispatchers.IO) {
                    asr?.stop(true)
                    asr = null

                    val r = ASR()
                    r.language("zh_cn")
                    r.domain("iat")     // iat = 听写（语音转文字）
                    r.accent("mandarin")
                    r.ptt(true)          // 开启标点符号
                    r.vadEnable(true)    // 服务端语音端点检测
                    r.vadEos(2000)       // 尾点静默超时 2 秒

                    r.registerCallbacks(asrCallbacks)

                    // start(null) 内部建立 WebSocket 连接，是主要卡顿点
                    val ret = r.start(null)
                    if (ret != 0) {
                        throw RuntimeException("语音识别启动失败 (code=$ret)")
                    }
                    r
                }
                asr = recognizer

                // ── 后台线程：AudioRecord 初始化 ──
                withContext(Dispatchers.IO) {
                    initAudioCapture()
                }

                // SDK 回调 status=0 会再次触发 onListeningStarted，但重复调用是幂等的
            } catch (e: CancellationException) {
                // stopListening() / destroy() 发起的取消 → 静默清理，不触发 onError
                cleanupAfterCancel()
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "startListening 异常: ${e.message}", e)
                _isListening = false
                withContext(Dispatchers.IO) {
                    releaseAudioRecord()
                    asr?.stop(true)
                    asr = null
                }
                onError?.invoke("语音识别启动失败: ${e.message}", true)
            }
        }
    }

    /**
     * 手动停止语音识别。
     * 如果在初始化阶段调用，会取消正在进行的协程并立即返回。
     * 正常停止后等待云端返回最终结果，通过 [onFinalResult] 回调返回。
     */
    fun stopListening() {
        // 如果初始化还在进行中，取消协程并恢复 UI 状态
        if (initJob?.isActive == true) {
            initJob?.cancel()
            _isListening = false
            onListeningStopped?.invoke()
            return
        }

        if (!_isListening) return
        _isListening = false
        isRecording = false

        // 停止录音
        releaseAudioRecord()

        // 通知云端音频结束（false = 等待服务端返回最终结果）
        asr?.stop(false)
        // stop(false) 会异步等云端最终结果，收到 status=2 后通过 onResult 回调
    }

    /**
     * 释放所有资源。
     * 在 Composable DisposableEffect 中调用。
     */
    fun destroy() {
        initJob?.cancel()
        stopListening()
        asr?.stop(true)
        asr = null
        scope.cancel()
    }

    // ─── 音频采集 ──────────────────────────────────────────

    /**
     * 初始化 AudioRecord 并启动采集线程。
     * **必须在后台线程（[Dispatchers.IO]）调用。**
     * @throws RuntimeException 初始化失败时抛出
     */
    private fun initAudioCapture() {
        val bufferSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (bufferSize <= 0) {
            throw RuntimeException("麦克风初始化失败 (bufferSize=$bufferSize)")
        }

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize * 2 // 双倍缓冲避免 underrun
        )

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            throw RuntimeException("麦克风初始化失败 (state=${record.state})")
        }

        audioRecord = record
        isRecording = true
        record.startRecording()

        recordThread = Thread({ audioCaptureLoop() }, "iflytek-audio-feed")
        recordThread?.start()
    }

    private fun audioCaptureLoop() {
        val buffer = ByteArray(AUDIO_FRAME_SIZE)
        val record = audioRecord ?: return
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)

        while (isRecording && _isListening) {
            try {
                val bytesRead = record.read(buffer, 0, AUDIO_FRAME_SIZE)
                if (bytesRead > 0) {
                    val chunk = if (bytesRead < AUDIO_FRAME_SIZE) {
                        buffer.copyOf(bytesRead)
                    } else {
                        buffer
                    }
                    asr?.write(chunk)
                }
            } catch (e: Exception) {
                Log.e(TAG, "音频采集异常: ${e.message}", e)
                break
            }
        }
    }

    private fun releaseAudioRecord() {
        recordThread?.interrupt()
        recordThread = null
        try {
            audioRecord?.let {
                if (it.state == AudioRecord.STATE_INITIALIZED) {
                    it.stop()
                }
                it.release()
            }
        } catch (_: Exception) {
            // 忽略释放时的异常
        }
        audioRecord = null
    }

    /** 协程取消时的清理（不触发 onError 回调） */
    private fun cleanupAfterCancel() {
        _isListening = false
        isRecording = false
        releaseAudioRecord()
        asr?.stop(true)
        asr = null
    }
}
