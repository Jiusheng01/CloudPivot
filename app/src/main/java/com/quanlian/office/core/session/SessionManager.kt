package com.quanlian.office.core.session

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import com.quanlian.office.util.AppPrefs

/**
 * 会话状态（只读快照，不含任何凭据明文）。
 * 判定口径沿用项目红线：**不凭 URL/标题/Cookie 判断登录**，以真实接口 errcode 为准。
 */
sealed class SessionState {
    data object Unknown : SessionState()
    data object Authenticated : SessionState()
    data object Expired : SessionState()
    data object LoggedOut : SessionState()
}

/**
 * SessionManager（P2 基础架构，8.2）。
 *
 * 认证方式以**已验证实现**为准（AUTH-SESSION-VALIDATION.md）：
 * - 会话载体 = WebView localStorage.token（Bearer）+ corpId + refresh_token + expireTime；Cookie 同时存在；
 * - 原生侧不读写 Token：原生 API 请求的凭据由 WebView 侧（桥/适配器）内存提供，本类只聚合判定与清理；
 * - 不持久化凭据、不输出到日志、不扩大访问范围。
 *
 * 本轮（无登录态）仅落地：接口有效性判定、退出清理动作。Token 桥接注入在取得合法会话与安全评审后再接。
 */
class SessionManager(private val context: Context) {

    @Volatile
    var state: SessionState = SessionState.Unknown
        private set

    /** 监听会话失效（401/退出），供 UI/导航层统一处理。 */
    private val listeners = mutableListOf<(SessionState) -> Unit>()

    fun addListener(listener: (SessionState) -> Unit) {
        listeners.add(listener)
    }

    private fun transition(newState: SessionState) {
        state = newState
        listeners.forEach { it(newState) }
    }

    /**
     * 由网络层上报业务结果，统一映射会话状态：
     * - ApiResult.AuthExpired → Expired（触发统一过期处理）；
     * - ApiResult.Success/Empty → Authenticated。
     */
    fun onApiResult(result: com.quanlian.office.core.network.ApiResult<*>) {
        when (result) {
            is com.quanlian.office.core.network.ApiResult.AuthExpired -> transition(SessionState.Expired)
            is com.quanlian.office.core.network.ApiResult.Success<*>,
            is com.quanlian.office.core.network.ApiResult.Empty,
            -> if (state != SessionState.Authenticated) transition(SessionState.Authenticated)
            else -> Unit
        }
    }

    /**
     * 退出并清除会话（与 SettingsActivity v0.2.1 已验证行为一致）：
     * 清 Cookie + WebStorage + WebView 历史/缓存；不删除应用数据。
     * 需在主线程调用（CookieManager/WebStorage 限制）。
     */
    fun clearSession(webView: WebView?) {
        try {
            CookieManager.getInstance().apply {
                removeAllCookies(null)
                flush()
            }
            WebStorage.getInstance().deleteAllData()
            webView?.apply {
                clearCache(true)
                clearHistory()
                clearFormData()
            }
            transition(SessionState.LoggedOut)
        } catch (e: Exception) {
            android.util.Log.w(TAG, "clearSession failed", e)
        }
    }

    /** 服务器地址变化时判定入口是否需要重载（复用 AppPrefs 口径）。 */
    fun startUrl(): String = AppPrefs.startUrl(context)

    companion object {
        private const val TAG = "CpSession"
    }
}
