package com.example.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.PageStudyStatus
import com.example.data.db.StickyNoteEntity
import com.example.pdf.BlankPageTemplate
import com.example.pdf.PageInsertPosition
import com.example.pdf.SaveStatus
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    documentId: Long,
    onNavigateBack: () -> Unit,
    viewModel: PdfReaderViewModel = viewModel()
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val document by viewModel.document.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val pageCount by viewModel.pageCount.collectAsState()
    val currentBitmap by viewModel.currentBitmap.collectAsState()
    val isLoadingPage by viewModel.isLoadingPage.collectAsState()
    val zoomScale by viewModel.zoomScale.collectAsState()
    val panOffset by viewModel.panOffset.collectAsState()
    val currentTool by viewModel.currentTool.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()
    val strokeWidth by viewModel.strokeWidth.collectAsState()
    val isDrawingMode by viewModel.isDrawingMode.collectAsState()
    val saveStatus by viewModel.saveStatus.collectAsState()
    val strokesByPage by viewModel.strokesByPage.collectAsState()
    val shapesByPage by viewModel.shapesByPage.collectAsState()
    val textAnnotationsByPage by viewModel.textAnnotationsByPage.collectAsState()
    val isBookmarked by viewModel.isBookmarked.collectAsState()
    val currentPageStatus by viewModel.currentPageStatus.collectAsState()
    val stickyNotes by viewModel.stickyNotes.collectAsState()

    var showInsertPageDialog by remember { mutableStateOf(false) }
    var activeStickyNoteForEdit by remember { mutableStateOf<StickyNoteEntity?>(null) }
    var pendingStickyNoteRatio by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    LaunchedEffect(documentId) {
        viewModel.loadDocument(documentId)
    }

    BackHandler {
        viewModel.saveNow()
        onNavigateBack()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            val bookmarks = emptyList<com.example.data.db.BookmarkEntity>() // will bind dynamically
            val revisionPages = emptyList<com.example.data.db.PageStatusEntity>()
            val formulas = emptyList<com.example.data.db.FormulaEntity>()

            StudyWorkspaceDrawer(
                currentPage = currentPage,
                pageCount = pageCount,
                currentStatus = currentPageStatus,
                bookmarks = bookmarks,
                revisionPages = revisionPages,
                formulas = formulas,
                onClose = { scope.launch { drawerState.close() } },
                onNavigateToPage = { page ->
                    viewModel.goToPage(page)
                    scope.launch { drawerState.close() }
                },
                onSetStudyStatus = { viewModel.setStudyStatus(it) },
                onAddFormula = { name, expr ->
                    // add formula
                }
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F1117))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Action Bar
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = document?.title ?: "INKBOOK Study Note",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Page ${currentPage + 1} of $pageCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                // Save Status Pill
                                SaveStatusIndicator(saveStatus = saveStatus)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                viewModel.saveNow()
                                onNavigateBack()
                            },
                            modifier = Modifier.testTag("back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Library")
                        }
                    },
                    actions = {
                        // Draw vs Pan Mode Switch
                        IconButton(
                            onClick = { viewModel.toggleDrawingMode() },
                            modifier = Modifier.testTag("toggle_draw_mode_button")
                        ) {
                            Icon(
                                imageVector = if (isDrawingMode) Icons.Default.Edit else Icons.Default.PanTool,
                                contentDescription = if (isDrawingMode) "Drawing Active" else "Pan & Zoom Active",
                                tint = if (isDrawingMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Bookmark Toggle
                        IconButton(
                            onClick = { viewModel.toggleBookmark() },
                            modifier = Modifier.testTag("bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark Page",
                                tint = if (isBookmarked) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Study Workspace Drawer Toggle
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_workspace_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "Open Study Workspace",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Central Drawing Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    PdfGestureCanvas(
                        bitmap = currentBitmap,
                        pageIndex = currentPage,
                        scale = zoomScale,
                        panOffset = panOffset,
                        isDrawingMode = isDrawingMode,
                        currentTool = currentTool,
                        selectedColor = selectedColor,
                        strokeWidth = strokeWidth,
                        strokes = strokesByPage[currentPage] ?: emptyList(),
                        shapes = shapesByPage[currentPage] ?: emptyList(),
                        textAnnotations = textAnnotationsByPage[currentPage] ?: emptyList(),
                        stickyNotes = stickyNotes,
                        onTransformChanged = { s, p -> viewModel.setZoomAndPan(s, p) },
                        onStrokeAdded = { viewModel.addStroke(it) },
                        onShapeAdded = { viewModel.addShape(it) },
                        onEraseAt = { viewModel.eraseStrokesNear(it) },
                        onStickyNoteClicked = { note -> activeStickyNoteForEdit = note },
                        onDropStickyNoteAt = { xr, yr -> pendingStickyNoteRatio = Pair(xr, yr) },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isLoadingPage) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(40.dp)
                        )
                    }

                    // Floating Pen Toolbar in bottom right
                    FloatingAnnotationToolbar(
                        currentTool = currentTool,
                        selectedColor = selectedColor,
                        strokeWidth = strokeWidth,
                        onToolSelected = { viewModel.setTool(it) },
                        onColorSelected = { viewModel.setColor(it) },
                        onStrokeWidthSelected = { viewModel.setStrokeWidth(it) },
                        onUndo = { viewModel.undo() },
                        onRedo = { viewModel.redo() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 80.dp)
                    )
                }

                // Bottom Page Control Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Prev page button
                            IconButton(
                                onClick = { viewModel.prevPage() },
                                enabled = currentPage > 0,
                                modifier = Modifier.testTag("prev_page_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Page")
                            }

                            // Page scrubber slider
                            Slider(
                                value = currentPage.toFloat(),
                                onValueChange = { viewModel.goToPage(it.toInt()) },
                                valueRange = 0f..maxOf(0f, (pageCount - 1).toFloat()),
                                steps = if (pageCount > 1) pageCount - 2 else 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                                    .testTag("page_slider")
                            )

                            // Next page button
                            IconButton(
                                onClick = { viewModel.nextPage() },
                                enabled = currentPage < pageCount - 1,
                                modifier = Modifier.testTag("next_page_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Page")
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // INSERT BLANK STUDY PAGE Button
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { showInsertPageDialog = true }
                                    .testTag("insert_blank_page_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Insert Page",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dialog: Insert Blank Page
            if (showInsertPageDialog) {
                InsertBlankPageDialog(
                    currentPage = currentPage,
                    pageCount = pageCount,
                    onDismiss = { showInsertPageDialog = false },
                    onConfirm = { template, position, customColor ->
                        viewModel.insertBlankStudyPage(template, position, customColor)
                        showInsertPageDialog = false
                    }
                )
            }

            // Dialog: Sticky Note Edit
            val noteToEdit = activeStickyNoteForEdit
            if (noteToEdit != null) {
                StickyNoteDialog(
                    note = noteToEdit,
                    onDismiss = { activeStickyNoteForEdit = null },
                    onSave = { content, colorHex ->
                        viewModel.addStickyNote(noteToEdit.xRatio, noteToEdit.yRatio, content, colorHex)
                        activeStickyNoteForEdit = null
                    },
                    onDelete = { note ->
                        viewModel.deleteStickyNote(note)
                        activeStickyNoteForEdit = null
                    }
                )
            }

            // Dialog: Sticky Note Creation at dropped ratio
            val newRatio = pendingStickyNoteRatio
            if (newRatio != null) {
                StickyNoteDialog(
                    note = null,
                    onDismiss = { pendingStickyNoteRatio = null },
                    onSave = { content, colorHex ->
                        viewModel.addStickyNote(newRatio.first, newRatio.second, content, colorHex)
                        pendingStickyNoteRatio = null
                    }
                )
            }
        }
    }
}

@Composable
private fun SaveStatusIndicator(saveStatus: SaveStatus) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        when (saveStatus) {
            is SaveStatus.Saving -> {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    tint = Color(0xFF4E80EE),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Saving...",
                    color = Color(0xFF4E80EE),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            is SaveStatus.Saved -> {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF00E676),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Saved ✓",
                    color = Color(0xFF00E676),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            is SaveStatus.Error -> {
                Text(
                    text = "Save Failed",
                    color = Color(0xFFFF5252),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            is SaveStatus.Idle -> {
                Text(
                    text = "Ready",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )
            }
        }
    }
}
