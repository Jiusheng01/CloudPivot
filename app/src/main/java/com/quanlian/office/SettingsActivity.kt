package com.quanlian.office

import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.quanlian.office.util.AppPrefs

/**
 * 设置页：服务器地址（可配置）、清除缓存、退出登录（清除 Cookie/本地存储）、关于。
 * 不展示也不保存任何账号密码。
 */
class SettingsActivity : AppCompatActivity() {

    companion object {
        /** 设置页内已清除登录会话，返回主界面后需回到登录页。 */
        const val RESULT_SESSION_CLEARED = 100
    }

    private lateinit var serverInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        serverInput = findViewById(R.id.serverInput)
        serverInput.setText(AppPrefs.getServerUrl(this))
        serverInput.setSelection(serverInput.text.length)
        // 修复：占位符 %1$s 需在代码中格式化，否则界面会直接显示字面量
        findViewById<TextView>(R.id.serverTip).text =
            getString(R.string.server_tip, AppPrefs.defaultServer())

        findViewById<MaterialButton>(R.id.saveServerButton).setOnClickListener { saveServer() }
        findViewById<MaterialButton>(R.id.clearCacheButton).setOnClickListener { clearCache() }
        findViewById<MaterialButton>(R.id.clearCookiesButton).setOnClickListener { confirmClearSession() }
        findViewById<MaterialButton>(R.id.aboutButton).setOnClickListener {
            startActivity(android.content.Intent(this, AboutActivity::class.java))
        }
        findViewById<TextView>(R.id.versionText).text = getString(R.string.about_version, BuildConfig.VERSION_NAME)
    }

    private fun saveServer() {
        val normalized = AppPrefs.normalizeServer(serverInput.text.toString())
        if (normalized == null) {
            serverInput.error = getString(R.string.server_invalid)
            return
        }
        AppPrefs.setServerUrl(this, normalized)
        Toast.makeText(this, R.string.server_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun clearCache() {
        try {
            WebView(this).clearCache(true)
            cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            Toast.makeText(this, R.string.clear_cache_done, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, R.string.clear_cache_done, Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmClearSession() {
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_cookies)
            .setMessage(R.string.clear_cookies_confirm)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.confirm) { _, _ ->
                try {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    Toast.makeText(this, R.string.clear_cookies_done, Toast.LENGTH_SHORT).show()
                    setResult(RESULT_SESSION_CLEARED)
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(this, R.string.clear_cookies_done, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }
}
