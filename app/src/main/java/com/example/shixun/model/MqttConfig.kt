package com.example.shixun.model

/**
 * OneNET HTTP API 配置。
 * @param token 设备鉴权 Token（用于 Authorization 头）
 * @param productId OneNET 产品 ID
 * @param deviceName OneNET 设备名称
 * @param pollIntervalMs 属性轮询间隔（毫秒）
 */
data class OneNetConfig(
    val token: String = "version=2018-10-31&res=products%2F7dKwb7hDCP%2Fdevices%2Ftset&et=1813804464&method=md5&sign=HCn9xnlyFW2gzgmR2aj36g%3D%3D",
    val productId: String = "7dKwb7hDCP",
    val deviceName: String = "tset",
    val pollIntervalMs: Long = 3000L,
) {
    val queryUrl: String
        get() = "https://iot-api.heclouds.com/thingmodel/query-device-property?product_id=$productId&device_name=$deviceName"

    val setUrl: String
        get() = "https://iot-api.heclouds.com/thingmodel/set-device-property"
}
