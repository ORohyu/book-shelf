package com.ORohyu.bookshelf.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ShareUtils {

    // 三种分享卡片模板：0=极简白，1=暗夜黑，2=莫兰迪灰
    private data class ShareTheme(
        val background: Int,
        val card: Int,
        val title: Int,
        val secondary: Int,
        val divider: Int,
        val track: Int,
        val accent: Int,
        val watermark: Int,
        val placeholder: Int
    )

    private val whiteTheme = ShareTheme(
        background = 0xFFF3F4F6.toInt(),
        card = 0xFFFFFFFF.toInt(),
        title = 0xFF1A1A1A.toInt(),
        secondary = 0xFF666666.toInt(),
        divider = 0xFFE5E5E5.toInt(),
        track = 0xFFEDEDED.toInt(),
        accent = 0xFF111111.toInt(),
        watermark = 0xFFB0B0B0.toInt(),
        placeholder = 0xFFF2F2F2.toInt()
    )

    private val darkTheme = ShareTheme(
        background = 0xFF0E0E10.toInt(),
        card = 0xFF1C1C1E.toInt(),
        title = 0xFFF5F5F5.toInt(),
        secondary = 0xFFB0B0B0.toInt(),
        divider = 0xFF3A3A3C.toInt(),
        track = 0xFF333336.toInt(),
        accent = 0xFFF5F5F5.toInt(),
        watermark = 0xFF6E6E73.toInt(),
        placeholder = 0xFF2C2C2E.toInt()
    )

    private val morandiTheme = ShareTheme(
        background = 0xFFD9D6D0.toInt(),
        card = 0xFFF1EFEB.toInt(),
        title = 0xFF3E3E3E.toInt(),
        secondary = 0xFF7A746C.toInt(),
        divider = 0xFFD6D1C8.toInt(),
        track = 0xFFDAD5CC.toInt(),
        accent = 0xFF6F6A62.toInt(),
        watermark = 0xFFA9A39A.toInt(),
        placeholder = 0xFFE4E0D9.toInt()
    )

    private fun themeOf(themeType: Int): ShareTheme = when (themeType) {
        1 -> darkTheme
        2 -> morandiTheme
        else -> whiteTheme
    }

    // 网络封面转 Bitmap（失败返回 null，卡片里用占位方块兜底）
    suspend fun loadCoverBitmap(context: Context, url: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isNullOrBlank()) return@withContext null
        runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(600, 600)
                .build()
            val result = context.imageLoader.execute(request)
            (result as? SuccessResult)?.drawable?.toBitmap()
        }.getOrNull()
    }

    // 1. 绘制分享卡片 Bitmap
    fun generateShareCard(
        context: Context,
        title: String,
        author: String,
        note: String,
        status: String = "想读",
        currentPage: Int = 0,
        totalPages: Int = 0,
        coverBitmap: Bitmap? = null,
        themeType: Int = 0
    ): Bitmap {
        val width = 800
        val height = 1200
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = themeOf(themeType)

        // 背景
        canvas.drawColor(theme.background)

        // 卡片主体
        val cardRect = RectF(40f, 40f, width - 40f, height - 40f)
        canvas.drawRoundRect(
            cardRect, 40f, 40f,
            Paint().apply { color = theme.card; isAntiAlias = true }
        )

        // 封面：正方形区域 + 圆角裁剪
        val coverRect = RectF(240f, 100f, 560f, 420f)
        val coverPath = Path().apply {
            addRoundRect(coverRect, 28f, 28f, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(coverPath)
        if (coverBitmap != null) {
            // 居中裁剪成正方形
            val side = minOf(coverBitmap.width, coverBitmap.height)
            val left = (coverBitmap.width - side) / 2
            val top = (coverBitmap.height - side) / 2
            val src = Rect(left, top, left + side, top + side)
            canvas.drawBitmap(
                coverBitmap, src, coverRect,
                Paint().apply { isFilterBitmap = true; isAntiAlias = true }
            )
        } else {
            canvas.drawRect(
                coverRect,
                Paint().apply { color = theme.placeholder; isAntiAlias = true }
            )
            val placeholderPaint = Paint().apply {
                color = theme.secondary
                textSize = 30f
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "封面",
                coverRect.centerX(),
                coverRect.centerY() + 10f,
                placeholderPaint
            )
        }
        canvas.restore()

        // 书名
        val titlePaint = Paint().apply {
            color = theme.title
            isAntiAlias = true
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val displayTitle = "《$title》"
        fitTextSize(titlePaint, displayTitle, 640f, 52f, 28f)
        drawCenteredEllipsized(canvas, displayTitle, titlePaint, width / 2f, 500f, 640f)

        // 作者
        val authorPaint = Paint().apply {
            color = theme.secondary
            textSize = 32f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        drawCenteredEllipsized(canvas, "作者：$author", authorPaint, width / 2f, 552f, 640f)

        // 分割线
        val linePaint = Paint().apply {
            color = theme.divider
            strokeWidth = 2f
            isAntiAlias = true
        }
        canvas.drawLine(100f, 606f, width - 100f, 606f, linePaint)

        // 阅读笔记
        val headerPaint = Paint().apply {
            color = theme.title
            textSize = 34f
            isAntiAlias = true
            isFakeBoldText = true
        }
        canvas.drawText("【阅读笔记】", 100f, 664f, headerPaint)

        val notePaint = Paint().apply {
            color = theme.secondary
            textSize = 28f
            isAntiAlias = true
        }
        val noteText = if (note.isBlank()) "这本书太精彩了，推荐大家阅读！" else note
        drawWrappedText(canvas, noteText, notePaint, 100f, 716f, 600f, 46f, 3)

        // 阅读进度条
        val total = if (totalPages > 0) totalPages else 0
        val progress = if (total > 0) (currentPage.toFloat() / total).coerceIn(0f, 1f) else 0f
        val barTop = 900f
        val barBottom = 916f
        canvas.drawRoundRect(
            RectF(100f, barTop, width - 100f, barBottom), 8f, 8f,
            Paint().apply { color = theme.track; isAntiAlias = true }
        )
        val fillWidth = (width - 200f) * progress
        if (fillWidth > 8f) {
            canvas.drawRoundRect(
                RectF(100f, barTop, 100f + fillWidth, barBottom), 8f, 8f,
                Paint().apply { color = theme.accent; isAntiAlias = true }
            )
        }

        // 进度 + 状态
        val infoPaint = Paint().apply {
            color = theme.secondary
            textSize = 26f
            isAntiAlias = true
        }
        canvas.drawText("阅读进度：${(progress * 100).toInt()}%", 100f, 966f, infoPaint)
        infoPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("阅读状态：$status", width - 100f, 966f, infoPaint)
        infoPaint.textAlign = Paint.Align.LEFT

        // 底部水印
        val watermarkPaint = Paint().apply {
            color = theme.watermark
            textSize = 24f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("来自 我的图书收藏 App", width / 2f, 1100f, watermarkPaint)

        return bitmap
    }

    // 2. 保存图片并调起系统分享
    fun shareBitmap(context: Context, bitmap: Bitmap) {
        val cachePath = File(context.cacheDir, "share")
        cachePath.mkdirs()
        val file = File(cachePath, "book_share_${System.currentTimeMillis()}.png")
        val stream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        stream.close()

        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享阅读卡片"))
    }

    private fun fitTextSize(paint: Paint, text: String, maxWidth: Float, maxSize: Float, minSize: Float) {
        var size = maxSize
        paint.textSize = size
        while (size > minSize && paint.measureText(text) > maxWidth) {
            size -= 2f
            paint.textSize = size
        }
    }

    private fun drawCenteredEllipsized(
        canvas: Canvas,
        text: String,
        paint: Paint,
        centerX: Float,
        baseline: Float,
        maxWidth: Float
    ) {
        var display = text
        if (paint.measureText(display) > maxWidth) {
            val dots = "…"
            val available = maxWidth - paint.measureText(dots)
            val count = paint.breakText(display, true, available, null)
            display = display.take(count) + dots
        }
        canvas.drawText(display, centerX, baseline, paint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: Paint,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        maxLines: Int
    ) {
        var y = startY
        var lines = 0
        for (paragraph in text.split('\n')) {
            var remaining = paragraph.trim()
            while (remaining.isNotEmpty() && lines < maxLines) {
                val count = paint.breakText(remaining, true, maxWidth, null)
                if (count <= 0) break
                canvas.drawText(remaining.substring(0, count), x, y, paint)
                remaining = remaining.substring(count)
                y += lineHeight
                lines++
            }
            if (lines >= maxLines) break
        }
    }
}
