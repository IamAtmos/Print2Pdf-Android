package com.parsa.savepdf

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(this).apply {
            textSize = 16f
            text = "1. Turn on \"Save PDF\" in the printing settings (button below).\n\n" +
                "2. In any app: Print → choose \"Save PDF\" as the printer → tap the PDF button.\n\n" +
                "3. Or share a web page to \"Save as PDF\" and it is converted directly."
        })
        root.addView(Button(this).apply {
            text = "Printing settings"
            setOnClickListener {
                try { startActivity(Intent(Settings.ACTION_PRINT_SETTINGS)) } catch (_: Exception) {}
            }
        })
        setContentView(root)
    }
}
