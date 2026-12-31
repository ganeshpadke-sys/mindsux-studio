package com.mindsux.studio.data.db

import android.content.Context
import com.mindsux.studio.data.model.AppSettings
import com.mindsux.studio.data.model.AspectRatioMode
import com.mindsux.studio.data.model.ProjectTimeline
import com.mindsux.studio.data.model.ShortsPresetCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class ProjectRepository(
    context: Context,
    private val dao: ProjectDao
) {
    private val prefs = context.getSharedPreferences("mindsux_prefs", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeAllProjects(): Flow<List<ProjectEntity>> = dao.observeAllProjects()

    fun observeRecentProjects(limit: Int = 10): Flow<List<ProjectEntity>> =
        dao.observeRecentProjects(limit)

    suspend fun getProject(id: String): Pair<ProjectEntity, ProjectTimeline>? {
        val entity = dao.getProjectById(id) ?: return null
        val timeline = decodeTimeline(entity.timelineJson)
        return entity to timeline
    }

    suspend fun createProject(
        name: String,
        aspectRatio: AspectRatioMode,
        initialTimeline: ProjectTimeline = ProjectTimeline(aspectRatio = aspectRatio),
        presetCategory: ShortsPresetCategory? = null
    ): ProjectEntity {
        val entity = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "MindSuX Project" },
            aspectRatioName = aspectRatio.name,
            thumbnailUri = initialTimeline.clips.firstOrNull()?.uriString,
            durationMs = initialTimeline.totalDurationMs,
            timelineJson = encodeTimeline(initialTimeline),
            presetCategoryName = presetCategory?.name
        )
        dao.upsertProject(entity)
        return entity
    }

    suspend fun saveProject(entity: ProjectEntity, timeline: ProjectTimeline): ProjectEntity {
        val updated = entity.copy(
            aspectRatioName = timeline.aspectRatio.name,
            thumbnailUri = timeline.clips.firstOrNull()?.uriString ?: entity.thumbnailUri,
            durationMs = timeline.totalDurationMs,
            timelineJson = encodeTimeline(timeline),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProject(updated)
        return updated
    }

    suspend fun duplicateProject(entity: ProjectEntity): ProjectEntity {
        val copy = entity.copy(
            id = UUID.randomUUID().toString(),
            name = "${entity.name} (Copy)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProject(copy)
        return copy
    }

    suspend fun deleteProject(id: String) {
        dao.deleteProjectById(id)
    }

    fun encodeTimeline(timeline: ProjectTimeline): String = json.encodeToString(timeline)

    fun decodeTimeline(raw: String): ProjectTimeline = try {
        json.decodeFromString<ProjectTimeline>(raw)
    } catch (_: Exception) {
        ProjectTimeline()
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString("app_settings", null) ?: return AppSettings()
        return try {
            json.decodeFromString<AppSettings>(raw)
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString("app_settings", json.encodeToString(settings)).apply()
    }
}
