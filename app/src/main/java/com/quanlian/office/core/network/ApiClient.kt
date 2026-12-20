package com.quanlian.office.core.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * ApiClient：云枢移动端业务接口统一 HTTP 客户端（P2 基础架构）。
 *
 * 约束（对应 docs/architecture/P2-NATIVE-ARCHITECTURE.md 8.1）：
 * - 不内置认证头；认证由 SessionProvider 在请求时提供（不落盘、不进入日志）；
 * - RELEASE 不输出请求头/响应体；
 * - 统一超时；TLS 校验沿用 OkHttp 默认（不关闭证书校验）。
 *
 * 认证头口径（来自 docs/research/api-validation/AUTH-SESSION-VALIDATION.md，已验证会话）：
 * - 业务接口：`Authorization: Bearer <token>`（localStorage.token）
 * - 组织头：`X-LowCode-Corpid: <corpId>`（localStorage.corpId）
 * - `/user/logout` 特例使用 `Authentication` 头（由 SessionManager 处理，不在本客户端默认逻辑内）
 */
class ApiClient(
    config: NetworkConfig,
    private val sessionProvider: SessionProvider? = null,
) {
    /** 会话凭据提供者：仅内存读取，实现方不得持久化或写日志。 */
    interface SessionProvider {
        /** @return Bearer token；null 表示当前无有效会话（不发认证请求）。 */
        fun bearerToken(): String?

        /** @return 组织 ID（X-LowCode-Corpid）；可为 null。 */
        fun corpId(): String?
    }

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        explicitNulls = false
        coerceInputValues = true
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(config.connectTimeoutMs, TimeUnit.MILLISECONDS)
        .readTimeout(config.readTimeoutMs, TimeUnit.MILLISECONDS)
        .writeTimeout(config.writeTimeoutMs, TimeUnit.MILLISECONDS)
        .callTimeout(config.callTimeoutMs, TimeUnit.MILLISECONDS)
        .addInterceptor { chain ->
            val rb = chain.request().newBuilder()
            val token = sessionProvider?.bearerToken()
            if (!token.isNullOrBlank()) {
                rb.header("Authorization", "Bearer $token")
            }
            val corp = sessionProvider?.corpId()
            if (!corp.isNullOrBlank()) {
                rb.header("X-LowCode-Corpid", corp)
            }
            chain.proceed(rb.build())
        }
        .addInterceptor(LoggingInterceptor())
        .build()

    /** 直接暴露底层客户端（供会话层/logout 等特殊头请求复用）。 */
    fun raw(): OkHttpClient = client

    /**
     * 同步 GET 并解析为云枢统一包裹响应。
     * 映射规则见 [ApiResult]：任意非零 errcode 不映射为 Success。
     */
    fun <T> getEnvelope(
        url: String,
        deserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): ApiResult<T> = executeEnvelope(
        requestBuilder = { it.get().url(url) },
        deserializer = deserializer,
    )

    /**
     * 同步 POST（JSON 体）并解析为云枢统一包裹响应。
     */
    fun <T> postEnvelope(
        url: String,
        jsonBody: String,
        deserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): ApiResult<T> = executeEnvelope(
        requestBuilder = { it.post(okhttp3.RequestBody.create("application/json; charset=utf-8".toMediaTypeOrNull(), jsonBody)).url(url) },
        deserializer = deserializer,
    )

    private fun <T> executeEnvelope(
        requestBuilder: (okhttp3.Request.Builder) -> okhttp3.Request.Builder,
        deserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): ApiResult<T> {
        val response: okhttp3.Response
        try {
            val request = requestBuilder(okhttp3.Request.Builder()).build()
            response = client.newCall(request).execute()
        } catch (e: java.net.SocketTimeoutException) {
            return ApiResult.Timeout(e.message)
        } catch (e: IOException) {
            return ApiResult.Offline(e.message)
        }
        response.use { resp ->
            val httpCode = resp.code
            val bodyText = try {
                resp.body?.string()
            } catch (e: IOException) {
                null
            }
            if (bodyText.isNullOrBlank()) {
                return httpError(resp, httpCode, null)
            }
            // 先按包裹结构解析 errcode；HTTP 200 也可能带非零 errcode
            val envelope = try {
                json.decodeFromString(CpEnvelope.serializer(kotlinx.serialization.json.JsonElement.serializer()), bodyText)
            } catch (e: Exception) {
                return if (httpCode >= 400) httpError(resp, httpCode, null) else ApiResult.SerializationError("envelope parse failed: ${e.message?.take(120)}")
            }
            val errcode = envelope.errcode
            if (httpCode in 200..299 && errcode == 0) {
                if (envelope.data == null || envelope.data is kotlinx.serialization.json.JsonNull) return ApiResult.Empty
                @Suppress("UNCHECKED_CAST")
                val element = envelope.data as kotlinx.serialization.json.JsonElement
                return try {
                    ApiResult.Success(json.decodeFromJsonElement(deserializer, element), envelope.traceId)
                } catch (e: Exception) {
                    ApiResult.SerializationError("data parse failed: ${e.message?.take(160)}")
                }
            }
            return mapBusinessError(httpCode, errcode, envelope.errmsg)
        }
    }

    private fun httpError(resp: okhttp3.Response, httpCode: Int, errcode: Int?): ApiResult<Nothing> = when {
        httpCode == 401 -> ApiResult.AuthExpired(httpCode, errcode)
        httpCode == 403 -> ApiResult.Forbidden(httpCode, errcode)
        httpCode >= 500 -> ApiResult.ServerError(httpCode, errcode)
        else -> ApiResult.ClientError(httpCode, errcode)
    }

    /**
     * 错误映射：HTTP 状态语义优先（401/403/5xx），云枢业务 errcode 语义兜底（401/40005/50000）。
     * 两者均未命中时归入 ClientError（含 10005/10009/40007 等参数类 errcode 与其它 4xx）。
     */
    private fun mapBusinessError(httpCode: Int, errcode: Int?, errmsg: String?): ApiResult<Nothing> = when {
        httpCode == 401 || errcode == 401 -> ApiResult.AuthExpired(httpCode, errcode, errmsg)
        httpCode == 403 || errcode == 40005 -> ApiResult.Forbidden(httpCode, errcode, errmsg)
        httpCode >= 500 || errcode == 50000 -> ApiResult.ServerError(httpCode, errcode, errmsg)
        else -> ApiResult.ClientError(httpCode, errcode, errmsg)
    }
}
