package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.example.data.db.BookmarkEntity
import com.example.data.db.DocumentEntity
import com.example.data.db.FormulaEntity
import com.example.data.db.PageStatusEntity
import com.example.data.db.PageStudyStatus
import com.example.data.repository.InkBookRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object SampleDocumentGenerator {

    suspend fun ensureSampleDocuments(context: Context, repository: InkBookRepository) = withContext(Dispatchers.IO) {
        val samplesDir = File(context.filesDir, "samples")
        if (!samplesDir.exists()) {
            samplesDir.mkdirs()
        }

        // 1. Quick Start Guide
        val guideFile = File(samplesDir, "INKBOOK_Quick_Start_Guide.pdf")
        if (!guideFile.exists() || guideFile.length() == 0L) {
            generateQuickStartGuide(guideFile)
        }
        val existingGuide = repository.getDocumentByPath(guideFile.absolutePath)
        if (existingGuide == null) {
            val id = repository.insertDocument(
                DocumentEntity(
                    title = "INKBOOK Quick Start Guide",
                    filePath = guideFile.absolutePath,
                    pageCount = 3,
                    isBundledSample = true,
                    isFavorite = true
                )
            )
            repository.addBookmark(id, 0, "Welcome & Gestures")
            repository.addBookmark(id, 1, "Blank Page Insertion")
            repository.setPageStatus(id, 0, PageStudyStatus.COMPLETED)
            repository.setPageStatus(id, 1, PageStudyStatus.READING)
        }

        // 2. Biology Study Notebook
        val biologyFile = File(samplesDir, "Biology_Cellular_Energy_Notes.pdf")
        if (!biologyFile.exists() || biologyFile.length() == 0L) {
            generateBiologyNotes(biologyFile)
        }
        val existingBio = repository.getDocumentByPath(biologyFile.absolutePath)
        if (existingBio == null) {
            val id = repository.insertDocument(
                DocumentEntity(
                    title = "Biology: Cellular Energy & Respiration",
                    filePath = biologyFile.absolutePath,
                    pageCount = 4,
                    isBundledSample = true,
                    isFavorite = false
                )
            )
            repository.addBookmark(id, 0, "Chapter 7 Overview")
            repository.addBookmark(id, 1, "Light Reactions & ATP")
            repository.addBookmark(id, 3, "Respiration Formulas")
            repository.setPageStatus(id, 0, PageStudyStatus.READING)
            repository.setPageStatus(id, 3, PageStudyStatus.REVISE_AGAIN)
            repository.addFormula(
                FormulaEntity(
                    documentId = id,
                    pageIndex = 3,
                    formulaName = "Photosynthesis Overall Reaction",
                    formulaExpression = "6CO2 + 6H2O + Light -> C6H12O6 + 6O2",
                    tags = "Biology, Photosynthesis"
                )
            )
            repository.addFormula(
                FormulaEntity(
                    documentId = id,
                    pageIndex = 3,
                    formulaName = "Cellular Respiration Overall Reaction",
                    formulaExpression = "C6H12O6 + 6O2 -> 6CO2 + 6H2O + 36-38 ATP",
                    tags = "Biology, Respiration, Energy"
                )
            )
        }
    }

    private fun generateQuickStartGuide(destFile: File) {
        val document = PdfDocument()
        val width = 595
        val height = 842

        val bgPaint = Paint().apply { isAntiAlias = true }
        val titlePaint = Paint().apply {
            isAntiAlias = true
            textSize = 24f
            color = Color.parseColor("#0F1117")
            isFakeBoldText = true
        }
        val subtitlePaint = Paint().apply {
            isAntiAlias = true
            textSize = 14f
            color = Color.parseColor("#4E80EE")
            isFakeBoldText = true
        }
        val textPaint = Paint().apply {
            isAntiAlias = true
            textSize = 12f
            color = Color.parseColor("#2A2F42")
        }
        val cardPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#F0F2F6")
        }
        val accentLinePaint = Paint().apply {
            isAntiAlias = true
            strokeWidth = 2f
            color = Color.parseColor("#4E80EE")
        }

        // --- PAGE 1: Welcome & Gestures ---
        val pageInfo1 = PdfDocument.PageInfo.Builder(width, height, 1).create()
        val page1 = document.startPage(pageInfo1)
        val canvas1 = page1.canvas
        canvas1.drawColor(Color.WHITE)

        // Header band
        bgPaint.color = Color.parseColor("#0F1117")
        canvas1.drawRect(0f, 0f, width.toFloat(), 110f, bgPaint)
        titlePaint.color = Color.WHITE
        canvas1.drawText("INKBOOK", 40f, 50f, titlePaint)
        subtitlePaint.color = Color.parseColor("#4E80EE")
        canvas1.drawText("Your PDFs. Your handwriting. Your notebook.", 40f, 75f, subtitlePaint)

        // Section 1: Touch & Stylus Model
        var y = 145f
        titlePaint.color = Color.parseColor("#0F1117")
        titlePaint.textSize = 18f
        canvas1.drawText("1. Dual-Touch Interaction Model", 40f, y, titlePaint)
        y += 10f
        canvas1.drawLine(40f, y, width - 40f, y, accentLinePaint)
        y += 25f

        // Card 1
        canvas1.drawRoundRect(RectF(40f, y, width - 40f, y + 65f), 12f, 12f, cardPaint)
        subtitlePaint.color = Color.parseColor("#0F1117")
        canvas1.drawText("✍️  One-Finger Writing & Highlighting", 55f, y + 26f, subtitlePaint)
        canvas1.drawText("Touch with 1 finger to write, draw, highlight, or erase. 0ms latency handwriting.", 55f, y + 48f, textPaint)
        y += 80f

        // Card 2
        canvas1.drawRoundRect(RectF(40f, y, width - 40f, y + 65f), 12f, 12f, cardPaint)
        canvas1.drawText("✋  Two-Finger Pan & Pinch-to-Zoom", 55f, y + 26f, subtitlePaint)
        canvas1.drawText("Use 2 fingers to smoothly scroll through pages and zoom up to 500%.", 55f, y + 48f, textPaint)
        y += 80f

        // Card 3
        canvas1.drawRoundRect(RectF(40f, y, width - 40f, y + 65f), 12f, 12f, cardPaint)
        canvas1.drawText("✒️  Hardware Stylus Priority & Palm Rejection", 55f, y + 26f, subtitlePaint)
        canvas1.drawText("Stylus inputs automatically trigger natural pressure-sensitive ink lines.", 55f, y + 48f, textPaint)
        y += 95f

        // Section 2: Floating Toolbar
        canvas1.drawText("2. The Floating Annotation Pen", 40f, y, titlePaint)
        y += 10f
        canvas1.drawLine(40f, y, width - 40f, y, accentLinePaint)
        y += 25f
        canvas1.drawText("Tap the floating Pen FAB on the right edge to expand tools:", 40f, y, textPaint)
        y += 20f
        canvas1.drawText("• Pen: 8 study-tuned colors with adjustable thickness.", 50f, y, textPaint)
        y += 18f
        canvas1.drawText("• Highlighter: Semi-transparent marker with blend overlay.", 50f, y, textPaint)
        y += 18f
        canvas1.drawText("• Eraser: Fast stroke removal and object wiping.", 50f, y, textPaint)
        y += 18f
        canvas1.drawText("• Sticky Note & Shapes: Drop expandable notes, lines, and boxes.", 50f, y, textPaint)
        y += 18f
        canvas1.drawText("• Autosave: Changes commit directly into this PDF file automatically.", 50f, y, textPaint)

        document.finishPage(page1)

        // --- PAGE 2: Blank Study Pages ---
        val pageInfo2 = PdfDocument.PageInfo.Builder(width, height, 2).create()
        val page2 = document.startPage(pageInfo2)
        val canvas2 = page2.canvas
        canvas2.drawColor(Color.WHITE)

        bgPaint.color = Color.parseColor("#0F1117")
        canvas2.drawRect(0f, 0f, width.toFloat(), 80f, bgPaint)
        titlePaint.color = Color.WHITE
        titlePaint.textSize = 20f
        canvas2.drawText("Inserting Blank Study Pages", 40f, 50f, titlePaint)

        y = 115f
        titlePaint.color = Color.parseColor("#0F1117")
        titlePaint.textSize = 16f
        canvas2.drawText("Make Any PDF Behave Like a Physical Notebook", 40f, y, titlePaint)
        y += 10f
        canvas2.drawLine(40f, y, width - 40f, y, accentLinePaint)
        y += 25f
        canvas2.drawText("Tap '+ Insert Page' to add real PDF pages between existing textbook pages:", 40f, y, textPaint)
        y += 25f

        val templates = listOf(
            "Pitch Black Blank Page" to "Default study page. High-contrast neon/white writing.",
            "White Blank Page" to "Traditional clean white canvas.",
            "Black Ruled Paper" to "Dark paper with subtle cyan horizontal guide lines.",
            "White Ruled Paper" to "Classic notebook lines with margin boundary.",
            "Graph & Grid Paper" to "20pt grid lines for mathematics, physics, and diagrams.",
            "Dotted Matrix Paper" to "Subtle matrix dots for bullet journaling and schematics."
        )

        for ((name, desc) in templates) {
            canvas2.drawRoundRect(RectF(40f, y, width - 40f, y + 48f), 8f, 8f, cardPaint)
            subtitlePaint.color = Color.parseColor("#0F1117")
            canvas2.drawText(name, 55f, y + 20f, subtitlePaint)
            canvas2.drawText(desc, 55f, y + 38f, textPaint)
            y += 56f
        }

        y += 15f
        canvas2.drawText("All inserted pages become genuine permanent PDF pages viewable anywhere.", 40f, y, subtitlePaint)

        document.finishPage(page2)

        // --- PAGE 3: Study Practice Canvas ---
        val pageInfo3 = PdfDocument.PageInfo.Builder(width, height, 3).create()
        val page3 = document.startPage(pageInfo3)
        val canvas3 = page3.canvas
        // Dark practice canvas
        canvas3.drawColor(Color.parseColor("#0F1117"))

        titlePaint.color = Color.WHITE
        titlePaint.textSize = 20f
        canvas3.drawText("3. Handwriting Practice Canvas", 40f, 50f, titlePaint)
        subtitlePaint.color = Color.parseColor("#00E5FF")
        canvas3.drawText("Try writing with neon white, yellow, or cyan pen on this dark page!", 40f, 75f, subtitlePaint)

        val gridPaint = Paint().apply {
            color = Color.parseColor("#1F2432")
            strokeWidth = 0.75f
        }
        var gy = 100f
        while (gy < height - 60f) {
            canvas3.drawLine(40f, gy, width - 40f, gy, gridPaint)
            gy += 30f
        }

        val promptPaint = Paint().apply {
            color = Color.parseColor("#4A5568")
            textSize = 14f
            isAntiAlias = true
        }
        canvas3.drawText("[ Write your notes, formulas, or test your stylus here ]", 140f, 300f, promptPaint)

        document.finishPage(page3)

        val fos = FileOutputStream(destFile)
        document.writeTo(fos)
        fos.close()
        document.close()
    }

    private fun generateBiologyNotes(destFile: File) {
        val document = PdfDocument()
        val width = 595
        val height = 842

        val titlePaint = Paint().apply {
            isAntiAlias = true
            textSize = 22f
            color = Color.parseColor("#1B5E20") // Biology green
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            isAntiAlias = true
            textSize = 15f
            color = Color.parseColor("#2E7D32")
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            isAntiAlias = true
            textSize = 11.5f
            color = Color.parseColor("#263238")
        }
        val boxPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#E8F5E9")
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#81C784")
            strokeWidth = 1.5f
        }

        // --- Page 1: Chapter Overview ---
        val pageInfo1 = PdfDocument.PageInfo.Builder(width, height, 1).create()
        val page1 = document.startPage(pageInfo1)
        val c1 = page1.canvas
        c1.drawColor(Color.WHITE)

        c1.drawRect(0f, 0f, width.toFloat(), 70f, Paint().apply { color = Color.parseColor("#E8F5E9") })
        c1.drawText("Chapter 7: Cellular Energy & Respiration", 40f, 45f, titlePaint)

        var y = 100f
        c1.drawText("1. Key Concepts: Energy in Biological Systems", 40f, y, headerPaint)
        y += 8f
        c1.drawLine(40f, y, width - 40f, y, linePaint)
        y += 22f

        c1.drawText("Living organisms require a continuous supply of free energy to maintain order,", 40f, y, bodyPaint); y += 18f
        c1.drawText("synthesize cellular components, and perform mechanical and chemical work.", 40f, y, bodyPaint); y += 18f
        c1.drawText("ATP (Adenosine Triphosphate) acts as the universal chemical energy currency.", 40f, y, bodyPaint); y += 30f

        c1.drawRoundRect(RectF(40f, y, width - 40f, y + 80f), 10f, 10f, boxPaint)
        c1.drawText("Core Comparison: Autotrophs vs Heterotrophs", 55f, y + 25f, headerPaint)
        c1.drawText("• Photoautotrophs: Convert light energy into chemical bonds (sugars).", 55f, y + 45f, bodyPaint)
        c1.drawText("• Heterotrophs: Oxidize organic carbon compounds to release metabolic ATP.", 55f, y + 65f, bodyPaint)
        y += 110f

        c1.drawText("2. Chloroplast Structure & Light Harvesting", 40f, y, headerPaint)
        y += 8f
        c1.drawLine(40f, y, width - 40f, y, linePaint)
        y += 22f
        c1.drawText("Photosynthesis takes place within specialized chloroplast organelles:", 40f, y, bodyPaint); y += 18f
        c1.drawText("• Thylakoids: Flattened sac-like membranes containing chlorophyll complexes.", 50f, y, bodyPaint); y += 18f
        c1.drawText("• Granum: Stack of organized thylakoids maximizing light absorption surface.", 50f, y, bodyPaint); y += 18f
        c1.drawText("• Stroma: Fluid-filled cavity surrounding thylakoids; site of the Calvin cycle.", 50f, y, bodyPaint)

        document.finishPage(page1)

        // --- Page 2: Light Reactions ---
        val pageInfo2 = PdfDocument.PageInfo.Builder(width, height, 2).create()
        val page2 = document.startPage(pageInfo2)
        val c2 = page2.canvas
        c2.drawColor(Color.WHITE)

        c2.drawText("The Light-Dependent Reactions", 40f, 45f, titlePaint)
        y = 80f
        c2.drawLine(40f, y, width - 40f, y, linePaint)
        y += 25f

        c2.drawText("Occurs across the thylakoid membrane using photon energy:", 40f, y, bodyPaint); y += 22f
        c2.drawText("Step A: Photosystem II (P680) absorbs photons, exciting electrons.", 50f, y, bodyPaint); y += 18f
        c2.drawText("Step B: Photolysis splits H2O -> 2H+ + 2e- + 1/2 O2 (releasing Oxygen).", 50f, y, bodyPaint); y += 18f
        c2.drawText("Step C: Electron Transport Chain pumps protons into the thylakoid lumen.", 50f, y, bodyPaint); y += 18f
        c2.drawText("Step D: ATP Synthase drives chemiosmosis: ADP + Pi -> ATP.", 50f, y, bodyPaint); y += 18f
        c2.drawText("Step E: Photosystem I (P700) re-energizes electrons to reduce NADP+ -> NADPH.", 50f, y, bodyPaint)

        y += 50f
        c2.drawRoundRect(RectF(40f, y, width - 40f, y + 160f), 10f, 10f, boxPaint)
        c2.drawText("Study Exercise: Draw the Z-Scheme Diagram Below", 55f, y + 28f, headerPaint)
        c2.drawText("[ Use your Pen & Highlighter tools to sketch the electron transport path ]", 55f, y + 55f, Paint().apply {
            color = Color.GRAY
            textSize = 12f
        })

        document.finishPage(page2)

        // --- Page 3: The Calvin Cycle ---
        val pageInfo3 = PdfDocument.PageInfo.Builder(width, height, 3).create()
        val page3 = document.startPage(pageInfo3)
        val c3 = page3.canvas
        c3.drawColor(Color.WHITE)

        c3.drawText("The Calvin Cycle (Light-Independent)", 40f, 45f, titlePaint)
        y = 80f
        c3.drawLine(40f, y, width - 40f, y, linePaint)
        y += 25f

        c3.drawText("Takes place in the stroma and synthesizes G3P glyceraldehyde:", 40f, y, bodyPaint); y += 22f
        c3.drawText("1. Carbon Fixation: RuBisCO catalyzes CO2 + RuBP (5C) -> 3-PGA (3C).", 50f, y, bodyPaint); y += 20f
        c3.drawText("2. Reduction: ATP and NADPH convert 3-PGA into G3P sugars.", 50f, y, bodyPaint); y += 20f
        c3.drawText("3. Regeneration: 5 G3P molecules use ATP to regenerate 3 RuBP acceptors.", 50f, y, bodyPaint); y += 30f

        c3.drawRoundRect(RectF(40f, y, width - 40f, y + 90f), 10f, 10f, Paint().apply { color = Color.parseColor("#FFF8E1") })
        c3.drawText("⚠️ Key Exam Concept: Stoichiometry of G3P", 55f, y + 28f, Paint().apply {
            color = Color.parseColor("#F57F17")
            isFakeBoldText = true
            textSize = 14f
        })
        c3.drawText("For every 3 molecules of CO2 entering the cycle, 1 net G3P is exported.", 55f, y + 50f, bodyPaint)
        c3.drawText("Two net G3P molecules are required to synthesize one Glucose (C6H12O6).", 55f, y + 70f, bodyPaint)

        document.finishPage(page3)

        // --- Page 4: Formulas & Respiration Summary ---
        val pageInfo4 = PdfDocument.PageInfo.Builder(width, height, 4).create()
        val page4 = document.startPage(pageInfo4)
        val c4 = page4.canvas
        c4.drawColor(Color.WHITE)

        c4.drawText("Summary Formulas & Revision Sheet", 40f, 45f, titlePaint)
        y = 80f
        c4.drawLine(40f, y, width - 40f, y, linePaint)
        y += 25f

        c4.drawRoundRect(RectF(40f, y, width - 40f, y + 75f), 10f, 10f, boxPaint)
        c4.drawText("Photosynthesis Net Equation", 55f, y + 25f, headerPaint)
        c4.drawText("6 CO2  +  6 H2O  +  Photons  -->  C6H12O6  +  6 O2", 55f, y + 52f, Paint().apply {
            textSize = 14f
            isFakeBoldText = true
            color = Color.parseColor("#1B5E20")
        })
        y += 95f

        c4.drawRoundRect(RectF(40f, y, width - 40f, y + 75f), 10f, 10f, boxPaint)
        c4.drawText("Aerobic Cellular Respiration Net Equation", 55f, y + 25f, headerPaint)
        c4.drawText("C6H12O6  +  6 O2  -->  6 CO2  +  6 H2O  +  36-38 ATP", 55f, y + 52f, Paint().apply {
            textSize = 14f
            isFakeBoldText = true
            color = Color.parseColor("#0D47A1")
        })
        y += 105f

        c4.drawText("Formula Collection Reminder:", 40f, y, headerPaint); y += 20f
        c4.drawText("You can open the Study Workspace drawer to view saved formulas,", 40f, y, bodyPaint); y += 18f
        c4.drawText("mark this page for Revision ('Revise Again'), or add bookmarks.", 40f, y, bodyPaint)

        document.finishPage(page4)

        val fos = FileOutputStream(destFile)
        document.writeTo(fos)
        fos.close()
        document.close()
    }
}
