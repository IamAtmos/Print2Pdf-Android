package com.parsa.savepdf

import android.graphics.pdf.PdfDocument
import android.view.View
import android.webkit.WebView
import java.io.File
import java.io.FileOutputStream

/** Draws the whole WebView page straight into a PdfDocument (no system print pipeline). */
object PdfRender {
    private const val PAGE_W = 595 // A4 in points
    private const val PAGE_H = 842
    private const val MAX_PAGES = 80

    fun render(web: WebView, out: File, widthPx: Int): Boolean {
        val doc = PdfDocument()
        return try {
            web.measure(
                View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            val w = web.measuredWidth
            val h = web.measuredHeight
            if (w <= 0 || h <= 0) return false
            web.layout(0, 0, w, h)

            val scale = PAGE_W.toFloat() / w
            val pageHpx = (PAGE_H / scale).toInt()
            var y = 0
            var n = 1
            while (y < h && n <= MAX_PAGES) {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, n).create())
                val c = page.canvas
                c.scale(scale, scale)
                c.translate(0f, -y.toFloat())
                c.clipRect(0f, y.toFloat(), w.toFloat(), (y + pageHpx).toFloat())
                web.draw(c)
                doc.finishPage(page)
                y += pageHpx
                n++
            }
            FileOutputStream(out).use { doc.writeTo(it) }
            out.length() > 0
        } catch (e: Throwable) {
            false
        } finally {
            doc.close()
        }
    }
}
