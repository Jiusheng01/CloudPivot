package com.quanlian.office.scan

import android.view.View
import android.widget.FrameLayout
import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.quanlian.office.R

/**
 * 扫码页（v0.1.3）。
 *
 * 复用 ZXing CaptureActivity + CaptureManager 的相机生命周期、权限申请与结果回传逻辑，
 * 仅替换内容布局与取景绘制。方向由 AndroidManifest 对扫码 Activity 单独声明为 sensor：
 * 竖持手机时为竖屏、横持时为横屏，不锁定为单一方向，也不改动全局方向配置。
 */
class ScanActivity : CaptureActivity() {

    override fun initializeContent(): DecoratedBarcodeView {
        setContentView(R.layout.activity_scan)
        val scanner = findViewById<DecoratedBarcodeView>(R.id.scan_barcode_view)
        findViewById<View>(R.id.scan_back).setOnClickListener { finish() }

        val viewFinder = scanner.viewFinder as? ScanViewfinderView
        val hint = scanner.statusView
        if (viewFinder != null && hint != null) {
            val density = resources.displayMetrics.density
            viewFinder.onFramingRectChanged = { rect ->
                // 提示文案置于扫码框正下方；横屏间距收紧，超出可用高度时收敛到底部留白之上
                hint.post {
                    val parentH = scanner.height
                    if (parentH <= 0) return@post
                    val landscape = scanner.width > scanner.height
                    val gap = (if (landscape) 10f else 28f) * density
                    val margin = (rect.bottom + gap).toInt()
                    val maxMargin = (parentH - hint.height - (18f * density).toInt()).coerceAtLeast(0)
                    val lp = hint.layoutParams as? FrameLayout.LayoutParams ?: return@post
                    val target = margin.coerceAtMost(maxMargin)
                    if (lp.topMargin != target) {
                        lp.topMargin = target
                        hint.layoutParams = lp
                    }
                }
            }
        }
        return scanner
    }
}
