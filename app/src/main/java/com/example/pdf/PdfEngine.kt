package com.example.pdf

import android.content.Context
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLine
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationSquareCircle
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object PdfEngine {

    suspend fun saveAnnotationsToPdf(
        file: File,
        strokesByPage: Map<Int, List<StrokeModel>>,
        textByPage: Map<Int, List<TextAnnotationModel>> = emptyMap(),
        shapesByPage: Map<Int, List<ShapeModel>> = emptyMap()
    ): Boolean = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext false

        var doc: PDDocument? = null
        val tempFile = File(file.parentFile, "${file.name}.tmp_${System.currentTimeMillis()}")
        try {
            doc = PDDocument.load(file)
            val numPages = doc.numberOfPages

            for (pageIndex in 0 until numPages) {
                val page = doc.getPage(pageIndex)
                val mediaBox = page.mediaBox ?: PDRectangle(595f, 842f)
                val pageHeight = mediaBox.height

                // Add strokes for this page
                val strokes = strokesByPage[pageIndex]
                if (!strokes.isNullOrEmpty()) {
                    for (stroke in strokes) {
                        if (stroke.points.size < 2) continue

                        val inkAnnotation = PDAnnotationMarkup()
                        inkAnnotation.cosObject.setName(COSName.SUBTYPE, PDAnnotationMarkup.SUB_TYPE_INK)
                        val colorLong = stroke.color
                        val r = ((colorLong shr 16) and 0xFF) / 255f
                        val g = ((colorLong shr 8) and 0xFF) / 255f
                        val b = (colorLong and 0xFF) / 255f
                        val pdColor = PDColor(floatArrayOf(r, g, b), PDDeviceRGB.INSTANCE)
                        inkAnnotation.color = pdColor

                        // Convert coordinates to PDF coordinates (bottom-left origin)
                        var minX = Float.MAX_VALUE
                        var minY = Float.MAX_VALUE
                        var maxX = Float.MIN_VALUE
                        var maxY = Float.MIN_VALUE

                        val pointPairs = FloatArray(stroke.points.size * 2)
                        for (i in stroke.points.indices) {
                            val pt = stroke.points[i]
                            val pdfX = pt.x
                            val pdfY = pageHeight - pt.y
                            pointPairs[i * 2] = pdfX
                            pointPairs[i * 2 + 1] = pdfY

                            minX = min(minX, pdfX)
                            maxX = max(maxX, pdfX)
                            minY = min(minY, pdfY)
                            maxY = max(maxY, pdfY)
                        }

                        // Border style
                        val borderStyle = PDBorderStyleDictionary()
                        borderStyle.width = stroke.strokeWidth
                        inkAnnotation.borderStyle = borderStyle

                        // Bounding rectangle with margin
                        val margin = stroke.strokeWidth + 2f
                        val rect = PDRectangle(
                            max(0f, minX - margin),
                            max(0f, minY - margin),
                            max(margin * 2, maxX - minX + margin * 2),
                            max(margin * 2, maxY - minY + margin * 2)
                        )
                        inkAnnotation.rectangle = rect

                        // Set ink path
                        inkAnnotation.setInkList(arrayOf(pointPairs))

                        if (stroke.isHighlighter) {
                            inkAnnotation.constantOpacity = 0.4f
                        }

                        page.annotations.add(inkAnnotation)
                    }
                }

                // Add text annotations for this page
                val texts = textByPage[pageIndex]
                if (!texts.isNullOrEmpty()) {
                    for (t in texts) {
                        val textAnn = PDAnnotationText()
                        textAnn.contents = t.text
                        val pdfY = pageHeight - t.y
                        textAnn.rectangle = PDRectangle(t.x, max(0f, pdfY - 24f), 150f, 24f)
                        val colorLong = t.color
                        val r = ((colorLong shr 16) and 0xFF) / 255f
                        val g = ((colorLong shr 8) and 0xFF) / 255f
                        val b = (colorLong and 0xFF) / 255f
                        textAnn.color = PDColor(floatArrayOf(r, g, b), PDDeviceRGB.INSTANCE)
                        page.annotations.add(textAnn)
                    }
                }

                // Add shapes for this page
                val shapes = shapesByPage[pageIndex]
                if (!shapes.isNullOrEmpty()) {
                    for (shape in shapes) {
                        val colorLong = shape.color
                        val r = ((colorLong shr 16) and 0xFF) / 255f
                        val g = ((colorLong shr 8) and 0xFF) / 255f
                        val b = (colorLong and 0xFF) / 255f
                        val pdColor = PDColor(floatArrayOf(r, g, b), PDDeviceRGB.INSTANCE)

                        val startPdfY = pageHeight - shape.startY
                        val endPdfY = pageHeight - shape.endY

                        val minX = min(shape.startX, shape.endX)
                        val maxX = max(shape.startX, shape.endX)
                        val minY = min(startPdfY, endPdfY)
                        val maxY = max(startPdfY, endPdfY)

                        val bs = PDBorderStyleDictionary()
                        bs.width = shape.strokeWidth

                        when (shape.type) {
                            ShapeType.LINE -> {
                                val lineAnn = PDAnnotationLine()
                                lineAnn.color = pdColor
                                lineAnn.borderStyle = bs
                                lineAnn.setLine(floatArrayOf(shape.startX, startPdfY, shape.endX, endPdfY))
                                lineAnn.rectangle = PDRectangle(minX - 4f, minY - 4f, maxX - minX + 8f, maxY - minY + 8f)
                                page.annotations.add(lineAnn)
                            }
                            ShapeType.RECTANGLE -> {
                                val sqAnn = PDAnnotationSquareCircle(PDAnnotationSquareCircle.SUB_TYPE_SQUARE)
                                sqAnn.color = pdColor
                                sqAnn.borderStyle = bs
                                sqAnn.rectangle = PDRectangle(minX, minY, max(1f, maxX - minX), max(1f, maxY - minY))
                                page.annotations.add(sqAnn)
                            }
                            ShapeType.CIRCLE -> {
                                val circleAnn = PDAnnotationSquareCircle(PDAnnotationSquareCircle.SUB_TYPE_CIRCLE)
                                circleAnn.color = pdColor
                                circleAnn.borderStyle = bs
                                circleAnn.rectangle = PDRectangle(minX, minY, max(1f, maxX - minX), max(1f, maxY - minY))
                                page.annotations.add(circleAnn)
                            }
                        }
                    }
                }
            }

            // Save to temp file atomically
            doc.save(tempFile)
            doc.close()
            doc = null

            // Atomic file replacement
            if (file.delete()) {
                tempFile.renameTo(file)
            } else {
                tempFile.copyTo(file, overwrite = true)
                tempFile.delete()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            tempFile.delete()
            false
        } finally {
            try {
                doc?.close()
            } catch (_: Exception) {}
        }
    }

    suspend fun insertBlankStudyPage(
        file: File,
        targetPageIndex: Int,
        template: BlankPageTemplate,
        customColorHex: Long? = null,
        widthPt: Float = 595f,
        heightPt: Float = 842f
    ): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0

        var doc: PDDocument? = null
        val tempFile = File(file.parentFile, "${file.name}.tmp_${System.currentTimeMillis()}")
        try {
            doc = PDDocument.load(file)
            val newPage = PDPage(PDRectangle(widthPt, heightPt))

            // Draw template background and pattern
            val contentStream = PDPageContentStream(doc, newPage)

            when (template) {
                BlankPageTemplate.BLACK_BLANK -> {
                    // Pure pitch black background
                    contentStream.setNonStrokingColor(15, 17, 23) // #0F1117 obsidian
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()
                }
                BlankPageTemplate.WHITE_BLANK -> {
                    // Pure white background
                    contentStream.setNonStrokingColor(255, 255, 255)
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()
                }
                BlankPageTemplate.BLACK_RULED -> {
                    // Black background + faint ruled lines
                    contentStream.setNonStrokingColor(15, 17, 23)
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()

                    // Subtle cyan-grey lines
                    contentStream.setStrokingColor(45, 52, 70)
                    contentStream.setLineWidth(0.75f)
                    val lineSpacing = 28f
                    var y = 50f
                    while (y < heightPt - 40f) {
                        contentStream.moveTo(36f, y)
                        contentStream.lineTo(widthPt - 36f, y)
                        contentStream.stroke()
                        y += lineSpacing
                    }
                    // Margin guide line
                    contentStream.setStrokingColor(255, 64, 129) // Pink accent margin
                    contentStream.setLineWidth(1.0f)
                    contentStream.moveTo(60f, 40f)
                    contentStream.lineTo(60f, heightPt - 40f)
                    contentStream.stroke()
                }
                BlankPageTemplate.WHITE_RULED -> {
                    contentStream.setNonStrokingColor(252, 252, 254)
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()

                    contentStream.setStrokingColor(210, 220, 235)
                    contentStream.setLineWidth(0.75f)
                    val lineSpacing = 28f
                    var y = 50f
                    while (y < heightPt - 40f) {
                        contentStream.moveTo(36f, y)
                        contentStream.lineTo(widthPt - 36f, y)
                        contentStream.stroke()
                        y += lineSpacing
                    }
                    // Pink margin
                    contentStream.setStrokingColor(255, 128, 171)
                    contentStream.setLineWidth(1.0f)
                    contentStream.moveTo(60f, 40f)
                    contentStream.lineTo(60f, heightPt - 40f)
                    contentStream.stroke()
                }
                BlankPageTemplate.BLACK_GRAPH -> {
                    contentStream.setNonStrokingColor(15, 17, 23)
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()

                    contentStream.setStrokingColor(35, 42, 60)
                    contentStream.setLineWidth(0.5f)
                    val gridSpacing = 20f
                    // Horizontal lines
                    var y = 30f
                    while (y < heightPt - 30f) {
                        contentStream.moveTo(30f, y)
                        contentStream.lineTo(widthPt - 30f, y)
                        contentStream.stroke()
                        y += gridSpacing
                    }
                    // Vertical lines
                    var x = 30f
                    while (x < widthPt - 30f) {
                        contentStream.moveTo(x, 30f)
                        contentStream.lineTo(x, heightPt - 30f)
                        contentStream.stroke()
                        x += gridSpacing
                    }
                }
                BlankPageTemplate.WHITE_GRAPH -> {
                    contentStream.setNonStrokingColor(250, 252, 255)
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()

                    contentStream.setStrokingColor(220, 228, 240)
                    contentStream.setLineWidth(0.5f)
                    val gridSpacing = 20f
                    var y = 30f
                    while (y < heightPt - 30f) {
                        contentStream.moveTo(30f, y)
                        contentStream.lineTo(widthPt - 30f, y)
                        contentStream.stroke()
                        y += gridSpacing
                    }
                    var x = 30f
                    while (x < widthPt - 30f) {
                        contentStream.moveTo(x, 30f)
                        contentStream.lineTo(x, heightPt - 30f)
                        contentStream.stroke()
                        x += gridSpacing
                    }
                }
                BlankPageTemplate.DOTTED -> {
                    contentStream.setNonStrokingColor(252, 252, 254)
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()

                    contentStream.setNonStrokingColor(180, 190, 205)
                    val dotSpacing = 20f
                    var x = 30f
                    while (x < widthPt - 30f) {
                        var y = 30f
                        while (y < heightPt - 30f) {
                            contentStream.addRect(x - 0.75f, y - 0.75f, 1.5f, 1.5f)
                            contentStream.fill()
                            y += dotSpacing
                        }
                        x += dotSpacing
                    }
                }
                BlankPageTemplate.CUSTOM_SOLID -> {
                    val colorLong = customColorHex ?: 0xFF1E2230
                    val r = ((colorLong shr 16) and 0xFF).toInt()
                    val g = ((colorLong shr 8) and 0xFF).toInt()
                    val b = (colorLong and 0xFF).toInt()
                    contentStream.setNonStrokingColor(r, g, b)
                    contentStream.addRect(0f, 0f, widthPt, heightPt)
                    contentStream.fill()
                }
            }

            contentStream.close()

            // Insert at the given page position
            val totalPages = doc.numberOfPages
            if (targetPageIndex >= totalPages) {
                doc.addPage(newPage)
            } else {
                val existingPage = doc.getPage(targetPageIndex)
                doc.pages.insertBefore(newPage, existingPage)
            }

            val newCount = doc.numberOfPages
            doc.save(tempFile)
            doc.close()
            doc = null

            if (file.delete()) {
                tempFile.renameTo(file)
            } else {
                tempFile.copyTo(file, overwrite = true)
                tempFile.delete()
            }

            newCount
        } catch (e: Exception) {
            e.printStackTrace()
            tempFile.delete()
            0
        } finally {
            try {
                doc?.close()
            } catch (_: Exception) {}
        }
    }

    suspend fun deletePage(file: File, pageIndex: Int): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0

        var doc: PDDocument? = null
        val tempFile = File(file.parentFile, "${file.name}.tmp_${System.currentTimeMillis()}")
        try {
            doc = PDDocument.load(file)
            if (doc.numberOfPages <= 1) {
                // Do not delete the only page
                doc.close()
                return@withContext 1
            }

            if (pageIndex in 0 until doc.numberOfPages) {
                doc.removePage(pageIndex)
            }

            val newCount = doc.numberOfPages
            doc.save(tempFile)
            doc.close()
            doc = null

            if (file.delete()) {
                tempFile.renameTo(file)
            } else {
                tempFile.copyTo(file, overwrite = true)
                tempFile.delete()
            }

            newCount
        } catch (e: Exception) {
            e.printStackTrace()
            tempFile.delete()
            0
        } finally {
            try {
                doc?.close()
            } catch (_: Exception) {}
        }
    }
}
