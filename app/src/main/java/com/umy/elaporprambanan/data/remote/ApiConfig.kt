package com.umy.elaporprambanan.data.remote

object ApiConfig {
    // Mode 1: Local Mobile Hotspot / Wi-Fi saat demo ujian (sesuaikan IP laptop server)
    private const val LOCAL_HOTSPOT_URL = "http://192.168.43.100:3000/api/"
    // Mode 2: Cloud Hosting (Railway / Render)
    private const val CLOUD_BASE_URL = "https://api-elapor-prambanan.up.railway.app/api/"

    var isLocalDemoMode: Boolean = true

    fun getBaseUrl(): String = if (isLocalDemoMode) LOCAL_HOTSPOT_URL else CLOUD_BASE_URL
}