package com.aquosr9.homeindicator.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.aquosr9.homeindicator.R
import com.aquosr9.homeindicator.data.IndicatorStateStore
import com.aquosr9.homeindicator.service.HomeIndicatorService
import kotlin.math.roundToInt

/**
 * 極簡原生控制介面（無分享螢幕權限、零第三方框架依賴）：
 * - 點擊「啟動」即可直接開啟，不跳出螢幕錄製或分享視窗
 * - 內建「霧面模糊強度」與「霧面透光濃度」雙滑桿，即時微調毛玻璃隨背景變化的質感
 */
class MainActivity : Activity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvBlurHint: TextView
    private lateinit var tvBlurLabel: TextView
    private lateinit var seekBlur: SeekBar
    private lateinit var tvOpacityLabel: TextView
    private lateinit var seekOpacity: SeekBar
    private lateinit var btnStart: Button
    private lateinit var btnStop: Button

    private var pendingStartAfterOverlayPermission = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.setDecorFitsSystemWindows(false)
        setContentView(R.layout.activity_main)

        applySystemBarInsets(findViewById(R.id.rootContainer))

        tvStatus = findViewById(R.id.tvStatus)
        tvBlurHint = findViewById(R.id.tvBlurHint)
        tvBlurLabel = findViewById(R.id.tvBlurLabel)
        seekBlur = findViewById(R.id.seekBlur)
        tvOpacityLabel = findViewById(R.id.tvOpacityLabel)
        seekOpacity = findViewById(R.id.seekOpacity)
        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)

        setupBlurSlider()
        setupOpacitySlider()

        btnStart.setOnClickListener { handleStartClick() }
        btnStop.setOnClickListener { handleStopClick() }

        refreshState()
    }

    override fun onResume() {
        super.onResume()
        val hasOverlay = Settings.canDrawOverlays(this)

        if (pendingStartAfterOverlayPermission) {
            pendingStartAfterOverlayPermission = false
            if (hasOverlay) {
                startIndicatorNow()
            } else {
                Toast.makeText(this, R.string.msg_permission_needed, Toast.LENGTH_SHORT).show()
            }
        } else if (IndicatorStateStore.isEnabled(this)) {
            if (hasOverlay) {
                HomeIndicatorService.start(this)
            } else {
                IndicatorStateStore.setEnabled(this, false)
                HomeIndicatorService.stop(this)
            }
        }

        refreshState()
    }

    private fun setupBlurSlider() {
        val minVal = IndicatorStateStore.MIN_BLUR_RADIUS_PX
        val maxVal = IndicatorStateStore.MAX_BLUR_RADIUS_PX
        val saved = IndicatorStateStore.getBlurRadiusPx(this)

        seekBlur.max = maxVal - minVal
        seekBlur.progress = saved - minVal
        updateBlurLabel(saved)

        seekBlur.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val radius = minVal + progress
                updateBlurLabel(radius)
                if (fromUser) {
                    IndicatorStateStore.setBlurRadiusPx(this@MainActivity, radius)
                    if (IndicatorStateStore.isEnabled(this@MainActivity) &&
                        Settings.canDrawOverlays(this@MainActivity)
                    ) {
                        HomeIndicatorService.refreshStyle(this@MainActivity)
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun setupOpacitySlider() {
        val minVal = IndicatorStateStore.MIN_OPACITY_PERCENT
        val maxVal = IndicatorStateStore.MAX_OPACITY_PERCENT
        val saved = IndicatorStateStore.getOpacityPercent(this)

        seekOpacity.max = maxVal - minVal
        seekOpacity.progress = saved - minVal
        updateOpacityLabel(saved)

        seekOpacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = minVal + progress
                updateOpacityLabel(percent)
                if (fromUser) {
                    IndicatorStateStore.setOpacityPercent(this@MainActivity, percent)
                    if (IndicatorStateStore.isEnabled(this@MainActivity) &&
                        Settings.canDrawOverlays(this@MainActivity)
                    ) {
                        HomeIndicatorService.refreshStyle(this@MainActivity)
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun updateBlurLabel(radiusPx: Int) {
        tvBlurLabel.text = getString(R.string.label_blur_radius, radiusPx)
    }

    private fun updateOpacityLabel(percent: Int) {
        tvOpacityLabel.text = getString(R.string.label_opacity_percent, percent)
    }

    private fun handleStartClick() {
        if (!Settings.canDrawOverlays(this)) {
            pendingStartAfterOverlayPermission = true
            Toast.makeText(this, R.string.msg_grant_overlay_hint, Toast.LENGTH_SHORT).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }
        startIndicatorNow()
    }

    private fun startIndicatorNow() {
        IndicatorStateStore.setEnabled(this, true)
        requestNotificationPermissionIfNeeded()
        HomeIndicatorService.start(this)
        refreshState()
    }

    private fun handleStopClick() {
        pendingStartAfterOverlayPermission = false
        IndicatorStateStore.setEnabled(this, false)
        HomeIndicatorService.stop(this)
        refreshState()
    }

    private fun refreshState() {
        val isActive = IndicatorStateStore.isEnabled(this) && Settings.canDrawOverlays(this)
        val blurSupported = isCrossWindowBlurSupported()

        tvStatus.text = getString(
            if (isActive) R.string.status_started else R.string.status_stopped
        )
        tvBlurHint.text = getString(
            if (blurSupported) R.string.blur_engine_active else R.string.blur_engine_battery_saver
        )
        btnStart.isEnabled = !isActive
        btnStop.isEnabled = isActive
    }

    private fun isCrossWindowBlurSupported(): Boolean {
        return try {
            getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true
        } catch (_: Exception) {
            false
        }
    }

    private fun applySystemBarInsets(view: View) {
        val pad = (24 * resources.displayMetrics.density).roundToInt()
        view.setOnApplyWindowInsetsListener { target, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars())
            target.setPadding(
                bars.left + pad,
                bars.top + pad,
                bars.right + pad,
                bars.bottom + pad
            )
            insets
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFICATIONS)
        }
    }

    companion object {
        private const val REQ_NOTIFICATIONS = 1001
    }
}
