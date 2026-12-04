package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val filePath: String,
    val pageCount: Int,
    val lastOpenedPage: Int = 0,
    val lastZoomScale: Float = 1.0f,
    val lastPanX: Float = 0f,
    val lastPanY: Float = 0f,
    val progressPercent: Float = 0f,
    val isFavorite: Boolean = false,
    val isBundledSample: Boolean = false,
    val addedTimestamp: Long = System.currentTimeMillis(),
    val lastOpenedTimestamp: Long = System.currentTimeMillis()
)
