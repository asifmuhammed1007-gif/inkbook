package com.example.data.repository

import com.example.data.db.AppDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.db.DocumentEntity
import com.example.data.db.FormulaEntity
import com.example.data.db.PageStatusEntity
import com.example.data.db.PageStudyStatus
import com.example.data.db.StickyNoteEntity
import kotlinx.coroutines.flow.Flow

class InkBookRepository(private val database: AppDatabase) {
    private val documentDao = database.documentDao()
    private val bookmarkDao = database.bookmarkDao()
    private val pageStatusDao = database.pageStatusDao()
    private val formulaDao = database.formulaDao()
    private val stickyNoteDao = database.stickyNoteDao()

    // Documents
    val allDocuments: Flow<List<DocumentEntity>> = documentDao.getAllDocuments()
    val favoriteDocuments: Flow<List<DocumentEntity>> = documentDao.getFavoriteDocuments()

    fun getDocument(id: Long): Flow<DocumentEntity?> = documentDao.getDocumentById(id)
    suspend fun getDocumentSync(id: Long): DocumentEntity? = documentDao.getDocumentByIdSync(id)
    suspend fun getDocumentByPath(path: String): DocumentEntity? = documentDao.getDocumentByPath(path)

    suspend fun insertDocument(document: DocumentEntity): Long = documentDao.insert(document)
    suspend fun updateDocument(document: DocumentEntity) = documentDao.update(document)
    suspend fun deleteDocument(document: DocumentEntity) = documentDao.delete(document)
    suspend fun deleteDocumentById(id: Long) = documentDao.deleteById(id)

    suspend fun updateReadingProgress(
        id: Long,
        page: Int,
        scale: Float,
        panX: Float,
        panY: Float,
        progress: Float
    ) = documentDao.updateReadingProgress(id, page, scale, panX, panY, progress)

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) = documentDao.setFavorite(id, isFavorite)
    suspend fun updatePageCount(id: Long, count: Int) = documentDao.updatePageCount(id, count)

    // Bookmarks
    fun getBookmarks(documentId: Long): Flow<List<BookmarkEntity>> =
        bookmarkDao.getBookmarksForDocument(documentId)

    fun isPageBookmarked(documentId: Long, pageIndex: Int): Flow<Boolean> =
        bookmarkDao.isPageBookmarked(documentId, pageIndex)

    suspend fun toggleBookmark(documentId: Long, pageIndex: Int, title: String) {
        val existing = bookmarkDao.getBookmarksForDocument(documentId)
        bookmarkDao.deleteByPage(documentId, pageIndex)
        // If it wasn't existing, insert new
    }

    suspend fun addBookmark(documentId: Long, pageIndex: Int, title: String): Long {
        return bookmarkDao.insert(
            BookmarkEntity(documentId = documentId, pageIndex = pageIndex, title = title)
        )
    }

    suspend fun removeBookmark(documentId: Long, pageIndex: Int) {
        bookmarkDao.deleteByPage(documentId, pageIndex)
    }

    // Page Status
    fun getPageStatuses(documentId: Long): Flow<List<PageStatusEntity>> =
        pageStatusDao.getPageStatusesForDocument(documentId)

    fun getRevisionPages(documentId: Long): Flow<List<PageStatusEntity>> =
        pageStatusDao.getRevisionPages(documentId)

    suspend fun setPageStatus(documentId: Long, pageIndex: Int, status: PageStudyStatus) {
        pageStatusDao.insertOrUpdate(
            PageStatusEntity(
                documentId = documentId,
                pageIndex = pageIndex,
                status = status
            )
        )
    }

    suspend fun getPageStatus(documentId: Long, pageIndex: Int): PageStatusEntity? =
        pageStatusDao.getPageStatus(documentId, pageIndex)

    // Formulas
    fun getFormulas(documentId: Long): Flow<List<FormulaEntity>> =
        formulaDao.getFormulasForDocument(documentId)

    fun getAllFormulas(): Flow<List<FormulaEntity>> =
        formulaDao.getAllFormulas()

    suspend fun addFormula(formula: FormulaEntity): Long = formulaDao.insert(formula)
    suspend fun removeFormula(formula: FormulaEntity) = formulaDao.delete(formula)

    // Sticky Notes
    fun getStickyNotes(documentId: Long): Flow<List<StickyNoteEntity>> =
        stickyNoteDao.getNotesForDocument(documentId)

    fun getStickyNotesForPage(documentId: Long, pageIndex: Int): Flow<List<StickyNoteEntity>> =
        stickyNoteDao.getNotesForPage(documentId, pageIndex)

    suspend fun addStickyNote(note: StickyNoteEntity): Long = stickyNoteDao.insert(note)
    suspend fun updateStickyNote(note: StickyNoteEntity) = stickyNoteDao.update(note)
    suspend fun deleteStickyNote(note: StickyNoteEntity) = stickyNoteDao.delete(note)
}
