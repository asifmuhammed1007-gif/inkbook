package com.example.ui.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Note
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.db.StickyNoteEntity
import com.example.pdf.ShapeModel
import com.example.pdf.ShapeType
import com.example.pdf.StrokeModel
import com.example.pdf.StrokePoint
import com.example.pdf.TextAnnotationModel
import com.example.pdf.ToolMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun PdfGestureCanvas(
    bitmap: Bitmap?,
    pageIndex: Int,
    scale: Float,
    panOffset: Offset,
    isDrawingMode: Boolean,
    currentTool: ToolMode,
    selectedColor: Long,
    strokeWidth: Float,
    strokes: List<StrokeModel>,
    shapes: List<ShapeModel>,
    textAnnotations: List<TextAnnotationModel>,
    stickyNotes: List<StickyNoteEntity>,
    onTransformChanged: (scale: Float, pan: Offset) -> Unit,
    onStrokeAdded: (StrokeModel) -> Unit,
    onShapeAdded: (ShapeModel) -> Unit,
    onEraseAt: (Offset) -> Unit,
    onStickyNoteClicked: (StickyNoteEntity) -> Unit,
    onDropStickyNoteAt: (xRatio: Float, yRatio: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Current in-progress stroke points
    val currentPoints = remember { mutableStateListOf<StrokePoint>() }
    var currentShapeStart by remember { mutableStateOf<Offset?>(null) }
    var currentShapeEnd by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F1117))
            .testTag("pdf_gesture_canvas")
    ) {
        val containerWidth = constraints.maxWidth.toFloat()
        val containerHeight = constraints.maxHeight.toFloat()

        // Calculate aspect fit sizing for the PDF page
        val bmpWidth = bitmap?.width?.toFloat() ?: 1080f
        val bmpHeight = bitmap?.height?.toFloat() ?: 1920f
        val aspectFitScale = min(containerWidth / bmpWidth, containerHeight / bmpHeight)
        val renderedWidth = bmpWidth * aspectFitScale
        val renderedHeight = bmpHeight * aspectFitScale

        val baseOffsetX = (containerWidth - renderedWidth) / 2f
        val baseOffsetY = (containerHeight - renderedHeight) / 2f

        // Helper to convert screen touch coords to page-relative coords
        fun screenToPage(screenX: Float, screenY: Float): Offset {
            val localX = (screenX - baseOffsetX - panOffset.x) / scale
            val localY = (screenY - baseOffsetY - panOffset.y) / scale
            return Offset(localX, localY)
        }

        fun pageToScreen(pageX: Float, pageY: Float): Offset {
            val screenX = pageX * scale + baseOffsetX + panOffset.x
            val screenY = pageY * scale + baseOffsetY + panOffset.y
            return Offset(screenX, screenY)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isDrawingMode, currentTool, scale, panOffset, selectedColor, strokeWidth) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val changes = event.changes
                            val pointerCount = changes.size

                            if (pointerCount >= 2) {
                                // --- DUAL-TOUCH: PAN & ZOOM GESTURE ---
                                // If user was drawing with 1 finger before second finger hit, cancel in-progress stroke
                                currentPoints.clear()
                                currentShapeStart = null
                                currentShapeEnd = null

                                val p0 = changes[0].position
                                val p1 = changes[1].position
                                val prevP0 = changes[0].previousPosition
                                val prevP1 = changes[1].previousPosition

                                val currentCentroid = Offset((p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
                                val prevCentroid = Offset((prevP0.x + prevP1.x) / 2f, (prevP0.y + prevP1.y) / 2f)
                                val panDelta = currentCentroid - prevCentroid

                                val currentDist = distance(p0, p1)
                                val prevDist = distance(prevP0, prevP1)
                                val scaleFactor = if (prevDist > 0f) currentDist / prevDist else 1f

                                val newScale = (scale * scaleFactor).coerceIn(0.75f, 5.0f)
                                val newPan = panOffset + panDelta
                                onTransformChanged(newScale, newPan)

                                changes.forEach { it.consume() }
                            } else if (pointerCount == 1) {
                                val change = changes[0]
                                val pos = change.position

                                if (!isDrawingMode) {
                                    // In navigation mode, 1 finger also pans
                                    if (change.positionChange() != Offset.Zero) {
                                        val delta = change.positionChange()
                                        onTransformChanged(scale, panOffset + delta)
                                        change.consume()
                                    }
                                } else {
                                    // --- 1 FINGER / STYLUS WRITING & DRAWING ---
                                    val pagePos = screenToPage(pos.x, pos.y)

                                    if (currentTool == ToolMode.ERASER) {
                                        if (change.pressed) {
                                            onEraseAt(pagePos)
                                            change.consume()
                                        }
                                    } else if (currentTool == ToolMode.STICKY_NOTE) {
                                        if (change.pressed && !change.previousPressed) {
                                            val xRatio = (pagePos.x / renderedWidth).coerceIn(0.05f, 0.95f)
                                            val yRatio = (pagePos.y / renderedHeight).coerceIn(0.05f, 0.95f)
                                            onDropStickyNoteAt(xRatio, yRatio)
                                            change.consume()
                                        }
                                    } else if (currentTool == ToolMode.SHAPE) {
                                        if (change.pressed && !change.previousPressed) {
                                            currentShapeStart = pagePos
                                            currentShapeEnd = pagePos
                                            change.consume()
                                        } else if (change.pressed && change.previousPressed) {
                                            currentShapeEnd = pagePos
                                            change.consume()
                                        } else if (!change.pressed && change.previousPressed) {
                                            val start = currentShapeStart
                                            val end = currentShapeEnd
                                            if (start != null && end != null && distance(start, end) > 5f) {
                                                onShapeAdded(
                                                    ShapeModel(
                                                        type = ShapeType.RECTANGLE,
                                                        startX = start.x,
                                                        startY = start.y,
                                                        endX = end.x,
                                                        endY = end.y,
                                                        color = selectedColor,
                                                        strokeWidth = strokeWidth,
                                                        pageIndex = pageIndex
                                                    )
                                                )
                                            }
                                            currentShapeStart = null
                                            currentShapeEnd = null
                                            change.consume()
                                        }
                                    } else {
                                        // PEN, PENCIL, HIGHLIGHTER
                                        if (change.pressed && !change.previousPressed) {
                                            currentPoints.clear()
                                            currentPoints.add(StrokePoint(pagePos.x, pagePos.y, change.pressure))
                                            change.consume()
                                        } else if (change.pressed && change.previousPressed) {
                                            currentPoints.add(StrokePoint(pagePos.x, pagePos.y, change.pressure))
                                            change.consume()
                                        } else if (!change.pressed && change.previousPressed) {
                                            if (currentPoints.size >= 2) {
                                                val isHighlighter = (currentTool == ToolMode.HIGHLIGHTER)
                                                onStrokeAdded(
                                                    StrokeModel(
                                                        points = currentPoints.toList(),
                                                        color = selectedColor,
                                                        strokeWidth = if (isHighlighter) strokeWidth * 3.5f else strokeWidth,
                                                        isHighlighter = isHighlighter,
                                                        pageIndex = pageIndex
                                                    )
                                                )
                                            }
                                            currentPoints.clear()
                                            change.consume()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            // Main Canvas rendering the PDF page bitmap + vector annotations
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                // 1. Draw PDF Page Bitmap
                if (bitmap != null && !bitmap.isRecycled) {
                    val destX = baseOffsetX + panOffset.x
                    val destY = baseOffsetY + panOffset.y
                    val destWidth = renderedWidth * scale
                    val destHeight = renderedHeight * scale

                    drawImage(
                        image = bitmap.asImageBitmap(),
                        dstOffset = IntOffset(destX.roundToInt(), destY.roundToInt()),
                        dstSize = IntSize(destWidth.roundToInt(), destHeight.roundToInt())
                    )
                }

                // 2. Draw Committed Page Strokes
                for (stroke in strokes) {
                    if (stroke.points.size < 2) continue
                    val path = Path()
                    val p0 = pageToScreen(stroke.points[0].x, stroke.points[0].y)
                    path.moveTo(p0.x, p0.y)

                    for (i in 1 until stroke.points.size) {
                        val pt = pageToScreen(stroke.points[i].x, stroke.points[i].y)
                        path.lineTo(pt.x, pt.y)
                    }

                    val color = Color(stroke.color)
                    val alpha = if (stroke.isHighlighter) 0.38f else 1.0f
                    val blendMode = if (stroke.isHighlighter) BlendMode.SrcOver else BlendMode.SrcOver

                    drawPath(
                        path = path,
                        color = color.copy(alpha = alpha),
                        style = Stroke(
                            width = stroke.strokeWidth * scale,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        ),
                        blendMode = blendMode
                    )
                }

                // 3. Draw Shapes
                for (shape in shapes) {
                    val sStart = pageToScreen(shape.startX, shape.startY)
                    val sEnd = pageToScreen(shape.endX, shape.endY)
                    val minX = min(sStart.x, sEnd.x)
                    val minY = min(sStart.y, sEnd.y)
                    val w = max(2f, (sStart.x - sEnd.x).let { if (it < 0) -it else it })
                    val h = max(2f, (sStart.y - sEnd.y).let { if (it < 0) -it else it })

                    when (shape.type) {
                        ShapeType.LINE -> {
                            drawLine(
                                color = Color(shape.color),
                                start = sStart,
                                end = sEnd,
                                strokeWidth = shape.strokeWidth * scale,
                                cap = StrokeCap.Round
                            )
                        }
                        ShapeType.RECTANGLE -> {
                            drawRect(
                                color = Color(shape.color),
                                topLeft = Offset(minX, minY),
                                size = Size(w, h),
                                style = Stroke(width = shape.strokeWidth * scale)
                            )
                        }
                        ShapeType.CIRCLE -> {
                            drawOval(
                                color = Color(shape.color),
                                topLeft = Offset(minX, minY),
                                size = Size(w, h),
                                style = Stroke(width = shape.strokeWidth * scale)
                            )
                        }
                    }
                }

                // 4. Draw Current In-Progress Stroke (0ms live feedback)
                if (currentPoints.size >= 2) {
                    val livePath = Path()
                    val p0 = pageToScreen(currentPoints[0].x, currentPoints[0].y)
                    livePath.moveTo(p0.x, p0.y)
                    for (i in 1 until currentPoints.size) {
                        val pt = pageToScreen(currentPoints[i].x, currentPoints[i].y)
                        livePath.lineTo(pt.x, pt.y)
                    }

                    val isHighlighter = (currentTool == ToolMode.HIGHLIGHTER)
                    val liveColor = Color(selectedColor).copy(alpha = if (isHighlighter) 0.4f else 1.0f)
                    val liveWidth = (if (isHighlighter) strokeWidth * 3.5f else strokeWidth) * scale

                    drawPath(
                        path = livePath,
                        color = liveColor,
                        style = Stroke(
                            width = liveWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 5. Draw Current In-Progress Shape Preview
                val sStart = currentShapeStart
                val sEnd = currentShapeEnd
                if (sStart != null && sEnd != null) {
                    val pStart = pageToScreen(sStart.x, sStart.y)
                    val pEnd = pageToScreen(sEnd.x, sEnd.y)
                    val minX = min(pStart.x, pEnd.x)
                    val minY = min(pStart.y, pEnd.y)
                    val w = max(2f, (pStart.x - pEnd.x).let { if (it < 0) -it else it })
                    val h = max(2f, (pStart.y - pEnd.y).let { if (it < 0) -it else it })

                    drawRect(
                        color = Color(selectedColor),
                        topLeft = Offset(minX, minY),
                        size = Size(w, h),
                        style = Stroke(width = strokeWidth * scale)
                    )
                }
            }

            // 6. Draw Sticky Note Pins on top of Canvas
            for (note in stickyNotes) {
                val screenPos = pageToScreen(note.xRatio * renderedWidth, note.yRatio * renderedHeight)
                Surface(
                    shape = CircleShape,
                    color = Color(note.colorHex),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .offset { IntOffset(screenPos.x.roundToInt() - 16, screenPos.y.roundToInt() - 16) }
                        .size(32.dp)
                        .pointerInput(note) {
                            detectTapGestures {
                                onStickyNoteClicked(note)
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Default.Note,
                        contentDescription = "Sticky Note",
                        tint = Color(0xFF1A1D27),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun distance(p1: Offset, p2: Offset): Float {
    val dx = p1.x - p2.x
    val dy = p1.y - p2.y
    return sqrt(dx * dx + dy * dy)
}
