package com.nan.driveautobackup.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromUploadStatus(status: UploadStatus): String {
        return status.name
    }

    @TypeConverter
    fun toUploadStatus(value: String): UploadStatus {
        return UploadStatus.valueOf(value)
    }
}
