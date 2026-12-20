package com.quanlian.office.core.navigation

import android.net.Uri

/**
 * Native-Web 统一导航（P2 8.3）。
 *
 * 设计约束：
 * - TrustedOriginPolicy：可信域名单一来源（AppPrefs.isTrustedHost 口径），不做模糊匹配；
 * - NativeRoute 只允许已验证能力进入；WebRoute 指向官方 H5；
 * - RouteDispatcher 纯函数判定，不持有 Activity/WebView 引用，便于单测。
 */

/** 目标路由。 */
sealed class Route {
    /** 原生路由（仅已验证能力，由调用方给出具体页面语义）。 */
    data class Native(val name: String) : Route()

    /** Web 路由：官方 H5 地址（https + 可信域）。 */
    data class Web(val url: String) : Route()

    /** 无法安全处理的目标（不可信外链等）。 */
    data object Blocked : Route()
}

/** 路由判定结果。 */
sealed class NavigationResult {
    /** 原生页面导航（navController 导航到 name）。 */
    data class ToNative(val name: String) : NavigationResult()

    /** WebView 加载目标（复用现有单 WebView 容器，不新建 WebView）。 */
    data class ToWeb(val url: String, val isExternal: Boolean = false) : NavigationResult()

    /** 拦截（不可信目标/非法 scheme），不产生任何导航。 */
    data class Rejected(val reason: String) : NavigationResult()
}

/**
 * 可信来源策略：与 MainActivity/AppPrefs 保持一致的白名单判断，不引入新的信任规则。
 * 注意：请求头启发式（Sec-Fetch-Dest/Accept）属于子框架文档拦截的工程手段，**不是**完整来源安全保证（F-05 口径）。
 */
class TrustedOriginPolicy(private val isTrustedHost: (String?) -> Boolean) {
    fun isTrustedUrl(url: String): Boolean = try {
        val uri = Uri.parse(url)
        uri.scheme?.lowercase() == "https" && isTrustedHost(uri.host)
    } catch (e: Exception) {
        false
    }
}

/**
 * 路由分发器：把「目标描述」映射为 [NavigationResult]。
 * 不持有 Android 组件引用；宿主层（NativeDemoApp/MainActivity）负责真正执行。
 */
class RouteDispatcher(trustedOriginPolicy: TrustedOriginPolicy) {

    private val trusted = trustedOriginPolicy

    /**
     * @param target 目标路由
     * @return 导航结果；Web 目标必须 https+可信域，否则 Rejected（不可信外链不弹外部浏览器——沿用壳安全口径）。
     */
    fun dispatch(target: Route): NavigationResult = when (target) {
        is Route.Native -> NavigationResult.ToNative(target.name)
        is Route.Web -> {
            if (trusted.isTrustedUrl(target.url)) {
                NavigationResult.ToWeb(target.url)
            } else {
                NavigationResult.Rejected("untrusted or non-https target: ${target.url.take(80)}")
            }
        }
        is Route.Blocked -> NavigationResult.Rejected("blocked route")
    }
}
