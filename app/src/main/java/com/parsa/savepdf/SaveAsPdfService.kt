package com.parsa.savepdf

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrinterCapabilitiesInfo
import android.print.PrinterId
import android.print.PrinterInfo
import android.printservice.PrintJob
import android.printservice.PrintService
import android.printservice.PrinterDiscoverySession
import android.widget.Toast
import java.io.File
import kotlin.concurrent.thread

class SaveAsPdfService : PrintService() {

    private fun toast(msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreatePrinterDiscoverySession(): PrinterDiscoverySession =
        object : PrinterDiscoverySession() {
            override fun onStartPrinterDiscovery(priorityList: MutableList<PrinterId>) {
                val id = generatePrinterId("save_pdf")
                val caps = PrinterCapabilitiesInfo.Builder(id)
                    .addMediaSize(PrintAttributes.MediaSize.ISO_A4, true)
                    .addMediaSize(PrintAttributes.MediaSize.NA_LETTER, false)
                    .addResolution(PrintAttributes.Resolution("r300", "300 dpi", 300, 300), true)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .setColorModes(
                        PrintAttributes.COLOR_MODE_COLOR or PrintAttributes.COLOR_MODE_MONOCHROME,
                        PrintAttributes.COLOR_MODE_COLOR
                    )
                    .build()
                val info = PrinterInfo.Builder(id, "Save PDF", PrinterInfo.STATUS_IDLE)
                    .setCapabilities(caps)
                    .build()
                addPrinters(listOf(info))
            }
            override fun onStopPrinterDiscovery() {}
            override fun onValidatePrinters(printerIds: MutableList<PrinterId>) {}
            override fun onStartPrinterStateTracking(printerId: PrinterId) {}
            override fun onStopPrinterStateTracking(printerId: PrinterId) {}
            override fun onDestroy() {}
        }

    override fun onRequestCancelPrintJob(printJob: PrintJob) {
        printJob.cancel()
    }

    override fun onPrintJobQueued(printJob: PrintJob) {
        printJob.start()
        val data: ParcelFileDescriptor? = printJob.document.data
        if (data == null) {
            toast("Save PDF: system sent no data")
            printJob.fail("No data")
            return
        }
        val label = printJob.info.label ?: ""
        thread {
            try {
                val dir = File(cacheDir, "pdfs").apply { mkdirs() }
                val out = File(dir, safeName(label).ifBlank { "document" } + ".pdf")
                ParcelFileDescriptor.AutoCloseInputStream(data).use { input ->
                    out.outputStream().use { input.copyTo(it) }
                }
                if (out.length() > 0) {
                    printJob.complete()
                    openResult(out)
                } else {
                    toast("Save PDF: system sent 0 bytes")
                    printJob.fail("Empty file")
                }
            } catch (e: Throwable) {
                toast("Save PDF error: ${e.javaClass.simpleName} ${e.message}")
                try { printJob.fail(e.message) } catch (_: Throwable) {}
            }
        }
    }

    private fun openResult(file: File) {
        val intent = Intent(this, ResultActivity::class.java)
            .putExtra("path", file.absolutePath)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("pdf", "PDF ready", NotificationManager.IMPORTANCE_HIGH)
        )
        val pi = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        nm.notify(
            1,
            Notification.Builder(this, "pdf")
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("PDF ready")
                .setContentText(file.name)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
        )
        try { startActivity(intent) } catch (_: Throwable) {}
    }
}
