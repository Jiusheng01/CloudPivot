package com.quanlian.office.scan

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.animation.LinearInterpolator
import com.google.zxing.ResultPoint
import com.journeyapps.barcodescanner.ViewfinderView

/**
 * 扫码取景视图（v0.1.3）。
 *
 * 自定义 ZXing ViewfinderView 的绘制，替换默认样式：
 *  - 深色半透明遮罩（扫码框以外区域）
 *  - 居中的正方形扫码区（竖屏约占宽度 78%；横屏适配屏幕高度，约占高度 68%）
 *  - 四角扫描框
 *  - 类似微信扫一扫的绿色光波自上而下循环扫过（仅此动画）
 *
 * 同时隐藏 Possible Result Points：ZXing 默认 onDraw 会用 resultPointColor
 * （zxing_possible_result_points，黄色）绘制 possibleResultPoints / lastPossibleResultPoints，
 * 这是界面上"黄色小点"的来源。此处不再累积、不再绘制，仅影响可视化，不影响解码与识别率。
 */
class ScanViewfinderView(context: Context, attrs: AttributeSet?) : ViewfinderView(context, attrs) {

    private val density = resources.displayMetrics.density

    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(0x99, 0, 0, 0) // 深色半透明遮罩
    }

    private val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f * density
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
    }

    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    // 绿色光波：透明 → 绿色拖尾 → 亮绿波峰 → 透明收尾
    private val waveColors = intArrayOf(
        Color.parseColor("#0007C160"),
        Color.parseColor("#4407C160"),
        Color.parseColor("#BB07C160"),
        Color.parseColor("#FF3CE87F"),
        Color.parseColor("#0007C160")
    )
    private val wavePositions = floatArrayOf(0f, 0.35f, 0.72f, 0.86f, 1f)

    private val rectF = RectF()
    private var lastNotified: Rect? = null
    private var waveFraction = 0f
    private var waveAnimator: ValueAnimator? = null

    /** 取景框位置变化回调（用于把提示文案定位到扫码框下方）。 */
    var onFramingRectChanged: ((Rect) -> Unit)? = null

    /** 绿色光波：仅在扫码框内自上而下循环扫过，无其他多余动画。 */
    private fun startWaveAnimation() {
        if (waveAnimator != null) return
        waveAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                waveFraction = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopWaveAnimation() {
        waveAnimator?.cancel()
        waveAnimator = null
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) startWaveAnimation() else stopWaveAnimation()
    }

    override fun onDetachedFromWindow() {
        stopWaveAnimation()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 居中正方形扫码区：竖屏约占宽度 78%；横屏充分利用屏幕高度（约占高度 68%），适配横屏取景
        val side = if (h >= w) w * 0.78f else minOf(h * 0.58f, w * 0.6f)
        val cx = w / 2f
        val cy = h / 2f
        val left = cx - side / 2f
        val top = cy - side / 2f
        val right = cx + side / 2f
        val bottom = cy + side / 2f

        // 1. 扫码框外的深色半透明遮罩
        canvas.drawRect(0f, 0f, w, top, maskPaint)
        canvas.drawRect(0f, bottom, w, h, maskPaint)
        canvas.drawRect(0f, top, left, bottom, maskPaint)
        canvas.drawRect(right, top, w, bottom, maskPaint)

        // 2. 四角扫描框
        val cornerLen = side * 0.15f
        canvas.drawLine(left, top + cornerLen, left, top, cornerPaint)
        canvas.drawLine(left, top, left + cornerLen, top, cornerPaint)
        canvas.drawLine(right - cornerLen, top, right, top, cornerPaint)
        canvas.drawLine(right, top, right, top + cornerLen, cornerPaint)
        canvas.drawLine(left, bottom - cornerLen, left, bottom, cornerPaint)
        canvas.drawLine(left, bottom, left + cornerLen, bottom, cornerPaint)
        canvas.drawLine(right - cornerLen, bottom, right, bottom, cornerPaint)
        canvas.drawLine(right, bottom, right, bottom - cornerLen, cornerPaint)

        // 3. 绿色光波：波峰自上而下循环扫过扫码区（扫出边界时被裁剪，循环无跳变）
        val bandHeight = (side * 0.14f).coerceIn(28f * density, 46f * density)
        val bandTop = top - bandHeight + (side + bandHeight) * waveFraction
        wavePaint.shader = LinearGradient(
            0f, bandTop, 0f, bandTop + bandHeight,
            waveColors, wavePositions, Shader.TileMode.CLAMP
        )
        canvas.save()
        canvas.clipRect(left, top, right, bottom)
        canvas.drawRect(left + 2f * density, bandTop, right - 2f * density, bandTop + bandHeight, wavePaint)
        canvas.restore()
        wavePaint.shader = null

        // 4. 通知取景框位置（仅在变化时回调）
        val last = lastNotified
        if (last == null || last.left != left.toInt() || last.top != top.toInt() ||
            last.right != right.toInt() || last.bottom != bottom.toInt()) {
            val rect = Rect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt())
            lastNotified = rect
            onFramingRectChanged?.invoke(rect)
        }
    }

    /** 隐藏 Possible Result Points：不累积、不绘制黄色小点（解码不受影响）。 */
    override fun addPossibleResultPoint(point: ResultPoint?) {
        // intentionally no-op
    }
}
