package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "generated_videos")
data class GeneratedVideoEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val mode: String,
    val aspectRatio: String,
    val durationSec: Int,
    val musicLabel: String,
    val filterLabel: String = "None",
    val localFilePath: String,
    val remoteUrl: String,
    val fileSizeBytes: Long,
    val createdAt: Long
)
