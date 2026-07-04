package com.example.shixun.model

data class DeviceState(
    val led1: Boolean = false,
    val led2: Boolean = false,
    val led3: Boolean = false,
    val led4: Boolean = false,
    val alarm: Boolean = false,
    val body: Boolean = false,
    val temp: Int = 0,
    val hum: Int = 0,
    val light: Int = 0,
    val statusText: String = "未连接",
    val lastMessage: String = "等待数据",
)
