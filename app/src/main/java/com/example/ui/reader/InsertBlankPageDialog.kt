package com.example.ui.reader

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdf.BlankPageTemplate
import com.example.pdf.PageInsertPosition

@Composable
fun InsertBlankPageDialog(
    currentPage: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (template: BlankPageTemplate, position: PageInsertPosition, customColor: Long?) -> Unit
) {
    var selectedTemplate by remember { mutableStateOf(BlankPageTemplate.BLACK_BLANK) }
    var selectedPosition by remember { mutableStateOf(PageInsertPosition.AFTER_CURRENT) }
    var customColorHex by remember { mutableStateOf(0xFF1E2230) }

    val templateList = listOf(
        TemplateItem(BlankPageTemplate.BLACK_BLANK, "Pitch Black Blank", "Default study canvas for neon inks", Icons.Default.DarkMode, true),
        TemplateItem(BlankPageTemplate.BLACK_RULED, "Black Ruled Paper", "Lined dark paper with cyan guides", Icons.Default.Subject, true),
        TemplateItem(BlankPageTemplate.BLACK_GRAPH, "Black Graph Paper", "20pt grid for math & circuits", Icons.Default.GridOn, true),
        TemplateItem(BlankPageTemplate.WHITE_BLANK, "Pure White Blank", "Clean classic white sheet", Icons.Default.LightMode, false),
        TemplateItem(BlankPageTemplate.WHITE_RULED, "White Ruled Paper", "Traditional lined notebook", Icons.Default.Subject, false),
        TemplateItem(BlankPageTemplate.WHITE_GRAPH, "White Graph Paper", "Crisp grid paper for diagrams", Icons.Default.GridOn, false),
        TemplateItem(BlankPageTemplate.DOTTED, "Dotted Matrix Paper", "Bullet journal dot layout", Icons.Default.MoreHoriz, false),
        TemplateItem(BlankPageTemplate.CUSTOM_SOLID, "Custom Color Page", "Select background hue", Icons.Default.Add, true)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Insert Blank Study Page",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Adds an authentic, permanent PDF page into your document.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Position Selector
                Text(
                    text = "Placement",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = selectedPosition == PageInsertPosition.AFTER_CURRENT,
                        onClick = { selectedPosition = PageInsertPosition.AFTER_CURRENT },
                        label = { Text("After Page ${currentPage + 1}") }
                    )
                    FilterChip(
                        selected = selectedPosition == PageInsertPosition.BEFORE_CURRENT,
                        onClick = { selectedPosition = PageInsertPosition.BEFORE_CURRENT },
                        label = { Text("Before Page ${currentPage + 1}") }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Paper Template",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Template Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    items(templateList) { item ->
                        val isSelected = selectedTemplate == item.template
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedTemplate = item.template }
                                .testTag("template_${item.template.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (item.isDark) Color(0xFF0F1117) else Color(0xFFF5F5F7))
                                        .border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (item.isDark) Color(0xFF00E5FF) else Color(0xFF1E5AE6),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedTemplate, selectedPosition, customColorHex)
                },
                modifier = Modifier.testTag("confirm_insert_page_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Insert Page")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private data class TemplateItem(
    val template: BlankPageTemplate,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isDark: Boolean
)
