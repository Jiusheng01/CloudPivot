package com.quanlian.office

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.quanlian.office.util.AppPrefs

/**
 * 设置页：服务器地址（仅 HTTPS）、清除缓存、退出登录并清除会话、关于云枢。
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
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        serverInput = findViewById(R.id.serverInput)
        serverInput.setText(AppPrefs.getServerUrl(this))
        serverInput.setSelection(serverInput.text.length)
        serverInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                saveServer()
                true
            } else {
                false
            }
        }
        findViewById<TextView>(R.id.serverTip).text =
            getString(R.string.server_tip, AppPrefs.defaultServer())

        findViewById<MaterialButton>(R.id.saveServerButton).setOnClickListener { saveServer() }
        findViewById<android.view.View>(R.id.clearCacheButton).setOnClickListener { clearCache() }
        findViewById<android.view.View>(R.id.clearCookiesButton).setOnClickListener { confirmClearSession() }
        findViewById<android.view.View>(R.id.aboutButton).setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }
        findViewById<TextView>(R.id.versionText).text =
            getString(
                R.string.settings_footer,
                getString(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
            )
    }

    private fun saveServer() {
        val normalized = AppPrefs.normalizeServer(serverInput.text.toString())
        if (normalized == null) {
            serverInput.error = getString(R.string.server_invalid)
            serverInput.requestFocus()
            return
        }
        AppPrefs.setServerUrl(this, normalized)
        Toast.makeText(this, R.string.server_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun clearCache() {
        try {
            WebView(this).apply {
                clearCache(true)
                destroy()
            }
            cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
        } catch (e: Exception) {
            // 清理失败不阻塞用户，仍提示已清理（与历史版本行为一致）
        }
        Toast.makeText(this, R.string.clear_cache_done, Toast.LENGTH_SHORT).show()
    }

    private fun confirmClearSession() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.clear_cookies_dialog_title)
            .setMessage(R.string.clear_cookies_confirm)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.clear_cookies_confirm_action) { _, _ ->
                try {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                } catch (e: Exception) {
                    // 即使个别清理调用异常，也继续回到登录入口
                }
                Toast.makeText(this, R.string.clear_cookies_done, Toast.LENGTH_SHORT).show()
                setResult(RESULT_SESSION_CLEARED)
                finish()
            }
            .show()
    }
}
