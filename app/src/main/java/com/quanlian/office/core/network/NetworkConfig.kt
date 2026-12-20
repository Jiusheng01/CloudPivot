package com.quanlian.office.core.network

import java.util.concurrent.TimeUnit

/**
 * 网络层配置（P2 基础架构）。
 * 仅承载已验证的云枢移动端接口约定：
 * - 业务接口 URL = {server}/api + 模块路径（模块路径以 /api 开头，实际为 /api/api/...）
 * - 认证中心 = {server}/user/...
 * 所有数值为保守默认值，可按需覆盖；不含任何凭据。
 */
data class NetworkConfig(
    val serverUrl: String,
    val connectTimeoutMs: Long = 10_000,
    val readTimeoutMs: Long = 15_000,
    val writeTimeoutMs: Long = 15_000,
    val callTimeoutMs: Long = 30_000,
) {
    /** 业务 API 前缀：{server}/api（云枢 config.js apiHost 口径）。 */
    val apiBaseUrl: String get() = serverUrl.trimEnd('/') + "/api"

    /** 拼接业务接口路径：传入以 /api 开头的模块路径（如 /api/runtime/app/list_apps）。 */
    fun apiPath(modulePath: String): String = apiBaseUrl + (if (modulePath.startsWith("/")) modulePath else "/$modulePath")

    companion object {
        fun default(serverUrl: String) = NetworkConfig(serverUrl = serverUrl)
    }
}
