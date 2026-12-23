package com.mangotini.willow.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.mangotini.willow.domain.ClinicReport
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Draws the clinic summary as a one-page A4 PDF on the phone. The file is written to the app
 * cache and only leaves the phone when the user shares it. Text that does not fit on the one
 * page is clipped at the bottom instead of spilling to a second page.
 */
object ClinicPdf {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 38f
    private const val FOOTER_SPACE = 54f

    fun write(context: Context, report: ClinicReport, today: LocalDate): File? = runCatching {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        draw(page.canvas, report)
        document.finishPage(page)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "willow-clinic-summary-$today.pdf")
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        file
    }.getOrNull()

    private fun draw(canvas: Canvas, report: ClinicReport) {
        val textLeft = MARGIN
        val maxWidth = PAGE_WIDTH - MARGIN * 2
        val bottomLimit = PAGE_HEIGHT - FOOTER_SPACE

        val titlePaint = paint(17f, bold = true, color = Color.rgb(62, 15, 45))
        val subtitlePaint = paint(8.5f, color = Color.rgb(111, 90, 99))
        val headingPaint = paint(10f, bold = true, color = Color.rgb(123, 45, 94))
        val bodyPaint = paint(8.5f, color = Color.rgb(42, 27, 34))
        val footerPaint = paint(7.5f, color = Color.rgb(111, 90, 99))

        var y = MARGIN + 14f
        canvas.drawText(report.title, textLeft, y, titlePaint)
        y += 13f
        for (line in wrap(report.subtitle, subtitlePaint, maxWidth)) {
            canvas.drawText(line, textLeft, y, subtitlePaint)
            y += 11f
        }
        y += 6f
        canvas.drawLine(textLeft, y, PAGE_WIDTH - MARGIN, y, paint(0.6f, color = Color.rgb(234, 221, 213)))
        y += 14f

        for (section in report.sections) {
            if (y > bottomLimit - 24f) break
            canvas.drawText(section.heading.uppercase(), textLeft, y, headingPaint)
            y += 12f
            for (line in section.lines) {
                for (wrapped in wrap(line, bodyPaint, maxWidth)) {
                    if (y > bottomLimit) break
                    canvas.drawText(wrapped, textLeft, y, bodyPaint)
                    y += 10.6f
                }
                if (y > bottomLimit) break
            }
            y += 8f
        }

        // Footer with the disclaimer, always at the bottom of the one page.
        var footerY = PAGE_HEIGHT - FOOTER_SPACE + 8f
        canvas.drawLine(textLeft, footerY - 9f, PAGE_WIDTH - MARGIN, footerY - 9f, paint(0.6f, color = Color.rgb(234, 221, 213)))
        for (line in report.footer) {
            for (wrapped in wrap(line, footerPaint, maxWidth)) {
                canvas.drawText(wrapped, textLeft, footerY, footerPaint)
                footerY += 9.5f
            }
        }
    }

    private fun paint(size: Float, bold: Boolean = false, color: Int = Color.BLACK): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.create(Typeface.SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
        }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines += current.toString()
                // A single very long word is split by characters so it does not run off the page.
                if (paint.measureText(word) <= maxWidth) {
                    current = StringBuilder(word)
                } else {
                    var rest = word
                    while (rest.isNotEmpty()) {
                        var cut = rest.length
                        while (cut > 1 && paint.measureText(rest.substring(0, cut)) > maxWidth) cut--
                        lines += rest.substring(0, cut)
                        rest = rest.substring(cut)
                    }
                    current = StringBuilder()
                }
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
