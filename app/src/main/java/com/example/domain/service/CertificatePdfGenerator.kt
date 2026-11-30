package com.example.domain.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.model.Certificate
import java.io.File
import java.io.FileOutputStream

object CertificatePdfGenerator {

    fun generateAndSharePdf(context: Context, certificate: Certificate): Result<Uri> {
        return try {
            val document = PdfDocument()
            // A4 Landscape in points (72 dpi): 842 x 595
            val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            // Pure black background matching FUTURE identity
            canvas.drawColor(Color.BLACK)

            // Outer glowing white frame
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRect(28f, 28f, 814f, 567f, borderPaint)

            val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(140, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRect(40f, 40f, 802f, 555f, innerBorderPaint)

            // Brand header
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 38f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.18f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("FUTURE", 421f, 108f, logoPaint)

            val sloganPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                letterSpacing = 0.25f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("VISION FUTURE OF TECHNOLOGY", 421f, 128f, sloganPaint)

            // Certificate Title
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("CERTIFICADO DIGITAL DE CONCLUSÃO", 421f, 195f, titlePaint)

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                textSize = 16f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Certificamos que", 421f, 240f, bodyPaint)

            val studentText = certificate.studentName.uppercase()
            val studentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 32f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            while (studentPaint.measureText(studentText) > 720f && studentPaint.textSize > 16f) {
                studentPaint.textSize -= 2f
            }
            canvas.drawText(studentText, 421f, 286f, studentPaint)

            canvas.drawText(
                "concluiu com aproveitamento de ${certificate.finalScore}% o curso de",
                421f,
                332f,
                bodyPaint
            )

            val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            while (coursePaint.measureText(certificate.courseTitle) > 720f && coursePaint.textSize > 14f) {
                coursePaint.textSize -= 1.5f
            }
            canvas.drawText(certificate.courseTitle, 421f, 374f, coursePaint)

            canvas.drawText(
                "Carga horária total: ${certificate.formatWorkloadFull()}  •  Concluído em: ${certificate.issuedAtLabel}",
                421f,
                420f,
                bodyPaint
            )

            // Validation box
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 13f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "CÓDIGO DE AUTENTICIDADE: ${certificate.validationCode}",
                421f,
                492f,
                footerPaint
            )
            canvas.drawText(
                "Validação disponível na Plataforma FUTURE — Área de Certificados",
                421f,
                516f,
                sloganPaint
            )

            document.finishPage(page)

            val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
            // Remove PDFs temporários com mais de 24h para minimizar exposição de PII em cache
            val staleCutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < staleCutoff) {
                    file.delete()
                }
            }
            val safeCode = certificate.validationCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
                .ifBlank { "VALID" }
            val outFile = File(dir, "FUTURE_Certificado_$safeCode.pdf")
            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Certificado FUTURE - ${certificate.courseTitle}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Compartilhar ou salvar certificado PDF")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
