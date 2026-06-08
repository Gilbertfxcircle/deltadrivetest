package com.deltaplax.nettools.core.report

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ReportFormat(val extension: String, val mime: String) {
    TXT("txt", "text/plain"),
    CSV("csv", "text/csv"),
    PDF("pdf", "application/pdf")
}

/** A generic report: a title plus key/value rows and/or raw text lines. */
data class ReportData(
    val title: String,
    val rows: List<Pair<String, String>> = emptyList(),
    val lines: List<String> = emptyList()
)

/**
 * Writes reports to the app cache (reports/) and returns a shareable
 * content:// URI via the configured FileProvider.
 *
 * PDF generation uses the built-in [PdfDocument] so there are no extra
 * dependencies and everything works fully offline.
 */
class ReportExporter(private val context: Context) {

    private val brand = "Delta NetTools Pro · Delta Plax Technologies"

    suspend fun export(data: ReportData, format: ReportFormat): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = data.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40)
        val file = File(dir, "${safeTitle}_$stamp.${format.extension}")
        when (format) {
            ReportFormat.TXT -> file.writeText(buildText(data))
            ReportFormat.CSV -> file.writeText(buildCsv(data))
            ReportFormat.PDF -> writePdf(data, file)
        }
        file
    }

    /** Builds an ACTION_SEND intent for the exported file. */
    fun shareIntent(file: File, format: ReportFormat): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun buildText(data: ReportData): String = buildString {
        appendLine(brand)
        appendLine("=".repeat(brand.length))
        appendLine(data.title)
        appendLine("Generated: ${Date()}")
        appendLine()
        data.rows.forEach { (k, v) -> appendLine("$k: $v") }
        if (data.lines.isNotEmpty()) {
            appendLine()
            data.lines.forEach { appendLine(it) }
        }
    }

    private fun buildCsv(data: ReportData): String = buildString {
        appendLine("\"Field\",\"Value\"")
        data.rows.forEach { (k, v) -> appendLine("\"${k.csv()}\",\"${v.csv()}\"") }
        data.lines.forEachIndexed { i, line -> appendLine("\"line_$i\",\"${line.csv()}\"") }
    }

    private fun String.csv(): String = replace("\"", "\"\"")

    private fun writePdf(data: ReportData, file: File) {
        val pdf = PdfDocument()
        val pageWidth = 595  // A4 @72dpi
        val pageHeight = 842
        val margin = 40f
        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
        val textPaint = Paint().apply { textSize = 11f }
        val mutedPaint = Paint().apply { textSize = 9f; color = 0xFF607080.toInt() }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin

        fun newPageIfNeeded(lineHeight: Float) {
            if (y + lineHeight > pageHeight - margin) {
                canvas.drawText(brand, margin, pageHeight - 20f, mutedPaint)
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        canvas.drawText(brand, margin, y, mutedPaint); y += 22f
        canvas.drawText(data.title, margin, y, titlePaint); y += 24f
        canvas.drawText("Generated: ${Date()}", margin, y, mutedPaint); y += 24f

        data.rows.forEach { (k, v) ->
            newPageIfNeeded(16f)
            canvas.drawText("$k:  $v", margin, y, textPaint); y += 16f
        }
        if (data.lines.isNotEmpty()) {
            y += 10f
            data.lines.forEach { line ->
                newPageIfNeeded(14f)
                canvas.drawText(line.take(110), margin, y, textPaint); y += 14f
            }
        }

        canvas.drawText(brand, margin, pageHeight - 20f, mutedPaint)
        pdf.finishPage(page)
        file.outputStream().use { pdf.writeTo(it) }
        pdf.close()
    }
}
