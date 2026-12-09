# AQUOS R9 – iOS Home Indicator 模擬器（Android 16 霧面毛玻璃動態模糊版）

專為 **SHARP AQUOS R9**（支援 Android 14 / 15 / 16，原生 `compileSdk = 36` / `targetSdk = 36`）設計的橫向專用純視覺 iOS 底部 Home Indicator。

## 本版核心特色

1. **完全免分享螢幕／無錄影權限**
   - 不使用 `MediaProjection`，啟動時不跳出「分享螢幕」提示，狀態列無投放或錄影圖示，零額外背景擷取耗電。
2. **原生 GPU 霧面毛玻璃模糊（SurfaceFlinger Cross-Window Background Blur）**
   - 直接呼叫 Android 系統合成器（SurfaceFlinger）的視窗區域背景高斯模糊（`setBackgroundBlurRadius`），搭配膠囊圓角輪廓裁切（`GradientDrawable` Outline），即時將導覽列正後方的遊戲、影片或網頁畫面霧化折射，讓底層色彩與動態光影自然隨畫面變化。
   - 內建「霧面模糊強度」與「霧面透光濃度」雙滑桿，可即時微調毛玻璃質感。
   - 自動監聽 `WindowManager.addCrossWindowBlurEnabledListener`，若手機開啟省電模式暫停系統模糊，會自動切換為柔和半透明補償模式。
3. **保留原本橫向尺寸與 100% 觸控穿透**
   - 維持原本橫向寬度比例（`24.53%`，範圍 `172–240 dp`）、粗細（`5.0 dp`）與底部間距（`8.0 dp`）。
   - 直向完全卸載視窗（0 繪圖記憶體），橫向即時顯示，100% 放行底層所有觸控與手勢。
