package com.ORohyu.bookshelf.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ShareUtils {

    // 1. 绘制分享卡片 Bitmap
    fun generateShareCard(context: Context, title: String, author: String, note: String): Bitmap {
        val width = 800
        val height = 1000
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 背景颜色
        val bgPaint = Paint().apply {
            color = Color.parseColor("#F5F5F5")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 卡片主体背景
        val cardPaint = Paint().apply {
            color = Color.WHITE
        }
        canvas.drawRoundRect(50f, 50f, width - 50f, height - 50f, 30f, 30f, cardPaint)

        // 文字画笔
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 60f
            isAntiAlias = true
            isFakeBoldText = true
        }

        // 书名
        canvas.drawText("《$title》", 100f, 200f, textPaint)

        // 作者
        textPaint.textSize = 40f
        textPaint.color = Color.GRAY
        textPaint.isFakeBoldText = false
        canvas.drawText("作者：$author", 100f, 280f, textPaint)

        // 分割线
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 2f
        }
        canvas.drawLine(100f, 340f, width - 100f, 340f, linePaint)

        // 阅读笔记 (简单换行处理)
        textPaint.color = Color.DKGRAY
        textPaint.textSize = 45f
        canvas.drawText("【阅读笔记】", 100f, 420f, textPaint)

        val noteText = if (note.isBlank()) "这本书太精彩了，推荐大家阅读！" else note
        var y = 500f
        noteText.chunked(15).forEach { line ->
            canvas.drawText(line, 100f, y, textPaint)
            y += 70f
        }

        // 底部水印
        textPaint.color = Color.LTGRAY
        textPaint.textSize = 30f
        canvas.drawText("来自 我的图书收藏 App", 100f, height - 100f, textPaint)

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
}