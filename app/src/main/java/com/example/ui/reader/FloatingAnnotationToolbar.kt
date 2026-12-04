package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdf.ToolMode

@Composable
fun FloatingAnnotationToolbar(
    currentTool: ToolMode,
    selectedColor: Long,
    strokeWidth: Float,
    onToolSelected: (ToolMode) -> Unit,
    onColorSelected: (Long) -> Unit,
    onStrokeWidthSelected: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showColorPalette by remember { mutableStateOf(false) }
    var showThicknessSlider by remember { mutableStateOf(false) }

    // Palette colors tuned for high-contrast study note-taking
    val studyColors = listOf(
        0xFFFFFFFF, // Pure White
        0xFFFFE600, // Electric Yellow
        0xFF00E5FF, // Cyan
        0xFFFF4081, // Neon Pink
        0xFF00E676, // Mint Green
        0xFFFF6D00, // Coral Orange
        0xFFFF1744, // Crimson Red
        0xFF121212  // Charcoal Black
    )

    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier.testTag("floating_annotation_toolbar")
    ) {
        // Expandable Palette Sub-panel
        AnimatedVisibility(
            visible = isExpanded && showColorPalette,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .width(220.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Inks & Colors",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        studyColors.take(4).forEach { colorHex ->
                            ColorSwatch(
                                colorHex = colorHex,
                                isSelected = selectedColor == colorHex,
                                onSelect = {
                                    onColorSelected(colorHex)
                                    showColorPalette = false
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        studyColors.drop(4).take(4).forEach { colorHex ->
                            ColorSwatch(
                                colorHex = colorHex,
                                isSelected = selectedColor == colorHex,
                                onSelect = {
                                    onColorSelected(colorHex)
                                    showColorPalette = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Expandable Stroke Width Sub-panel
        AnimatedVisibility(
            visible = isExpanded && showThicknessSlider,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .width(220.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Stroke Width",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${strokeWidth.toInt()} pt",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Slider(
                        value = strokeWidth,
                        onValueChange = { onStrokeWidthSelected(it) },
                        valueRange = 1f..14f,
                        steps = 12
                    )
                }
            }
        }

        // Expanded Main Tool Strip
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .width(56.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    // Tool 1: Pen
                    ToolButton(
                        icon = Icons.Default.Edit,
                        contentDesc = "Pen",
                        isSelected = currentTool == ToolMode.PEN,
                        colorTint = if (currentTool == ToolMode.PEN) Color(selectedColor) else null,
                        onClick = { onToolSelected(ToolMode.PEN) }
                    )

                    // Tool 2: Highlighter
                    ToolButton(
                        icon = Icons.Default.Highlight,
                        contentDesc = "Highlighter",
                        isSelected = currentTool == ToolMode.HIGHLIGHTER,
                        colorTint = if (currentTool == ToolMode.HIGHLIGHTER) Color(selectedColor) else null,
                        onClick = { onToolSelected(ToolMode.HIGHLIGHTER) }
                    )

                    // Tool 3: Eraser
                    ToolButton(
                        icon = Icons.Default.Delete,
                        contentDesc = "Eraser",
                        isSelected = currentTool == ToolMode.ERASER,
                        onClick = { onToolSelected(ToolMode.ERASER) }
                    )

                    // Tool 4: Shapes
                    ToolButton(
                        icon = Icons.Default.Category,
                        contentDesc = "Shapes",
                        isSelected = currentTool == ToolMode.SHAPE,
                        onClick = { onToolSelected(ToolMode.SHAPE) }
                    )

                    // Tool 5: Sticky Note
                    ToolButton(
                        icon = Icons.Default.Note,
                        contentDesc = "Sticky Note",
                        isSelected = currentTool == ToolMode.STICKY_NOTE,
                        onClick = { onToolSelected(ToolMode.STICKY_NOTE) }
                    )

                    // Color Palette Toggle
                    IconButton(
                        onClick = {
                            showColorPalette = !showColorPalette
                            showThicknessSlider = false
                        },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(selectedColor))
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }

                    // Stroke Width Toggle
                    IconButton(
                        onClick = {
                            showThicknessSlider = !showThicknessSlider
                            showColorPalette = false
                        },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((strokeWidth * 1.5f).coerceIn(4f, 20f).dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface)
                            )
                        }
                    }

                    // Undo
                    IconButton(
                        onClick = onUndo,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Redo
                    IconButton(
                        onClick = onRedo,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Floating Pen FAB (Always Visible)
        FloatingActionButton(
            onClick = {
                isExpanded = !isExpanded
                if (!isExpanded) {
                    showColorPalette = false
                    showThicknessSlider = false
                }
            },
            containerColor = if (isExpanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
            contentColor = if (isExpanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(6.dp),
            modifier = Modifier
                .size(56.dp)
                .testTag("floating_pen_button")
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Default.Close else Icons.Default.Create,
                contentDescription = if (isExpanded) "Collapse Toolbar" else "Open Tools"
            )
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    contentDesc: String,
    isSelected: Boolean,
    colorTint: Color? = null,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(vertical = 4.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent
            )
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = colorTint ?: if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun ColorSwatch(
    colorHex: Long,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onSelect)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(colorHex))
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                    shape = CircleShape
                )
        )
    }
}
