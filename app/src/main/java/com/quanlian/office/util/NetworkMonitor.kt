package com.quanlian.office.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest

/**
 * 简单的网络状态监听：只观察“是否有可用网络”，用于错误页提示与自动重试。
 */
class NetworkMonitor(context: Context, private val onAvailable: () -> Unit, private val onLost: () -> Unit) {
    private val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private var registered = false
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            onAvailable()
        }
        override fun onLost(network: Network) {
            if (!isOnline()) onLost()
        }
    }

    fun isOnline(): Boolean {
        return try {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    fun start() {
        if (registered) return
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            registered = true
        } catch (e: Exception) {
            // 忽略：部分定制系统可能限制回调注册，不影响主流程
        }
    }

    fun stop() {
        if (!registered) return
        try {
            cm.unregisterNetworkCallback(callback)
        } catch (e: Exception) {
        }
        registered = false
    }
}
