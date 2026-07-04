package com.example.shixun

import android.app.Application
import com.example.shixun.ai.WeatherService
import com.example.shixun.speech.IFlytekRecognizerHelper

class ShiXunApp : Application() {
    override fun onCreate() {
        super.onCreate()
        IFlytekRecognizerHelper.initSdk(
            app = this,
            appId = "c4aa2c81",
            apiKey = "f2be71730499b6fa24291db4a8bf9150",
            apiSecret = "MWYwNjg0NTM4MDE4MzRlNjhlOGIxZDRi"
        )
        WeatherService.configure("5b71422b8fe9ec54")
    }
}
