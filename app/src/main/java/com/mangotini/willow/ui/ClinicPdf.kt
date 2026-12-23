package com.mangotini.willow.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import com.mangotini.willow.domain.ClinicReport
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

/**
 * Draws the clinic summary as a one-page A4 PDF on the phone. The file is written to the app
 * cache and only leaves the phone when the user shares it. Text that does not fit on the one
 * page is clipped at the bottom instead of spilling to a second page.
 *
 * Text is drawn with StaticLayout so right-to-left languages (for example Arabic) are shaped
 * and ordered correctly and long lines wrap by measured width.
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

    private fun isRtlLocale(): Boolean =
        TextUtils.getLayoutDirectionFromLocale(Locale.getDefault()) == View.LAYOUT_DIRECTION_RTL

    private fun draw(canvas: Canvas, report: ClinicReport) {
        val textLeft = MARGIN
        val maxWidth = (PAGE_WIDTH - MARGIN * 2).toInt()
        val bottomLimit = PAGE_HEIGHT - FOOTER_SPACE
        val rtl = isRtlLocale()
        val direction: TextDirectionHeuristic =
            if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR

        val titlePaint = paint(17f, bold = true, color = Color.rgb(62, 15, 45))
        val subtitlePaint = paint(8.5f, color = Color.rgb(111, 90, 99))
        val headingPaint = paint(10f, bold = true, color = Color.rgb(123, 45, 94))
        val bodyPaint = paint(8.5f, color = Color.rgb(42, 27, 34))
        val footerPaint = paint(7.5f, color = Color.rgb(111, 90, 99))

        var y = MARGIN
        y = drawBlock(canvas, report.title, titlePaint, textLeft, y, maxWidth, direction, rtl)
        y += 3f
        y = drawBlock(canvas, report.subtitle, subtitlePaint, textLeft, y, maxWidth, direction, rtl)
        y += 7f
        canvas.drawLine(textLeft, y, PAGE_WIDTH - MARGIN, y, paint(0.6f, color = Color.rgb(234, 221, 213)))
        y += 10f

        for (section in report.sections) {
            if (y > bottomLimit - 22f) break
            y = drawBlock(canvas, section.heading.uppercase(Locale.getDefault()), headingPaint, textLeft, y, maxWidth, direction, rtl)
            y += 3f
            for (line in section.lines) {
                if (y > bottomLimit) break
                val layout = buildLayout(line, bodyPaint, maxWidth, direction, rtl)
                if (y + layout.height > bottomLimit) {
                    // Clip the last line at the bottom of the content area.
                    val remaining = (bottomLimit - y).toInt().coerceAtLeast(0)
                    canvas.save()
                    canvas.translate(textLeft, y)
                    canvas.clipRect(0, 0, maxWidth, remaining)
                    layout.draw(canvas)
                    canvas.restore()
                    y = bottomLimit
                    break
                }
                canvas.save()
                canvas.translate(textLeft, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 1f
            }
            if (y > bottomLimit) break
            y += 8f
        }

        // Footer with the disclaimer, always at the bottom of the one page.
        var footerY = PAGE_HEIGHT - FOOTER_SPACE + 8f
        canvas.drawLine(textLeft, footerY - 9f, PAGE_WIDTH - MARGIN, footerY - 9f, paint(0.6f, color = Color.rgb(234, 221, 213)))
        for (line in report.footer) {
            val layout = buildLayout(line, footerPaint, maxWidth, direction, rtl)
            canvas.save()
            canvas.translate(textLeft, footerY)
            layout.draw(canvas)
            canvas.restore()
            footerY += layout.height + 1f
        }
    }

    private fun paint(size: Float, bold: Boolean = false, color: Int = Color.BLACK): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.create(Typeface.SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
        }

    private fun buildLayout(
        text: String,
        paint: Paint,
        maxWidth: Int,
        direction: TextDirectionHeuristic,
        rtl: Boolean,
        alignOpposite: Boolean = false
    ): StaticLayout {
        val textPaint = TextPaint(paint)
        val alignment = when {
            alignOpposite -> Layout.Alignment.ALIGN_OPPOSITE
            rtl -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_NORMAL
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, textPaint, maxWidth.coerceAtLeast(1))
            .setAlignment(alignment)
            .setTextDirection(direction)
            .setIncludePad(false)
            .setLineSpacing(1.5f, 1f)
            .build()
    }

    private fun drawBlock(
        canvas: Canvas,
        text: String,
        paint: Paint,
        left: Float,
        top: Float,
        maxWidth: Int,
        direction: TextDirectionHeuristic,
        rtl: Boolean
    ): Float {
        if (text.isBlank()) return top
        val layout = buildLayout(text, paint, maxWidth, direction, rtl)
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
        return top + layout.height
    }
}
