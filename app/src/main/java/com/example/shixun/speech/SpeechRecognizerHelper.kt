package com.example.shixun.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * 封装 Android 内置 SpeechRecognizer 的语音识别助手。
 *
 * 国产手机（vivo/OPPO/华为等）上程序化 API 可能因语音服务未绑定而失败，
 * 此时应降级使用 RecognizerIntent 系统弹窗方式。
 *
 * 使用方式：
 * ```
 * val helper = SpeechRecognizerHelper(context)
 * helper.onPartialResult = { text -> /* 实时显示 */ }
 * helper.onFinalResult  = { text -> /* 得到最终文本 */ }
 * helper.onError = { msg, needsFallback -> /* 若 needsFallback=true 则用系统弹窗 */ }
 * helper.startListening()
 * ```
 */
class SpeechRecognizerHelper(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var _isListening = false
    private var errorRetries = 0

    /** 是否正在收音 */
    val isListening: Boolean get() = _isListening

    /** 实时部分识别结果（边说边返回） */
    var onPartialResult: ((String) -> Unit)? = null

    /** 最终识别结果 */
    var onFinalResult: ((String) -> Unit)? = null

    /** 识别错误。第二参数 needsFallback=true 时建议降级为系统语音弹窗 */
    var onError: ((message: String, needsFallback: Boolean) -> Unit)? = null

    /** 收音开始 */
    var onListeningStarted: (() -> Unit)? = null

    /** 收音结束（无声超时或手动停止） */
    var onListeningStopped: (() -> Unit)? = null

    // ─── Public API ────────────────────────────────────────

    fun startListening() {
        if (_isListening) return
        if (!isAvailable(context)) {
            onError?.invoke("此设备不支持语音识别", false)
            return
        }

        _isListening = true
        errorRetries = 0

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
        }

        tryCreateAndStart(intent)
    }

    private fun tryCreateAndStart(intent: Intent) {
        try {
            recognizer?.destroy()
            val created = SpeechRecognizer.createSpeechRecognizer(context)
            if (created == null) {
                _isListening = false
                onError?.invoke("语音服务未就绪，请确认已授予麦克风权限", true)
                return
            }
            recognizer = created
            created.setRecognitionListener(listener)
            created.startListening(intent)
        } catch (_: Throwable) {
            _isListening = false
            onError?.invoke("语音服务未就绪，请确认已授予麦克风权限", true)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            onListeningStarted?.invoke()
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            // ERROR_CLIENT 在国产手机上常见于首次绑定语音服务失败，自动重试一次
            if (error == SpeechRecognizer.ERROR_CLIENT && errorRetries < 1) {
                errorRetries++
                recognizer?.cancel()
                recognizer?.destroy()
                tryCreateAndStart(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
                    }
                )
                return
            }

            _isListening = false
            onListeningStopped?.invoke()
            val (msg, needsFallback) = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "音频录制失败" to false
                SpeechRecognizer.ERROR_CLIENT ->
                    "语音引擎未绑定，请确认已授予麦克风权限" to true
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "缺少麦克风权限，请在设置中授权" to false
                SpeechRecognizer.ERROR_NETWORK ->
                    "语音识别需要网络连接" to false
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "语音识别网络超时" to false
                SpeechRecognizer.ERROR_NO_MATCH ->
                    "未识别到语音，请重试" to false
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    "语音引擎忙碌" to false
                SpeechRecognizer.ERROR_SERVER ->
                    "语音识别服务异常" to false
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "未检测到语音" to false
                else ->
                    "语音识别失败 (code=$error)" to true
            }
            onError?.invoke(msg, needsFallback)
        }

        override fun onResults(results: Bundle?) {
            _isListening = false
            onListeningStopped?.invoke()
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                onFinalResult?.invoke(matches[0])
            } else {
                onError?.invoke(                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       "未识别到语音", false)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                onPartialResult?.invoke(matches[0])
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun stopListening() {
        _isListening = false
        recognizer?.apply {
            stopListening()
            destroy()
        }
        recognizer = null
    }

    fun destroy() {
        _isListening = false
        recognizer?.apply {
            cancel()
            destroy()
        }
        recognizer = null
    }

    companion object {
        /**
         * 检测设备是否支持语音识别。
         * 兼容国产手机（vivo Jovi、小米小爱、华为语音、OPPO Breeno 等）。
         */
        fun isAvailable(context: Context): Boolean {
            // 方式1：RecognizerIntent 检测（兼容所有语音引擎）
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            val activities = context.packageManager.queryIntentActivities(intent, 0)
            if (activities.isNotEmpty()) return true

            // 方式2：Google SpeechRecognizer（有 Google 服务的设备）
            if (SpeechRecognizer.isRecognitionAvailable(context)) return true

            // 方式3：vivo / OPPO 等可能会走这里——尝试直接创建 recognizer 看看能不能用
            return try {
                val test = SpeechRecognizer.createSpeechRecognizer(context)
                test.destroy()
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
