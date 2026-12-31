package com.mindsux.studio.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val aspectRatioName: String,
    val thumbnailUri: String? = null,
    val durationMs: Long = 0L,
    val timelineJson: String,
    val presetCategoryName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
