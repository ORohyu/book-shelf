package com.ORohyu.bookshelf.ui.scan

import android.graphics.Typeface
import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.journeyapps.barcodescanner.Size

/**
 * 自定义扫码页：ZXing 默认取景框接近正方形，扫书籍背面横向条形码时
 * 不容易对准。这里把取景框改成一块宽扁的矩形（约屏宽 88% × 34%）。
 */
class PortraitCaptureActivity : CaptureActivity() {
    override fun initializeContent(): DecoratedBarcodeView {
        val view = super.initializeContent()
        val screenWidth = resources.displayMetrics.widthPixels
        view.barcodeView.setFramingRectSize(
            Size(
                (screenWidth * 0.88f).toInt(),
                (screenWidth * 0.34f).toInt()
            )
        )
        // 底层提示文字默认字号偏小，放大并加粗，方便在取景框下方看清
        view.statusView.textSize = 20f
        view.statusView.setTypeface(view.statusView.typeface, Typeface.BOLD)
        return view
    }
}
