package com.quanlian.office.util

import android.content.Context
import android.net.Uri
import com.quanlian.office.BuildConfig

/**
 * 应用级配置存储。服务器地址可在设置页修改；默认值来自构建参数（gradle.properties）。
 */
object AppPrefs {
    private const val PREF = "quanlian_office_prefs"
    private const val KEY_SERVER = "server_url"

    fun defaultServer(): String = BuildConfig.DEFAULT_SERVER_URL.trimEnd('/')

    fun getServerUrl(context: Context): String {
        val saved = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_SERVER, null)
        return if (saved.isNullOrBlank()) defaultServer() else saved
    }

    fun setServerUrl(context: Context, url: String) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_SERVER, url.trimEnd('/')).apply()
    }

    /** 入口地址：{server}/mobile/ */
    fun startUrl(context: Context): String {
        val base = getServerUrl(context)
        val path = if (BuildConfig.DEFAULT_ENTRY_PATH.startsWith("/")) BuildConfig.DEFAULT_ENTRY_PATH else "/" + BuildConfig.DEFAULT_ENTRY_PATH
        return base + path
    }

    /** 校验并规范化服务器地址：必须为 https，去除末尾斜杠与路径。 */
    fun normalizeServer(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val uri = Uri.parse(trimmed)
            if (!"https".equals(uri.scheme, ignoreCase = true)) return null
            val host = uri.host ?: return null
            if (host.isBlank()) return null
            val port = if (uri.port > 0) ":${uri.port}" else ""
            "https://$host$port"
        } catch (e: Exception) {
            null
        }
    }

    fun isTrustedHost(context: Context, host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val configured = Uri.parse(getServerUrl(context)).host ?: return false
        return host.equals(configured, ignoreCase = true)
    }
}
