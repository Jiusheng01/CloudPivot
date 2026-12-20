package com.quanlian.office.core.network

import android.util.Log
import com.quanlian.office.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 统一日志拦截器：
 * - 仅 DEBUG 构建输出请求行/状态码/耗时，不输出请求头、Cookie、Token 或响应体；
 * - RELEASE 静默（杜绝认证信息/业务响应进入 logcat）；
 * - JVM 单元测试环境（无 Android runtime）同样静默。
 */
class LoggingInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val start = System.nanoTime()
        val request = chain.request()
        return try {
            val response = chain.proceed(request)
            if (loggingEnabled()) {
                Log.i(
                    TAG,
                    "api ${request.method} ${request.url.encodedPath} -> http ${response.code} " +
                        "${TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)}ms"
                )
            }
            response
        } catch (e: IOException) {
            if (loggingEnabled()) {
                Log.w(TAG, "api ${request.method} ${request.url.encodedPath} -> io ${e.javaClass.simpleName}")
            }
            throw e
        }
    }

    companion object {
        private const val TAG = "CpApi"

        /** DEBUG 且在 Android runtime 下才输出日志；JVM 单测无 Android runtime，Log 方法未 mock。 */
        private fun loggingEnabled(): Boolean = try {
            BuildConfig.DEBUG && android.os.Build.VERSION.SDK_INT > 0
        } catch (e: Throwable) {
            false
        }
    }
}
