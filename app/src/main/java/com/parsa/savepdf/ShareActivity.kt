package com.parsa.savepdf

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File

class ShareActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var status: TextView
    private val export = Runnable { doExport() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (text.isNullOrBlank()) { finish(); return }

        // must be called before the first WebView is created
        WebView.enableSlowWholeDocumentDraw()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        status = TextView(this).apply {
            this.text = "Loading page…"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(16, 24, 16, 24)
        }
        root.addView(status)
        web = WebView(this)
        root.addView(web, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageStarted(v: WebView, url: String?, f: Bitmap?) {
                v.removeCallbacks(export)
            }
            override fun onPageFinished(v: WebView, url: String?) {
                v.removeCallbacks(export)
                v.postDelayed(export, 2000) // let redirects / late rendering settle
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
        status.text = "Creating PDF…"
        val title = web.title?.takeIf { it.isNotBlank() && !it.startsWith("http") } ?: "page"
        val dir = File(cacheDir, "pdfs").apply { mkdirs() }
        val out = File(dir, safeName(title).ifBlank { "page" } + ".pdf")
        val err = PdfRender.render(web, out, resources.displayMetrics.widthPixels)
        if (err == null) {
            startActivity(Intent(this, ResultActivity::class.java).putExtra("path", out.absolutePath))
            finish()
        } else {
            val freeMb = cacheDir.usableSpace / (1024 * 1024)
            status.setTextIsSelectable(true)
            status.textSize = 14f
            status.text = "PDF failed\n$err\nfree space: $freeMb MB\nandroid ${android.os.Build.VERSION.SDK_INT}"
        }
    }

    override fun onDestroy() {
        web.removeCallbacks(export)
        web.destroy()
        super.onDestroy()
    }
}
