package com.quanlian.office.core.network

import kotlinx.serialization.Serializable

/**
 * 云枢统一响应包裹结构（已验证口径）：
 * `{ errcode, errmsg, data, traceId }`。
 * errcode=0 为成功；任意非零 errcode 一律不视为成功（401/40005/10005/50000 等，见 API-VALIDATION-REPORT.md）。
 */
@Serializable
data class CpEnvelope<T>(
    val errcode: Int? = null,
    val errmsg: String? = null,
    val data: T? = null,
    val traceId: String? = null,
)

/**
 * 统一接口结果。设计约束：
 * 1) 成功、空数据、HTTP 401、HTTP 403、HTTP 5xx、业务 errcode、超时、断网、JSON 结构变化九类必须可区分；
 * 2) 任意非零 errcode 不得映射为 Success；
 * 3) 不携带原始响应体，避免敏感字段进入上层。
 */
sealed class ApiResult<out T> {
    /** errcode=0 且 data 可解析为 T。 */
    data class Success<T>(val data: T, val traceId: String? = null) : ApiResult<T>()

    /** errcode=0 且 data 为 null（或列表接口返回空数组时由调用方显式判定）。 */
    data object Empty : ApiResult<Nothing>()

    /** HTTP 401 / errcode=401：会话失效。 */
    data class AuthExpired(val httpCode: Int, val errcode: Int?, val message: String? = null) : ApiResult<Nothing>()

    /** HTTP 403 或 errcode=40005：无权限。 */
    data class Forbidden(val httpCode: Int, val errcode: Int?, val message: String? = null) : ApiResult<Nothing>()

    /** HTTP 5xx 或 errcode=50000：服务端异常。 */
    data class ServerError(val httpCode: Int?, val errcode: Int?, val message: String? = null) : ApiResult<Nothing>()

    /** HTTP 4xx（401/403 之外）或业务参数类 errcode（10005/10009/40007 等）。 */
    data class ClientError(val httpCode: Int?, val errcode: Int?, val message: String? = null) : ApiResult<Nothing>()

    /** 请求超时。 */
    data class Timeout(val message: String? = null) : ApiResult<Nothing>()

    /** 网络不可达/断开。 */
    data class Offline(val message: String? = null) : ApiResult<Nothing>()

    /** JSON 结构变化 / 解析失败（响应可能仍是 200，但结构不符合预期）。 */
    data class SerializationError(val detail: String? = null) : ApiResult<Nothing>()
}
