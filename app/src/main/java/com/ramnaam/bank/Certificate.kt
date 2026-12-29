package com.ramnaam.bank

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.provider.MediaStore
import android.widget.Toast
import java.time.LocalDate
import java.time.format.DateTimeFormatter

val MILESTONES = listOf(108, 1_008, 11_000, 1_00_000, 1_25_000)

fun shareCertificate(context: Context, name: String, milestone: Int) {
    val bitmap = Bitmap.createBitmap(1600, 1130, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.rgb(255, 248, 231))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 24f
    paint.color = Color.rgb(230, 81, 0)
    canvas.drawRect(40f, 40f, 1560f, 1090f, paint)
    paint.style = Paint.Style.FILL
    paint.textAlign = Paint.Align.CENTER

    fun line(text: String, y: Float, size: Float) {
        paint.textSize = size
        // Shrink long names so they stay inside the border
        val width = paint.measureText(text)
        if (width > 1400f) paint.textSize = size * 1400f / width
        canvas.drawText(text, 800f, y, paint)
    }

    line("॥ श्री राम ॥", 210f, 80f)
    line("राम नाम लेखन प्रमाण पत्र", 350f, 72f)
    paint.color = Color.rgb(62, 39, 35)
    line(name, 530f, 90f)
    line("ने $milestone राम नाम जमा किए", 690f, 60f)
    line(LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), 850f, 46f)
    line("जय श्री राम", 990f, 60f)

    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "ramnaam_$milestone.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    if (uri == null) {
        Toast.makeText(context, "Certificate could not be saved", Toast.LENGTH_LONG).show()
        return
    }
    resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Share certificate"))
}
