package com.parsa.savepdf

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.print.PdfExporter
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File

class ShareActivity : Activity() {

    private lateinit var web: WebView
    private val export = Runnable { doExport() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (text.isNullOrBlank()) { finish(); return }

        val frame = FrameLayout(this)
        web = WebView(this)
        frame.addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        frame.addView(
            TextView(this).apply {
                this.text = "Creating PDF…"
                textSize = 18f
                gravity = Gravity.CENTER
                setBackgroundColor(0xFFFFFFFF.toInt())
            },
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        )
        setContentView(frame)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageStarted(v: WebView, url: String?, f: android.graphics.Bitmap?) {
                v.removeCallbacks(export)
            }
            override fun onPageFinished(v: WebView, url: String?) {
                v.removeCallbacks(export)
                v.postDelayed(export, 1500) // wait for redirects / late rendering
            }
        }

        val url = Regex("https?://\\S+").find(text)?.value
        if (url != null) {
            web.loadUrl(url)
        } else {
            val html = "<html><head><meta name='viewport' content='width=device-width'></head>" +
                "<body style='font-family:sans-serif;font-size:16px;white-space:pre-wrap'>" +
                TextUtils.htmlEncode(text) + "</body></html>"
            web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
        }
    }

    private fun doExport() {
        val title = web.title?.takeIf { it.isNotBlank() && !it.startsWith("http") } ?: "page"
        val dir = File(cacheDir, "pdfs").apply { mkdirs() }
        val out = File(dir, safeName(title).ifBlank { "page" } + ".pdf")
        PdfExporter(web.createPrintDocumentAdapter(title)).export(out) { ok ->
            runOnUiThread {
                if (ok && out.length() > 0) {
                    startActivity(
                        Intent(this, ResultActivity::class.java).putExtra("path", out.absolutePath)
                    )
                } else {
                    Toast.makeText(this, "PDF failed", Toast.LENGTH_LONG).show()
                }
                finish()
            }
        }
    }

    override fun onDestroy() {
        web.removeCallbacks(export)
        web.destroy()
        super.onDestroy()
    }
}
