package ir.porsa.app.data.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import ir.porsa.app.R
import ir.porsa.app.domain.model.TestResult
import ir.porsa.app.ui.common.formatPersianDateTime
import ir.porsa.app.ui.common.toPersianDigits
import java.io.File
import java.io.FileOutputStream

object PersianPdfReportGenerator {

    fun generateReportPdf(context: Context, result: TestResult): File {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val regularTf = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        val boldTf = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD

        val document = PdfDocument()
        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        fun newPage() {
            document.finishPage(page)
            pageNum++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
        }

        // Header banner
        val bannerPaint = Paint().apply { color = Color.parseColor("#3B3B98") }
        canvas.drawRoundRect(RectF(margin, 32f, pageWidth - margin, 118f), 16f, 16f, bannerPaint)

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = boldTf
        }
        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E7FF")
            textSize = 11f
            typeface = regularTf
        }

        drawRtlText(canvas, "پُرسا (Porsa) — کارنامه علمی روان‌سنجی", margin + 16f, 44f, contentWidth - 32, headerTitlePaint)
        drawRtlText(canvas, result.testTitle.toPersianDigits(), margin + 16f, 72f, contentWidth - 32, headerSubPaint)
        drawRtlText(
            canvas,
            "تاریخ ارزیابی: ${formatPersianDateTime(result.completedAtMillis)}".toPersianDigits(),
            margin + 16f,
            92f,
            contentWidth - 32,
            headerSubPaint,
        )

        var y = 136f

        // Primary Result Box
        val boxBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val boxStroke = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 72f), 12f, 12f, boxBg)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 72f), 12f, 12f, boxStroke)

        val scorePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D9488")
            textSize = 20f
            typeface = boldTf
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = boldTf
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 11.5f
            typeface = regularTf
        }

        drawRtlText(canvas, "نتیجه شاخص: ${result.primaryScoreDisplay}".toPersianDigits(), margin + 14f, y + 14f, contentWidth - 28, scorePaint)
        drawRtlText(canvas, result.classificationTitle.toPersianDigits(), margin + 14f, y + 44f, contentWidth - 28, labelPaint)
        y += 90f

        // Scientific Summary
        y += drawRtlText(canvas, "تحلیل علمی:", margin, y, contentWidth, labelPaint) + 4f
        y += drawRtlText(canvas, result.scientificSummary.toPersianDigits(), margin, y, contentWidth, bodyPaint) + 14f

        // Subscales
        y += drawRtlText(canvas, "جزئیات زیرمقیاس‌ها:", margin, y, contentWidth, labelPaint) + 6f
        for (sub in result.subscales) {
            if (y > pageHeight - 90f) {
                newPage()
                y = 44f
            }
            val line = "• ${sub.label}: ${sub.secondaryText}".toPersianDigits()
            y += drawRtlText(canvas, line, margin + 8f, y, contentWidth - 16, bodyPaint) + 5f
        }

        y += 10f
        if (result.recommendations.isNotEmpty()) {
            if (y > pageHeight - 100f) {
                newPage()
                y = 44f
            }
            y += drawRtlText(canvas, "راهکارها و پیشنهادهای تخصصی:", margin, y, contentWidth, labelPaint) + 6f
            for (rec in result.recommendations) {
                if (y > pageHeight - 80f) {
                    newPage()
                    y = 44f
                }
                y += drawRtlText(canvas, "• ${rec.toPersianDigits()}", margin + 8f, y, contentWidth - 16, bodyPaint) + 6f
            }
        }

        document.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "porsa_${result.testId}_${result.completedAtMillis}.pdf")
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        return file
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        paint: TextPaint,
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }
}
