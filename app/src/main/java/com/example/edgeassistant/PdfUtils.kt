package com.example.edgeassistant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import java.io.ByteArrayOutputStream

fun renderPdfPagesToImageBytes(context: Context, uri: Uri, maxPages: Int = 5): List<ByteArray> {
    val results = mutableListOf<ByteArray>()
    val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return results
    pfd.use { descriptor ->
        val renderer = PdfRenderer(descriptor)
        val pageCount = minOf(renderer.pageCount, maxPages)
        for (i in 0 until pageCount) {
            renderer.openPage(i).use { page ->
                val scale = 2
                val bitmap = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                results.add(stream.toByteArray())
                bitmap.recycle()
            }
        }
        renderer.close()
    }
    return results
}