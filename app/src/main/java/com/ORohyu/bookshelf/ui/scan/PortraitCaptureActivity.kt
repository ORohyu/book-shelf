package com.ORohyu.bookshelf.ui.scan

import android.graphics.Typeface
import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.journeyapps.barcodescanner.Size
import com.journeyapps.barcodescanner.camera.CameraSettings

/**
 * 自定义扫码页：ZXing 默认取景框接近正方形，扫书籍背面横向条形码时
 * 不容易对准。这里把取景框改成一块宽扁的矩形，并开启连续自动对焦。
 */
class PortraitCaptureActivity : CaptureActivity() {
    override fun initializeContent(): DecoratedBarcodeView {
        val view = super.initializeContent()
        val screenWidth = resources.displayMetrics.widthPixels
        view.barcodeView.setFramingRectSize(
            Size(
                (screenWidth * 0.92f).toInt(),
                (screenWidth * 0.38f).toInt()
            )
        )
        // 弱光/近距离场景下尽量依赖相机自身的对焦能力
        view.cameraSettings.apply {
            isAutoFocusEnabled = true
            isContinuousFocusEnabled = true
            focusMode = CameraSettings.FocusMode.CONTINUOUS
            // SCENE_MODE_BARCODE 会提高对比度，且不做复杂的软件预处理
            isBarcodeSceneModeEnabled = true
        }
        // 底层提示文字默认字号偏小，放大并加粗，方便在取景框下方看清
        view.statusView.textSize = 20f
        view.statusView.setTypeface(view.statusView.typeface, Typeface.BOLD)
        return view
    }
}
