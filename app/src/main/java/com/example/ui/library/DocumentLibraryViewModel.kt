package com.example.ui.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.DocumentEntity
import com.example.data.repository.InkBookRepository
import com.example.pdf.SampleDocumentGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

enum class LibraryFilter {
    ALL,
    FAVORITES,
    REVISION
}

enum class LibrarySort {
    LAST_OPENED,
    TITLE,
    DATE_ADDED
}

class DocumentLibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    val repository = InkBookRepository(database)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentFilter = MutableStateFlow(LibraryFilter.ALL)
    val currentFilter: StateFlow<LibraryFilter> = _currentFilter.asStateFlow()

    private val _currentSort = MutableStateFlow(LibrarySort.LAST_OPENED)
    val currentSort: StateFlow<LibrarySort> = _currentSort.asStateFlow()

    val documents: StateFlow<List<DocumentEntity>> = combine(
        repository.allDocuments,
        _searchQuery,
        _currentFilter,
        _currentSort
    ) { docs, query, filter, sort ->
        var list = docs

        // Search query
        if (query.isNotBlank()) {
            list = list.filter { it.title.contains(query, ignoreCase = true) }
        }

        // Filter
        list = when (filter) {
            LibraryFilter.ALL -> list
            LibraryFilter.FAVORITES -> list.filter { it.isFavorite }
            LibraryFilter.REVISION -> list.filter { it.progressPercent > 0f }
        }

        // Sort
        when (sort) {
            LibrarySort.LAST_OPENED -> list.sortedByDescending { it.lastOpenedTimestamp }
            LibrarySort.TITLE -> list.sortedBy { it.title.lowercase() }
            LibrarySort.DATE_ADDED -> list.sortedByDescending { it.addedTimestamp }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        // Ensure sample documents are bundled on first launch
        viewModelScope.launch {
            SampleDocumentGenerator.ensureSampleDocuments(getApplication(), repository)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: LibraryFilter) {
        _currentFilter.value = filter
    }

    fun setSort(sort: LibrarySort) {
        _currentSort.value = sort
    }

    fun toggleFavorite(document: DocumentEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(document.id, !document.isFavorite)
        }
    }

    fun deleteDocument(document: DocumentEntity) {
        viewModelScope.launch {
            // Remove from db
            repository.deleteDocument(document)
            // Remove local file if not bundled sample
            if (!document.isBundledSample) {
                try {
                    val file = File(document.filePath)
                    if (file.exists()) {
                        file.delete()
                    }
                } catch (_: Exception) {}
            }
        }
    }

    fun importPdfFromUri(uri: Uri, displayName: String?) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val importsDir = File(context.filesDir, "imported_pdfs")
                if (!importsDir.exists()) importsDir.mkdirs()

                val safeName = (displayName ?: "Document_${System.currentTimeMillis()}.pdf")
                    .replace("[^a-zA-Z0-9._-]".toRegex(), "_")
                val destFile = File(importsDir, safeName)

                // Copy stream to app storage
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (destFile.exists() && destFile.length() > 0L) {
                    val title = displayName?.removeSuffix(".pdf") ?: "Imported Notebook"
                    // Get page count using PdfRendererManager
                    val tempRenderer = com.example.pdf.PdfRendererManager()
                    val opened = tempRenderer.openFile(destFile)
                    val count = if (opened) tempRenderer.pageCount else 1
                    tempRenderer.close()

                    repository.insertDocument(
                        DocumentEntity(
                            title = title,
                            filePath = destFile.absolutePath,
                            pageCount = count,
                            isBundledSample = false
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
