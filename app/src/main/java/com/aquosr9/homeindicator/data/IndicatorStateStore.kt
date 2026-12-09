package com.aquosr9.homeindicator.data

import android.content.Context

/**
 * 極簡狀態與霧面毛玻璃外觀偏好存取：
 * - 服務啟用狀態
 * - 霧面模糊強度（預設 64px，範圍 20–100px）
 * - 霧面透光濃度（預設 28%，範圍 15–55%）
 */
object IndicatorStateStore {

    private const val PREFS_NAME = "aquos_r9_home_indicator_state"
    private const val KEY_ENABLED = "service_enabled"
    private const val KEY_BLUR_RADIUS_PX = "blur_radius_px"
    private const val KEY_FROST_OPACITY_PERCENT = "frost_opacity_percent"

    const val MIN_BLUR_RADIUS_PX = 20
    const val MAX_BLUR_RADIUS_PX = 100
    const val DEFAULT_BLUR_RADIUS_PX = 64

    const val MIN_OPACITY_PERCENT = 15
    const val MAX_OPACITY_PERCENT = 55
    const val DEFAULT_OPACITY_PERCENT = 28

    fun isEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun getBlurRadiusPx(context: Context): Int {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_BLUR_RADIUS_PX, DEFAULT_BLUR_RADIUS_PX)
        return raw.coerceIn(MIN_BLUR_RADIUS_PX, MAX_BLUR_RADIUS_PX)
    }

    fun setBlurRadiusPx(context: Context, radiusPx: Int) {
        val clamped = radiusPx.coerceIn(MIN_BLUR_RADIUS_PX, MAX_BLUR_RADIUS_PX)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_BLUR_RADIUS_PX, clamped)
            .apply()
    }

    fun getOpacityPercent(context: Context): Int {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_FROST_OPACITY_PERCENT, DEFAULT_OPACITY_PERCENT)
        return raw.coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT)
    }

    fun setOpacityPercent(context: Context, percent: Int) {
        val clamped = percent.coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FROST_OPACITY_PERCENT, clamped)
            .apply()
    }
}
