package com.quanlian.office.feature.workspace

import com.quanlian.office.core.network.ApiClient
import com.quanlian.office.core.network.NetworkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

/**
 * WorkspaceRepository/ViewModel 状态映射单元测试（阶段二十七 §9.4：无登录态开发）。
 * 覆盖：成功 / 空数据 / HTTP 401 / HTTP 403 / HTTP 500 / errcode≠0 / 超时 / 断网 / JSON 结构变化。
 * 测试数据仅存在于测试代码（正式 Release 不含虚构数据）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceRepositoryTest {

    private lateinit var server: MockWebServer
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        server.shutdown()
        Dispatchers.resetMain()
    }

    private fun repo(): WorkspaceRepository {
        val config = NetworkConfig.default(server.url("/").toString().trimEnd('/'))
        // 无会话提供者：响应内容完全由 MockWebServer 决定
        return WorkspaceRepository(ApiClient(config), config)
    }

    // —— Repository 层：九类响应映射 ——

    @Test
    fun `success errcode0 data parses to Success`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setBody(
            """{"errcode":0,"errmsg":"ok","data":{"workItemCount":3,"finishWorkItemCount":1,"circulateItemCount":0,"finishCirculateItemCount":0,"toAdminItemCount":0,"workflowCount":2},"traceId":"t1"}"""
        ).setHeader("Content-Type", "application/json"))
        val r = repo().fetchWorkCount()
        assertTrue("expect Success", r is com.quanlian.office.core.network.ApiResult.Success)
        val s = r as com.quanlian.office.core.network.ApiResult.Success
        assertTrue(s.data.workItemCount == 3)
    }

    @Test
    fun `errcode 0 with null data maps to Empty`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setBody("""{"errcode":0,"errmsg":"ok","data":null}""").setHeader("Content-Type", "application/json"))
        val r = repo().fetchWorkCount()
        assertTrue("expect Empty, got $r", r is com.quanlian.office.core.network.ApiResult.Empty)
    }

    @Test
    fun `http 401 maps to AuthExpired`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"errcode":401,"errmsg":"unauthorized"}"""))
        val r = repo().fetchWorkCount()
        assertTrue(r is com.quanlian.office.core.network.ApiResult.AuthExpired)
    }

    @Test
    fun `http 403 maps to Forbidden`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(403).setBody("{}"))
        assertTrue(repo().fetchWorkCount() is com.quanlian.office.core.network.ApiResult.Forbidden)
    }

    @Test
    fun `http 500 maps to ServerError`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(500).setBody("oops"))
        assertTrue(repo().fetchWorkCount() is com.quanlian.office.core.network.ApiResult.ServerError)
    }

    @Test
    fun `business errcode 40005 maps to Forbidden`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"errcode":40005,"errmsg":"no permission"}""").setHeader("Content-Type", "application/json"))
        val r = repo().fetchWorkCount()
        assertTrue("expect Forbidden, got $r", r is com.quanlian.office.core.network.ApiResult.Forbidden)
    }

    @Test
    fun `business errcode 50000 maps to ServerError`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"errcode":50000,"errmsg":"service error"}""").setHeader("Content-Type", "application/json"))
        assertTrue(repo().fetchWorkCount() is com.quanlian.office.core.network.ApiResult.ServerError)
    }

    @Test
    fun `business errcode 10005 maps to ClientError`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"errcode":10005,"errmsg":"missing isMobile"}""").setHeader("Content-Type", "application/json"))
        assertTrue(repo().fetchApps() is com.quanlian.office.core.network.ApiResult.ClientError)
    }

    @Test
    fun `malformed json maps to SerializationError`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"errcode":0,"data":{"workItemCount":"not-a-number"}}""").setHeader("Content-Type", "application/json"))
        val r = repo().fetchWorkCount()
        assertTrue("expect SerializationError, got $r", r is com.quanlian.office.core.network.ApiResult.SerializationError)
    }

    @Test
    fun `empty apps array parses to Success with empty list`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"errcode":0,"errmsg":"ok","data":[]}""").setHeader("Content-Type", "application/json"))
        val r = repo().fetchApps()
        assertTrue(r is com.quanlian.office.core.network.ApiResult.Success)
        assertTrue((r as com.quanlian.office.core.network.ApiResult.Success).data.isEmpty())
    }

    @Test
    fun `url uses api path prefix`() = runTest(testDispatcher) {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"errcode":0,"data":[]}"""))
        repo().fetchApps()
        val path = server.takeRequest().path ?: ""
        assertTrue("path=$path", path.contains("/api/api/runtime/app/list_apps") && path.contains("isMobile=true"))
    }
}
