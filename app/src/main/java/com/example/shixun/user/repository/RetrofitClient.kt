package com.example.shixun.user.repository

import com.example.shixun.user.api.UserApi
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit 客户端单例。
 * 默认连接地址 http://10.0.2.2:8080 （Android 模拟器访问宿主机 localhost）。
 * 真机调试时需改为电脑的局域网 IP。
 */
object RetrofitClient {

    /** 服务器地址 */
    private var _baseUrl: String = "http://10.201.97.215:8080/"

    val baseUrl: String get() = _baseUrl

    /** 缓存的最新 Token，拦截器从中读取 */
    var cachedToken: String? = null

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val tokenInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder().apply {
            cachedToken?.let { addHeader("Authorization", "Bearer $it") }
            addHeader("Content-Type", "application/json")
        }.build()
        chain.proceed(request)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .addInterceptor(tokenInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    private var retrofit: Retrofit = createRetrofit()
    private var _api: UserApi = retrofit.create(UserApi::class.java)

    val api: UserApi get() = _api

    /** 动态修改服务器地址 */
    fun setBaseUrl(url: String) {
        _baseUrl = url.trimEnd('/') + "/"
        retrofit = createRetrofit()
        _api = retrofit.create(UserApi::class.java)
    }

    private fun createRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl(_baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
