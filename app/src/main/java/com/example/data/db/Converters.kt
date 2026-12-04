package com.example.data.db

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromPageStudyStatus(status: PageStudyStatus?): String {
        return status?.name ?: PageStudyStatus.NOT_STARTED.name
    }

    @TypeConverter
    fun toPageStudyStatus(value: String?): PageStudyStatus {
        return try {
            if (value != null) PageStudyStatus.valueOf(value) else PageStudyStatus.NOT_STARTED
        } catch (_: Exception) {
            PageStudyStatus.NOT_STARTED
        }
    }
}
