package com.parsa.savepdf

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

class ResultActivity : Activity() {

    private lateinit var file: File
    private lateinit var nameEdit: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra("path")
        if (path == null) { finish(); return }
        file = File(path)

        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(this).apply {
            text = "PDF ready • ${file.length() / 1024} KB"
            textSize = 16f
        })
        nameEdit = EditText(this).apply {
            setText(file.nameWithoutExtension)
            setSingleLine()
        }
        root.addView(nameEdit)
        root.addView(button("Save…") { save() })
        root.addView(button("Share") { share() })
        root.addView(button("Open") { open() })
        setContentView(root)
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
    }

    /** Applies the name from the text field to the file on disk. */
    private fun renamed(): File {
        val name = safeName(nameEdit.text.toString()).ifBlank { "document" } + ".pdf"
        val target = File(file.parentFile, name)
        if (target.absolutePath != file.absolutePath) {
            target.delete()
            if (file.renameTo(target)) file = target
        }
        return file
    }

    private fun uri(f: File): Uri =
        FileProvider.getUriForFile(this, "$packageName.files", f)

    private fun save() {
        val f = renamed()
        startActivityForResult(
            Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/pdf")
                .putExtra(Intent.EXTRA_TITLE, f.name),
            1
        )
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val dest = data?.data
        if (requestCode == 1 && resultCode == RESULT_OK && dest != null) {
            try {
                contentResolver.openOutputStream(dest)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }
                Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Save failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun share() {
        val f = renamed()
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri(f))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, null))
    }

    private fun open() {
        val f = renamed()
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri(f), "application/pdf")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No PDF viewer installed", Toast.LENGTH_LONG).show()
        }
    }
}
