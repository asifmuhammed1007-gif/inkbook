package com.example.ui.reader

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.db.DocumentEntity
import com.example.data.db.PageStudyStatus
import com.example.data.db.StickyNoteEntity
import com.example.data.repository.InkBookRepository
import com.example.pdf.AutosaveManager
import com.example.pdf.BlankPageTemplate
import com.example.pdf.PageInsertPosition
import com.example.pdf.PdfEngine
import com.example.pdf.PdfRendererManager
import com.example.pdf.SaveStatus
import com.example.pdf.ShapeModel
import com.example.pdf.StrokeModel
import com.example.pdf.TextAnnotationModel
import com.example.pdf.ToolMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class PdfReaderViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = InkBookRepository(database)
    val rendererManager = PdfRendererManager()
    private val autosaveManager = AutosaveManager(viewModelScope)

    val saveStatus: StateFlow<SaveStatus> = autosaveManager.saveStatus

    private val _document = MutableStateFlow<DocumentEntity?>(null)
    val document: StateFlow<DocumentEntity?> = _document.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _pageCount = MutableStateFlow(1)
    val pageCount: StateFlow<Int> = _pageCount.asStateFlow()

    private val _currentBitmap = MutableStateFlow<Bitmap?>(null)
    val currentBitmap: StateFlow<Bitmap?> = _currentBitmap.asStateFlow()

    private val _isLoadingPage = MutableStateFlow(false)
    val isLoadingPage: StateFlow<Boolean> = _isLoadingPage.asStateFlow()

    // Viewport transform
    private val _zoomScale = MutableStateFlow(1.0f)
    val zoomScale: StateFlow<Float> = _zoomScale.asStateFlow()

    private val _panOffset = MutableStateFlow(Offset.Zero)
    val panOffset: StateFlow<Offset> = _panOffset.asStateFlow()

    // Tool State
    private val _currentTool = MutableStateFlow(ToolMode.PEN)
    val currentTool: StateFlow<ToolMode> = _currentTool.asStateFlow()

    private val _selectedColor = MutableStateFlow(0xFFFFFFFF) // Neon White default for study
    val selectedColor: StateFlow<Long> = _selectedColor.asStateFlow()

    private val _strokeWidth = MutableStateFlow(3.5f)
    val strokeWidth: StateFlow<Float> = _strokeWidth.asStateFlow()

    private val _isDrawingMode = MutableStateFlow(true)
    val isDrawingMode: StateFlow<Boolean> = _isDrawingMode.asStateFlow()

    // Annotations in-memory diff per page
    private val _strokesByPage = MutableStateFlow<Map<Int, List<StrokeModel>>>(emptyMap())
    val strokesByPage: StateFlow<Map<Int, List<StrokeModel>>> = _strokesByPage.asStateFlow()

    private val _shapesByPage = MutableStateFlow<Map<Int, List<ShapeModel>>>(emptyMap())
    val shapesByPage: StateFlow<Map<Int, List<ShapeModel>>> = _shapesByPage.asStateFlow()

    private val _textAnnotationsByPage = MutableStateFlow<Map<Int, List<TextAnnotationModel>>>(emptyMap())
    val textAnnotationsByPage: StateFlow<Map<Int, List<TextAnnotationModel>>> = _textAnnotationsByPage.asStateFlow()

    // Undo / Redo Stacks
    private val undoStack = mutableListOf<ActionRecord>()
    private val redoStack = mutableListOf<ActionRecord>()

    private sealed class ActionRecord {
        data class AddStroke(val stroke: StrokeModel) : ActionRecord()
        data class AddShape(val shape: ShapeModel) : ActionRecord()
        data class AddText(val text: TextAnnotationModel) : ActionRecord()
        data class EraseStroke(val stroke: StrokeModel) : ActionRecord()
    }

    // Study Features
    private val _isBookmarked = MutableStateFlow(false)
    val isBookmarked: StateFlow<Boolean> = _isBookmarked.asStateFlow()

    private val _currentPageStatus = MutableStateFlow(PageStudyStatus.NOT_STARTED)
    val currentPageStatus: StateFlow<PageStudyStatus> = _currentPageStatus.asStateFlow()

    private val _stickyNotes = MutableStateFlow<List<StickyNoteEntity>>(emptyMap<Int, StickyNoteEntity>().values.toList())
    val stickyNotes: StateFlow<List<StickyNoteEntity>> = _stickyNotes.asStateFlow()

    private var currentFile: File? = null

    fun loadDocument(docId: Long) {
        viewModelScope.launch {
            val doc = repository.getDocumentSync(docId) ?: return@launch
            _document.value = doc
            currentFile = File(doc.filePath)

            val opened = rendererManager.openFile(currentFile!!)
            if (opened) {
                _pageCount.value = rendererManager.pageCount
                val initialPage = doc.lastOpenedPage.coerceIn(0, maxOf(0, rendererManager.pageCount - 1))
                _currentPage.value = initialPage
                _zoomScale.value = doc.lastZoomScale.coerceIn(0.75f, 5.0f)
                _panOffset.value = Offset(doc.lastPanX, doc.lastPanY)

                loadPageBitmap(initialPage)
                updateStudyStatusForCurrentPage()
            }
        }
    }

    fun loadPageBitmap(pageIndex: Int, width: Int = 1080, height: Int = 1920) {
        viewModelScope.launch {
            _isLoadingPage.value = true
            val bitmap = rendererManager.renderPage(pageIndex, width, height)
            _currentBitmap.value = bitmap
            _isLoadingPage.value = false
            updateStudyStatusForCurrentPage()
        }
    }

    private suspend fun updateStudyStatusForCurrentPage() {
        val doc = _document.value ?: return
        val page = _currentPage.value
        val statusEntity = repository.getPageStatus(doc.id, page)
        _currentPageStatus.value = statusEntity?.status ?: PageStudyStatus.NOT_STARTED

        // Check bookmark
        viewModelScope.launch {
            repository.getBookmarks(doc.id).collect { bookmarks ->
                _isBookmarked.value = bookmarks.any { it.pageIndex == page }
            }
        }

        // Fetch sticky notes for this page
        viewModelScope.launch {
            repository.getStickyNotesForPage(doc.id, page).collect { notes ->
                _stickyNotes.value = notes
            }
        }
    }

    fun setZoomAndPan(scale: Float, pan: Offset) {
        _zoomScale.value = scale.coerceIn(0.75f, 5.0f)
        _panOffset.value = pan
    }

    fun setTool(tool: ToolMode) {
        _currentTool.value = tool
        _isDrawingMode.value = (tool != ToolMode.LASSO)
    }

    fun setColor(color: Long) {
        _selectedColor.value = color
    }

    fun setStrokeWidth(width: Float) {
        _strokeWidth.value = width
    }

    fun toggleDrawingMode() {
        _isDrawingMode.value = !_isDrawingMode.value
    }

    fun addStroke(stroke: StrokeModel) {
        val page = stroke.pageIndex
        val currentList = _strokesByPage.value[page] ?: emptyList()
        _strokesByPage.value = _strokesByPage.value + (page to (currentList + stroke))

        undoStack.add(ActionRecord.AddStroke(stroke))
        redoStack.clear()

        triggerAutosave()
    }

    fun addShape(shape: ShapeModel) {
        val page = shape.pageIndex
        val currentList = _shapesByPage.value[page] ?: emptyList()
        _shapesByPage.value = _shapesByPage.value + (page to (currentList + shape))

        undoStack.add(ActionRecord.AddShape(shape))
        redoStack.clear()

        triggerAutosave()
    }

    fun addTextAnnotation(text: TextAnnotationModel) {
        val page = text.pageIndex
        val currentList = _textAnnotationsByPage.value[page] ?: emptyList()
        _textAnnotationsByPage.value = _textAnnotationsByPage.value + (page to (currentList + text))

        undoStack.add(ActionRecord.AddText(text))
        redoStack.clear()

        triggerAutosave()
    }

    fun eraseStrokesNear(point: Offset, threshold: Float = 25f) {
        val page = _currentPage.value
        val list = _strokesByPage.value[page] ?: return
        val remaining = mutableListOf<StrokeModel>()
        val erased = mutableListOf<StrokeModel>()

        for (stroke in list) {
            val isNear = stroke.points.any { p ->
                val dx = p.x - point.x
                val dy = p.y - point.y
                (dx * dx + dy * dy) <= (threshold * threshold)
            }
            if (isNear) {
                erased.add(stroke)
            } else {
                remaining.add(stroke)
            }
        }

        if (erased.isNotEmpty()) {
            _strokesByPage.value = _strokesByPage.value + (page to remaining)
            erased.forEach { undoStack.add(ActionRecord.EraseStroke(it)) }
            redoStack.clear()
            triggerAutosave()
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val action = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(action)

        when (action) {
            is ActionRecord.AddStroke -> {
                val page = action.stroke.pageIndex
                val list = _strokesByPage.value[page]?.filter { it.id != action.stroke.id } ?: emptyList()
                _strokesByPage.value = _strokesByPage.value + (page to list)
            }
            is ActionRecord.AddShape -> {
                val page = action.shape.pageIndex
                val list = _shapesByPage.value[page]?.filter { it.id != action.shape.id } ?: emptyList()
                _shapesByPage.value = _shapesByPage.value + (page to list)
            }
            is ActionRecord.AddText -> {
                val page = action.text.pageIndex
                val list = _textAnnotationsByPage.value[page]?.filter { it.id != action.text.id } ?: emptyList()
                _textAnnotationsByPage.value = _textAnnotationsByPage.value + (page to list)
            }
            is ActionRecord.EraseStroke -> {
                val page = action.stroke.pageIndex
                val list = _strokesByPage.value[page] ?: emptyList()
                _strokesByPage.value = _strokesByPage.value + (page to (list + action.stroke))
            }
        }
        triggerAutosave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val action = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(action)

        when (action) {
            is ActionRecord.AddStroke -> {
                val page = action.stroke.pageIndex
                val list = _strokesByPage.value[page] ?: emptyList()
                _strokesByPage.value = _strokesByPage.value + (page to (list + action.stroke))
            }
            is ActionRecord.AddShape -> {
                val page = action.shape.pageIndex
                val list = _shapesByPage.value[page] ?: emptyList()
                _shapesByPage.value = _shapesByPage.value + (page to (list + action.shape))
            }
            is ActionRecord.AddText -> {
                val page = action.text.pageIndex
                val list = _textAnnotationsByPage.value[page] ?: emptyList()
                _textAnnotationsByPage.value = _textAnnotationsByPage.value + (page to (list + action.text))
            }
            is ActionRecord.EraseStroke -> {
                val page = action.stroke.pageIndex
                val list = _strokesByPage.value[page]?.filter { it.id != action.stroke.id } ?: emptyList()
                _strokesByPage.value = _strokesByPage.value + (page to list)
            }
        }
        triggerAutosave()
    }

    private fun triggerAutosave() {
        val file = currentFile ?: return
        autosaveManager.scheduleAutosave(
            file = file,
            strokesByPage = _strokesByPage.value,
            textByPage = _textAnnotationsByPage.value,
            shapesByPage = _shapesByPage.value,
            onSuccess = {
                // PDF successfully updated
            }
        )
    }

    fun saveNow() {
        val file = currentFile ?: return
        viewModelScope.launch {
            autosaveManager.saveNow(
                file = file,
                strokesByPage = _strokesByPage.value,
                textByPage = _textAnnotationsByPage.value,
                shapesByPage = _shapesByPage.value,
                onSuccess = {
                    // Update document progress
                    saveReadingProgress()
                }
            )
        }
    }

    fun goToPage(pageIndex: Int) {
        val target = pageIndex.coerceIn(0, maxOf(0, _pageCount.value - 1))
        if (target != _currentPage.value) {
            _currentPage.value = target
            loadPageBitmap(target)
            saveReadingProgress()
        }
    }

    fun nextPage() {
        goToPage(_currentPage.value + 1)
    }

    fun prevPage() {
        goToPage(_currentPage.value - 1)
    }

    fun insertBlankStudyPage(
        template: BlankPageTemplate,
        position: PageInsertPosition,
        customColorHex: Long? = null
    ) {
        val file = currentFile ?: return
        viewModelScope.launch {
            // First flush any pending annotations
            saveNow()

            val targetIndex = when (position) {
                PageInsertPosition.BEFORE_CURRENT -> _currentPage.value
                PageInsertPosition.AFTER_CURRENT -> _currentPage.value + 1
                PageInsertPosition.AT_INDEX -> _currentPage.value + 1
            }

            val dims = rendererManager.getPageDimensions(_currentPage.value)
            val newCount = PdfEngine.insertBlankStudyPage(
                file = file,
                targetPageIndex = targetIndex,
                template = template,
                customColorHex = customColorHex,
                widthPt = dims.first.toFloat(),
                heightPt = dims.second.toFloat()
            )

            if (newCount > 0) {
                _pageCount.value = newCount
                val doc = _document.value
                if (doc != null) {
                    repository.updatePageCount(doc.id, newCount)
                }

                // Reload renderer and jump to the inserted page
                rendererManager.openFile(file)
                goToPage(targetIndex)
            }
        }
    }

    fun deleteCurrentPage() {
        val file = currentFile ?: return
        if (_pageCount.value <= 1) return

        viewModelScope.launch {
            saveNow()
            val pageToDelete = _currentPage.value
            val newCount = PdfEngine.deletePage(file, pageToDelete)
            if (newCount > 0) {
                _pageCount.value = newCount
                val doc = _document.value
                if (doc != null) {
                    repository.updatePageCount(doc.id, newCount)
                }
                rendererManager.openFile(file)
                val newPage = pageToDelete.coerceIn(0, newCount - 1)
                goToPage(newPage)
            }
        }
    }

    fun toggleBookmark() {
        val doc = _document.value ?: return
        val page = _currentPage.value
        viewModelScope.launch {
            if (_isBookmarked.value) {
                repository.removeBookmark(doc.id, page)
                _isBookmarked.value = false
            } else {
                repository.addBookmark(doc.id, page, "Page ${page + 1} Note")
                _isBookmarked.value = true
            }
        }
    }

    fun setStudyStatus(status: PageStudyStatus) {
        val doc = _document.value ?: return
        val page = _currentPage.value
        _currentPageStatus.value = status
        viewModelScope.launch {
            repository.setPageStatus(doc.id, page, status)
        }
    }

    fun addStickyNote(xRatio: Float, yRatio: Float, content: String, colorHex: Long = 0xFFFFE082) {
        val doc = _document.value ?: return
        val page = _currentPage.value
        viewModelScope.launch {
            repository.addStickyNote(
                StickyNoteEntity(
                    documentId = doc.id,
                    pageIndex = page,
                    xRatio = xRatio,
                    yRatio = yRatio,
                    content = content,
                    colorHex = colorHex
                )
            )
            updateStudyStatusForCurrentPage()
        }
    }

    fun deleteStickyNote(note: StickyNoteEntity) {
        viewModelScope.launch {
            repository.deleteStickyNote(note)
            updateStudyStatusForCurrentPage()
        }
    }

    private fun saveReadingProgress() {
        val doc = _document.value ?: return
        val count = _pageCount.value
        val page = _currentPage.value
        val progress = if (count > 0) ((page + 1).toFloat() / count.toFloat()) * 100f else 0f

        viewModelScope.launch {
            repository.updateReadingProgress(
                id = doc.id,
                page = page,
                scale = _zoomScale.value,
                panX = _panOffset.value.x,
                panY = _panOffset.value.y,
                progress = progress
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        saveNow()
        viewModelScope.launch {
            rendererManager.close()
        }
    }
}
