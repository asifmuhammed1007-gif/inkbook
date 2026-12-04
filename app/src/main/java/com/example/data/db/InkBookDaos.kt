package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY lastOpenedTimestamp DESC")
    fun getAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isFavorite = 1 ORDER BY lastOpenedTimestamp DESC")
    fun getFavoriteDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun getDocumentById(id: Long): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentByIdSync(id: Long): DocumentEntity?

    @Query("SELECT * FROM documents WHERE filePath = :path LIMIT 1")
    suspend fun getDocumentByPath(path: String): DocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: DocumentEntity): Long

    @Update
    suspend fun update(document: DocumentEntity)

    @Delete
    suspend fun delete(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE documents SET lastOpenedPage = :page, lastZoomScale = :scale, lastPanX = :panX, lastPanY = :panY, lastOpenedTimestamp = :timestamp, progressPercent = :progress WHERE id = :id")
    suspend fun updateReadingProgress(id: Long, page: Int, scale: Float, panX: Float, panY: Float, progress: Float, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE documents SET pageCount = :pageCount WHERE id = :id")
    suspend fun updatePageCount(id: Long, pageCount: Int)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE documentId = :documentId ORDER BY pageIndex ASC")
    fun getBookmarksForDocument(documentId: Long): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Delete
    suspend fun delete(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE documentId = :documentId AND pageIndex = :pageIndex")
    suspend fun deleteByPage(documentId: Long, pageIndex: Int)

    @Query("SELECT COUNT(*) > 0 FROM bookmarks WHERE documentId = :documentId AND pageIndex = :pageIndex")
    fun isPageBookmarked(documentId: Long, pageIndex: Int): Flow<Boolean>
}

@Dao
interface PageStatusDao {
    @Query("SELECT * FROM page_statuses WHERE documentId = :documentId")
    fun getPageStatusesForDocument(documentId: Long): Flow<List<PageStatusEntity>>

    @Query("SELECT * FROM page_statuses WHERE documentId = :documentId AND pageIndex = :pageIndex LIMIT 1")
    suspend fun getPageStatus(documentId: Long, pageIndex: Int): PageStatusEntity?

    @Query("SELECT * FROM page_statuses WHERE documentId = :documentId AND status = 'REVISE_AGAIN'")
    fun getRevisionPages(documentId: Long): Flow<List<PageStatusEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(status: PageStatusEntity)

    @Query("DELETE FROM page_statuses WHERE documentId = :documentId AND pageIndex = :pageIndex")
    suspend fun deleteByPage(documentId: Long, pageIndex: Int)
}

@Dao
interface FormulaDao {
    @Query("SELECT * FROM formulas WHERE documentId = :documentId ORDER BY pageIndex ASC")
    fun getFormulasForDocument(documentId: Long): Flow<List<FormulaEntity>>

    @Query("SELECT * FROM formulas ORDER BY createdTimestamp DESC")
    fun getAllFormulas(): Flow<List<FormulaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(formula: FormulaEntity): Long

    @Delete
    suspend fun delete(formula: FormulaEntity)
}

@Dao
interface StickyNoteDao {
    @Query("SELECT * FROM sticky_notes WHERE documentId = :documentId ORDER BY pageIndex ASC, timestamp ASC")
    fun getNotesForDocument(documentId: Long): Flow<List<StickyNoteEntity>>

    @Query("SELECT * FROM sticky_notes WHERE documentId = :documentId AND pageIndex = :pageIndex")
    fun getNotesForPage(documentId: Long, pageIndex: Int): Flow<List<StickyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: StickyNoteEntity): Long

    @Update
    suspend fun update(note: StickyNoteEntity)

    @Delete
    suspend fun delete(note: StickyNoteEntity)

    @Query("DELETE FROM sticky_notes WHERE documentId = :documentId AND pageIndex = :pageIndex")
    suspend fun deleteByPage(documentId: Long, pageIndex: Int)
}
