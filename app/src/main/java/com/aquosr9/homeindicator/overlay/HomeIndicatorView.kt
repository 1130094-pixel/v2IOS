package com.aquosr9.homeindicator.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 霧面毛玻璃 iOS Home Indicator（免分享螢幕・原生 SurfaceFlinger GPU 即時背景模糊）：
 * - 透過 GradientDrawable 設定全圓角膠囊 Outline，並啟動 ViewRootImpl 區域背景高斯模糊（setBackgroundBlurRadius），
 *   由 Android 系統合成器直接在 GPU 端即時霧化導覽列正後方的遊戲、影片與網頁畫面，讓背景色彩與動態光影自然隨畫面變化。
 * - 不使用任何螢幕擷取或分享權限，120Hz 零延遲隨背景即時流動。
 * - 系統省電模式暫停跨視窗模糊時，自動平滑提升半透明補償濃度以維持清晰質感。
 */
class HomeIndicatorView(context: Context) : View(context) {

    private var windowAlphaCompensation = 0.80f
    private var blurRadiusPx = 64
    private var opacityPercent = 28
    private var isDarkEnvironment = true
    private var isSystemBlurEnabled = true

    private val frostDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        background = frostDrawable
        rebuildFrostDrawable()
    }

    fun setWindowAlpha(windowAlpha: Float) {
        windowAlphaCompensation = windowAlpha.coerceIn(0.35f, 1.0f)
    }

    fun updateFrostedStyle(
        blurRadiusPx: Int,
        opacityPercent: Int,
        isDarkEnvironment: Boolean,
        isSystemBlurEnabled: Boolean
    ) {
        this.blurRadiusPx = blurRadiusPx.coerceIn(0, 140)
        this.opacityPercent = opacityPercent.coerceIn(10, 80)
        this.isDarkEnvironment = isDarkEnvironment
        this.isSystemBlurEnabled = isSystemBlurEnabled

        rebuildFrostDrawable()
        applyWindowBackgroundBlur()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // 視窗掛載完成後立即套用圓角輪廓與 SurfaceFlinger 背景模糊
        post {
            if (isAttachedToWindow) {
                rebuildFrostDrawable()
                applyWindowBackgroundBlur()
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            frostDrawable.cornerRadius = h * 0.5f
            background = frostDrawable
            applyWindowBackgroundBlur()
        }
    }

    private fun rebuildFrostDrawable() {
        val h = height
        if (h > 0) {
            frostDrawable.cornerRadius = h * 0.5f
        }

        val density = resources.displayMetrics.density.coerceAtLeast(1.0f)
        val strokeWidthPx = max(1, (0.65f * density).roundToInt())

        if (isSystemBlurEnabled && blurRadiusPx > 0) {
            // 原生 GPU 霧面模糊啟動中：使用低濃度半透明磨砂底色 + 細緻玻璃高光描邊，
            // 讓後方被高斯模糊的畫面色彩自然透出並隨背景即時流動
            val visualFillAlpha = (opacityPercent / 100f).coerceIn(0.15f, 0.55f)
            val fillAlphaByte = toCompensatedAlphaByte(visualFillAlpha)
            val strokeAlphaByte = toCompensatedAlphaByte((visualFillAlpha + 0.14f).coerceIn(0.22f, 0.65f))

            val fillColor = if (isDarkEnvironment) {
                Color.argb(fillAlphaByte, 215, 218, 224)
            } else {
                Color.argb(fillAlphaByte, 165, 168, 175)
            }
            val strokeColor = if (isDarkEnvironment) {
                Color.argb(strokeAlphaByte, 255, 255, 255)
            } else {
                Color.argb(strokeAlphaByte, 110, 114, 122)
            }

            frostDrawable.setColor(fillColor)
            frostDrawable.setStroke(strokeWidthPx, strokeColor)
        } else {
            // 降級模式（如省電模式關閉系統模糊時）：自動提高半透明磨砂層濃度
            val fallbackAlpha = ((opacityPercent + 16) / 100f).coerceIn(0.32f, 0.68f)
            val fillAlphaByte = toCompensatedAlphaByte(fallbackAlpha)
            val fillColor = if (isDarkEnvironment) {
                Color.argb(fillAlphaByte, 185, 188, 194)
            } else {
                Color.argb(fillAlphaByte, 128, 132, 138)
            }
            frostDrawable.setColor(fillColor)
            frostDrawable.setStroke(0, Color.TRANSPARENT)
        }

        // 重新指派 background 以觸發 ViewRootImpl.updateBackgroundBlurCorners() 同步圓角模糊區域
        background = frostDrawable
        invalidate()
    }

    /**
     * 透過 ViewRootImpl 呼叫 Android 12–16 原生區域背景模糊（setBackgroundBlurRadius），
     * 僅針對膠囊輪廓內部進行 GPU 高斯模糊，不會模糊整個螢幕。
     */
    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun applyWindowBackgroundBlur() {
        if (!isAttachedToWindow) return
        val effectiveRadius = if (isSystemBlurEnabled) blurRadiusPx else 0

        try {
            val getViewRootImpl = View::class.java.getMethod("getViewRootImpl")
            val viewRootImpl = getViewRootImpl.invoke(this) ?: return
            val rootClass = viewRootImpl.javaClass

            val setBlurMethod = rootClass.getMethod(
                "setBackgroundBlurRadius",
                Int::class.javaPrimitiveType
            )
            setBlurMethod.invoke(viewRootImpl, effectiveRadius)

            try {
                val updateCornersMethod = rootClass.getDeclaredMethod("updateBackgroundBlurCorners")
                updateCornersMethod.isAccessible = true
                updateCornersMethod.invoke(viewRootImpl)
            } catch (_: Exception) {
            }
        } catch (_: Exception) {
        }
    }

    private fun toCompensatedAlphaByte(desiredVisualAlpha: Float): Int {
        val raw = (desiredVisualAlpha / windowAlphaCompensation).coerceIn(0.08f, 1.0f)
        return (raw * 255f).roundToInt().coerceIn(20, 255)
    }
}
