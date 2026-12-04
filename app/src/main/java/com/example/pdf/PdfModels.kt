package com.example.pdf

import java.util.UUID

data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1.0f
)

data class StrokeModel(
    val id: String = UUID.randomUUID().toString(),
    val points: List<StrokePoint>,
    val color: Long,
    val strokeWidth: Float,
    val isHighlighter: Boolean = false,
    val pageIndex: Int
)

enum class ShapeType {
    LINE,
    RECTANGLE,
    CIRCLE
}

data class ShapeModel(
    val id: String = UUID.randomUUID().toString(),
    val type: ShapeType,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val color: Long,
    val strokeWidth: Float,
    val isFilled: Boolean = false,
    val pageIndex: Int
)

data class TextAnnotationModel(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val text: String,
    val fontSize: Float = 14f,
    val color: Long,
    val pageIndex: Int
)

enum class BlankPageTemplate(val displayName: String, val isDark: Boolean) {
    BLACK_BLANK("Pitch Black Blank", true),
    WHITE_BLANK("Pure White Blank", false),
    BLACK_RULED("Black Ruled Paper", true),
    WHITE_RULED("White Ruled Paper", false),
    BLACK_GRAPH("Black Graph Paper", true),
    WHITE_GRAPH("White Graph Paper", false),
    DOTTED("Dotted Matrix Paper", false),
    CUSTOM_SOLID("Custom Solid Color", false)
}

enum class PageInsertPosition(val label: String) {
    BEFORE_CURRENT("Before current page"),
    AFTER_CURRENT("After current page"),
    AT_INDEX("At specific page")
}

sealed class SaveStatus {
    object Idle : SaveStatus()
    object Saving : SaveStatus()
    data class Saved(val timestamp: Long = System.currentTimeMillis()) : SaveStatus()
    data class Error(val message: String) : SaveStatus()
}

enum class ToolMode {
    PEN,
    PENCIL,
    HIGHLIGHTER,
    ERASER,
    TEXT,
    STICKY_NOTE,
    SHAPE,
    LASSO
}
