@file:Suppress("DEPRECATION")

package com.quanlian.office

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity

/**
 * 启动页：展示云枢 CloudPivot 品牌标识与名称，短暂停留后进入主界面。
 * 不在此处做任何网络请求，避免启动阶段因网络抖动阻塞；停留约 0.6 秒。
 * Logo 与 Android 12+ 系统启动图标同样居中、同尺寸，文字块随后出现在 Logo 下方。
 */
class SplashActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val goNext = Runnable {
        if (isFinishing || isDestroyed) return@Runnable
        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        val root = findViewById<View>(R.id.splash_root)
        val textBlock = findViewById<View>(R.id.splash_text_block)
        root.post {
            val halfIcon = (80f * resources.displayMetrics.density).toInt()
            val gap = (16f * resources.displayMetrics.density).toInt()
            val lp = textBlock.layoutParams as FrameLayout.LayoutParams
            lp.topMargin = root.height / 2 + halfIcon + gap
            textBlock.layoutParams = lp
            textBlock.visibility = View.VISIBLE
        }
        handler.postDelayed(goNext, 600)
    }

    override fun onDestroy() {
        handler.removeCallbacks(goNext)
        super.onDestroy()
    }
}
