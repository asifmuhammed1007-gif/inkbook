package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val title: String,
    val createdTimestamp: Long = System.currentTimeMillis()
)

enum class PageStudyStatus {
    NOT_STARTED,
    READING,
    COMPLETED,
    REVISE_AGAIN
}

@Entity(
    tableName = "page_statuses",
    primaryKeys = ["documentId", "pageIndex"]
)
data class PageStatusEntity(
    val documentId: Long,
    val pageIndex: Int,
    val status: PageStudyStatus = PageStudyStatus.NOT_STARTED,
    val hasFormulas: Boolean = false,
    val notesSummary: String = ""
)

@Entity(tableName = "formulas")
data class FormulaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val formulaName: String,
    val formulaExpression: String,
    val tags: String = "",
    val createdTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val xRatio: Float,
    val yRatio: Float,
    val content: String,
    val colorHex: Long = 0xFFFFE082, // Warm amber post-it default
    val timestamp: Long = System.currentTimeMillis()
)
