package com.mindsux.studio.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mindsux.studio.MindSuXApp
import com.mindsux.studio.data.db.ProjectEntity
import com.mindsux.studio.data.model.AppSettings
import com.mindsux.studio.data.model.AspectRatioMode
import com.mindsux.studio.data.model.AudioClip
import com.mindsux.studio.data.model.ColorFilterPreset
import com.mindsux.studio.data.model.ExportSettings
import com.mindsux.studio.data.model.ImageOverlayItem
import com.mindsux.studio.data.model.Keyframe
import com.mindsux.studio.data.model.ProjectTimeline
import com.mindsux.studio.data.model.ShortsPresetCategory
import com.mindsux.studio.data.model.TextAnimationType
import com.mindsux.studio.data.model.TextOverlayItem
import com.mindsux.studio.data.model.TransitionType
import com.mindsux.studio.data.model.VideoClip
import com.mindsux.studio.data.model.VideoEffectType
import com.mindsux.studio.media.AudioRecorderManager
import com.mindsux.studio.media.ExportManager
import com.mindsux.studio.media.ExportState
import com.mindsux.studio.media.MediaMetadataHelper
import com.mindsux.studio.media.ShortsPresetBuilder
import com.mindsux.studio.media.SrtParser
import com.mindsux.studio.media.VideoReverser
import com.mindsux.studio.media.WaveformExtractor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MindSuXApp
    private val repo = app.repository
    private val exportManager = ExportManager(application)
    private val audioRecorder = AudioRecorderManager(application)

    val allProjects: StateFlow<List<ProjectEntity>> = repo.observeAllProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentProject = MutableStateFlow<ProjectEntity?>(null)
    val currentProject: StateFlow<ProjectEntity?> = _currentProject.asStateFlow()

    private val _timeline = MutableStateFlow(ProjectTimeline())
    val timeline: StateFlow<ProjectTimeline> = _timeline.asStateFlow()

    private val undoStack = ArrayDeque<ProjectTimeline>()
    private val redoStack = ArrayDeque<ProjectTimeline>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _selectedAudioId = MutableStateFlow<String?>(null)
    val selectedAudioId: StateFlow<String?> = _selectedAudioId.asStateFlow()

    private val _selectedTextId = MutableStateFlow<String?>(null)
    val selectedTextId: StateFlow<String?> = _selectedTextId.asStateFlow()

    private val _timelineZoom = MutableStateFlow(1.0f)
    val timelineZoom: StateFlow<Float> = _timelineZoom.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _appSettings = MutableStateFlow(repo.loadSettings())
    val appSettings: StateFlow<AppSettings> = _appSettings.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _reverseProgress = MutableStateFlow<Float?>(null)
    val reverseProgress: StateFlow<Float?> = _reverseProgress.asStateFlow()

    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _recordingAmplitude = MutableStateFlow(0f)
    val recordingAmplitude: StateFlow<Float> = _recordingAmplitude.asStateFlow()

    private var autosaveJob: Job? = null
    private var recordingPollJob: Job? = null

    init {
        startAutosaveLoop()
    }

    private fun startAutosaveLoop() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                if (_appSettings.value.autosaveEnabled && _currentProject.value != null) {
                    saveCurrentProject(silent = true)
                }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun postStatus(msg: String) {
        _statusMessage.value = msg
    }

    private fun commitTimeline(newTimeline: ProjectTimeline, recordUndo: Boolean = true) {
        if (recordUndo) {
            undoStack.addLast(_timeline.value)
            if (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
        }
        _timeline.value = newTimeline
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(_timeline.value)
        _timeline.value = prev
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(_timeline.value)
        _timeline.value = next
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun setPlayhead(ms: Long) {
        _playheadMs.value = ms.coerceIn(0L, _timeline.value.totalDurationMs)
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun setTimelineZoom(zoom: Float) {
        _timelineZoom.value = zoom.coerceIn(0.5f, 3.0f)
    }

    fun selectClip(id: String?) {
        _selectedClipId.value = id
    }

    fun selectAudio(id: String?) {
        _selectedAudioId.value = id
    }

    fun selectText(id: String?) {
        _selectedTextId.value = id
    }

    // --- Project Management ---

    fun createNewProject(
        name: String,
        aspectRatio: AspectRatioMode,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val initial = ProjectTimeline(
                aspectRatio = aspectRatio,
                watermarkEnabled = _appSettings.value.showWatermarkByDefault
            )
            val entity = repo.createProject(name, aspectRatio, initial)
            loadProjectIntoState(entity, initial)
            onCreated(entity.id)
        }
    }

    fun createShortsPresetProject(
        preset: ShortsPresetCategory,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val timeline = ShortsPresetBuilder.buildPresetTimeline(app, preset)
                .copy(watermarkEnabled = _appSettings.value.showWatermarkByDefault)
            val entity = repo.createProject(
                name = "MindSuX ${preset.title}",
                aspectRatio = AspectRatioMode.PORTRAIT_9_16,
                initialTimeline = timeline,
                presetCategory = preset
            )
            loadProjectIntoState(entity, timeline)
            postStatus("Loaded ${preset.title} 9:16 Shorts template")
            onCreated(entity.id)
        }
    }

    fun openProject(projectId: String, onLoaded: () -> Unit = {}) {
        viewModelScope.launch {
            val pair = repo.getProject(projectId) ?: return@launch
            loadProjectIntoState(pair.first, pair.second)
            onLoaded()
        }
    }

    private fun loadProjectIntoState(entity: ProjectEntity, loadedTimeline: ProjectTimeline) {
        undoStack.clear()
        redoStack.clear()
        _currentProject.value = entity
        _timeline.value = loadedTimeline
        _selectedClipId.value = loadedTimeline.clips.firstOrNull()?.id
        _selectedAudioId.value = loadedTimeline.audioTracks.firstOrNull()?.id
        _selectedTextId.value = loadedTimeline.textOverlays.firstOrNull()?.id
        _playheadMs.value = 0L
        _isPlaying.value = false
        _canUndo.value = false
        _canRedo.value = false
    }

    fun saveCurrentProject(silent: Boolean = false) {
        val entity = _currentProject.value ?: return
        viewModelScope.launch {
            val updated = repo.saveProject(entity, _timeline.value)
            _currentProject.value = updated
            if (!silent) postStatus("Project saved")
        }
    }

    fun duplicateProject(entity: ProjectEntity) {
        viewModelScope.launch {
            repo.duplicateProject(entity)
            postStatus("Duplicated '${entity.name}'")
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repo.deleteProject(id)
            if (_currentProject.value?.id == id) {
                _currentProject.value = null
            }
            postStatus("Project deleted")
        }
    }

    // --- Media Import ---

    fun importMediaUris(uris: List<Uri>, forceImage: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val newClips = mutableListOf<VideoClip>()
            for (uri in uris) {
                takePersistablePermission(uri)
                val probe = MediaMetadataHelper.probeMedia(app, uri, forceImage)
                newClips += VideoClip(
                    uriString = uri.toString(),
                    displayName = probe.displayName,
                    isImage = probe.isImage,
                    sourceDurationMs = probe.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = probe.durationMs
                )
            }
            val updated = _timeline.value.copy(clips = _timeline.value.clips + newClips)
            commitTimeline(updated)
            _selectedClipId.value = newClips.lastOrNull()?.id ?: _selectedClipId.value
            saveCurrentProject(silent = true)
            postStatus("Added ${newClips.size} clip(s) to timeline")
        }
    }

    fun importAudioUris(uris: List<Uri>, isVoiceover: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = mutableListOf<AudioClip>()
            for (uri in uris) {
                takePersistablePermission(uri)
                val probe = MediaMetadataHelper.probeMedia(app, uri)
                val waveform = WaveformExtractor.extractWaveform(app, uri)
                added += AudioClip(
                    uriString = uri.toString(),
                    displayName = probe.displayName,
                    isVoiceover = isVoiceover,
                    startTimeOnTimelineMs = _playheadMs.value,
                    sourceDurationMs = probe.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = probe.durationMs,
                    waveformSamples = waveform
                )
            }
            commitTimeline(_timeline.value.copy(audioTracks = _timeline.value.audioTracks + added))
            _selectedAudioId.value = added.lastOrNull()?.id
            saveCurrentProject(silent = true)
            postStatus("Added ${added.size} audio track(s)")
        }
    }

    fun importImageOverlayUri(uri: Uri) {
        viewModelScope.launch {
            takePersistablePermission(uri)
            val name = MediaMetadataHelper.getDisplayName(app, uri)
            val start = _playheadMs.value
            val item = ImageOverlayItem(
                uriString = uri.toString(),
                displayName = name,
                startTimeMs = start,
                endTimeMs = (start + 4000L).coerceAtMost(_timeline.value.totalDurationMs.coerceAtLeast(4000L))
            )
            commitTimeline(_timeline.value.copy(imageOverlays = _timeline.value.imageOverlays + item))
            saveCurrentProject(silent = true)
            postStatus("Added image overlay: $name")
        }
    }

    fun importSrtUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val content = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@launch
                val parsed = SrtParser.parse(content)
                if (parsed.isEmpty()) {
                    postStatus("No valid SRT subtitle cues found")
                    return@launch
                }
                commitTimeline(_timeline.value.copy(textOverlays = _timeline.value.textOverlays + parsed))
                _selectedTextId.value = parsed.first().id
                saveCurrentProject(silent = true)
                postStatus("Imported ${parsed.size} subtitles from SRT")
            } catch (e: Exception) {
                postStatus("SRT import failed: ${e.localizedMessage}")
            }
        }
    }

    private fun takePersistablePermission(uri: Uri) {
        try {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
    }

    // --- Video Timeline Editing ---

    fun getSelectedClip(): VideoClip? {
        val id = _selectedClipId.value ?: return _timeline.value.clips.firstOrNull()
        return _timeline.value.clips.find { it.id == id } ?: _timeline.value.clips.firstOrNull()
    }

    private fun updateClip(clipId: String, transform: (VideoClip) -> VideoClip) {
        val updatedClips = _timeline.value.clips.map { if (it.id == clipId) transform(it) else it }
        commitTimeline(_timeline.value.copy(clips = updatedClips))
    }

    fun splitSelectedClipAtPlayhead() {
        val clips = _timeline.value.clips
        if (clips.isEmpty()) return

        var cursor = 0L
        var targetIndex = -1
        var localOffsetMs = 0L
        for (i in clips.indices) {
            val dur = clips[i].effectiveDurationMs
            if (_playheadMs.value in cursor..(cursor + dur)) {
                targetIndex = i
                localOffsetMs = _playheadMs.value - cursor
                break
            }
            cursor += dur
        }
        if (targetIndex < 0) return

        val clip = clips[targetIndex]
        if (localOffsetMs < 250L || (clip.effectiveDurationMs - localOffsetMs) < 250L) {
            postStatus("Move playhead away from clip edge to split")
            return
        }

        val sourceSplitOffset = (localOffsetMs * clip.speed).toLong()
        val splitPointMs = (clip.trimStartMs + sourceSplitOffset)
            .coerceIn(clip.trimStartMs + 200L, clip.trimEndMs - 200L)

        val firstHalf = clip.copy(trimEndMs = splitPointMs)
        val secondHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitPointMs,
            transitionIn = TransitionType.NONE
        )

        val newList = clips.toMutableList().apply {
            removeAt(targetIndex)
            add(targetIndex, firstHalf)
            add(targetIndex + 1, secondHalf)
        }
        commitTimeline(_timeline.value.copy(clips = newList))
        _selectedClipId.value = secondHalf.id
        postStatus("Clip split")
    }

    fun deleteSelectedClip() {
        val target = getSelectedClip() ?: return
        val newList = _timeline.value.clips.filterNot { it.id == target.id }
        commitTimeline(_timeline.value.copy(clips = newList))
        _selectedClipId.value = newList.firstOrNull()?.id
        postStatus("Clip deleted")
    }

    fun moveClip(clipId: String, delta: Int) {
        val list = _timeline.value.clips.toMutableList()
        val idx = list.indexOfFirst { it.id == clipId }
        val newIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (idx < 0 || idx == newIdx) return
        val item = list.removeAt(idx)
        list.add(newIdx, item)
        commitTimeline(_timeline.value.copy(clips = list))
    }

    fun trimSelectedClip(trimStartMs: Long, trimEndMs: Long) {
        val clip = getSelectedClip() ?: return
        val safeStart = trimStartMs.coerceIn(0L, clip.sourceDurationMs - 200L)
        val safeEnd = trimEndMs.coerceIn(safeStart + 200L, clip.sourceDurationMs)
        updateClip(clip.id) { it.copy(trimStartMs = safeStart, trimEndMs = safeEnd) }
    }

    fun setClipSpeed(speed: Float) {
        val clip = getSelectedClip() ?: return
        updateClip(clip.id) { it.copy(speed = speed.coerceIn(0.25f, 4.0f)) }
    }

    fun rotateSelectedClip() {
        val clip = getSelectedClip() ?: return
        updateClip(clip.id) { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) }
    }

    fun flipSelectedClip(horizontal: Boolean) {
        val clip = getSelectedClip() ?: return
        updateClip(clip.id) {
            if (horizontal) it.copy(flipHorizontal = !it.flipHorizontal)
            else it.copy(flipVertical = !it.flipVertical)
        }
    }

    fun updateClipCrop(left: Float, top: Float, right: Float, bottom: Float) {
        val clip = getSelectedClip() ?: return
        updateClip(clip.id) {
            it.copy(
                cropLeft = left.coerceIn(0f, 0.45f),
                cropTop = top.coerceIn(0f, 0.45f),
                cropRight = right.coerceIn(0.55f, 1f),
                cropBottom = bottom.coerceIn(0.55f, 1f)
            )
        }
    }

    fun updateClipAdjustments(
        brightness: Float? = null,
        contrast: Float? = null,
        saturation: Float? = null,
        filter: ColorFilterPreset? = null,
        volume: Float? = null,
        fadeInMs: Long? = null,
        fadeOutMs: Long? = null
    ) {
        val clip = getSelectedClip() ?: return
        updateClip(clip.id) {
            it.copy(
                brightness = brightness ?: it.brightness,
                contrast = contrast ?: it.contrast,
                saturation = saturation ?: it.saturation,
                colorFilter = filter ?: it.colorFilter,
                volume = volume ?: it.volume,
                fadeInMs = fadeInMs ?: it.fadeInMs,
                fadeOutMs = fadeOutMs ?: it.fadeOutMs
            )
        }
    }

    fun updateClipEffect(effect: VideoEffectType, intensity: Float = 0.6f) {
        val clip = getSelectedClip() ?: return
        updateClip(clip.id) { it.copy(effectType = effect, effectIntensity = intensity) }
        postStatus("Applied effect: ${effect.label}")
    }

    fun updateClipTransition(transition: TransitionType, durationMs: Long = 500L) {
        val clip = getSelectedClip() ?: return
        updateClip(clip.id) { it.copy(transitionIn = transition, transitionDurationMs = durationMs) }
        postStatus("Applied transition: ${transition.label}")
    }

    fun addKeyframeToSelectedClip(scale: Float, offsetX: Float, offsetY: Float, rotation: Float) {
        val clip = getSelectedClip() ?: return
        val kf = Keyframe(
            timeOffsetMs = (_playheadMs.value % clip.effectiveDurationMs).coerceAtLeast(0L),
            scale = scale,
            offsetX = offsetX,
            offsetY = offsetY,
            rotation = rotation
        )
        updateClip(clip.id) { it.copy(keyframes = it.keyframes + kf) }
        postStatus("Added keyframe at ${kf.timeOffsetMs}ms")
    }

    fun reverseSelectedClip() {
        val clip = getSelectedClip() ?: return
        if (clip.isImage) {
            postStatus("Cannot reverse a static image")
            return
        }
        viewModelScope.launch {
            _reverseProgress.value = 0f
            val result = VideoReverser.reverseClip(
                context = app,
                sourceUri = Uri.parse(clip.uriString),
                trimStartMs = clip.trimStartMs,
                trimEndMs = clip.trimEndMs,
                onProgress = { _reverseProgress.value = it }
            )
            _reverseProgress.value = null
            result.onSuccess { revUri ->
                val probe = MediaMetadataHelper.probeMedia(app, revUri)
                updateClip(clip.id) {
                    it.copy(
                        uriString = revUri.toString(),
                        isReversed = !it.isReversed,
                        sourceDurationMs = probe.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = probe.durationMs
                    )
                }
                postStatus("Clip reversed successfully")
            }.onFailure { err ->
                postStatus("Reverse failed: ${err.localizedMessage}")
            }
        }
    }

    // --- Text & Subtitles ---

    fun addOrUpdateText(item: TextOverlayItem) {
        val existing = _timeline.value.textOverlays.any { it.id == item.id }
        val newList = if (existing) {
            _timeline.value.textOverlays.map { if (it.id == item.id) item else it }
        } else {
            _timeline.value.textOverlays + item
        }
        commitTimeline(_timeline.value.copy(textOverlays = newList))
        _selectedTextId.value = item.id
        postStatus(if (existing) "Text updated" else "Text added to timeline")
    }

    fun deleteText(id: String) {
        val newList = _timeline.value.textOverlays.filterNot { it.id == id }
        commitTimeline(_timeline.value.copy(textOverlays = newList))
        _selectedTextId.value = newList.firstOrNull()?.id
    }

    fun addSubscribeCtaTemplate() {
        val start = _playheadMs.value
        val cta = TextOverlayItem(
            text = "SUBSCRIBE • MINDSUX STUDIO",
            startTimeMs = start,
            endTimeMs = start + 3000L,
            fontSizeSp = 22f,
            colorHex = 0xFFFFFFFF,
            posX = 0.5f,
            posY = 0.80f,
            animation = TextAnimationType.POP_UP,
            isSubscribeCta = true
        )
        addOrUpdateText(cta)
    }

    fun addHookTemplate(text: String) {
        val start = _playheadMs.value
        val hook = TextOverlayItem(
            text = text,
            startTimeMs = start,
            endTimeMs = start + 3000L,
            fontSizeSp = 30f,
            colorHex = 0xFFFFFFFF,
            backgroundHex = 0xAA09090F,
            posX = 0.5f,
            posY = 0.42f,
            animation = TextAnimationType.HOOK_PULSE,
            isHookText = true
        )
        addOrUpdateText(hook)
    }

    fun toggleWatermark(enabled: Boolean) {
        commitTimeline(_timeline.value.copy(watermarkEnabled = enabled))
    }

    // --- Audio & Voiceover ---

    fun startVoiceoverRecording() {
        val result = audioRecorder.startRecording()
        result.onSuccess {
            _isRecordingVoice.value = true
            recordingPollJob?.cancel()
            recordingPollJob = viewModelScope.launch {
                while (isActive && audioRecorder.isRecording) {
                    _recordingAmplitude.value = audioRecorder.getCurrentAmplitude()
                    delay(60L)
                }
            }
        }.onFailure {
            postStatus("Mic recording failed: ${it.localizedMessage}")
        }
    }

    fun stopVoiceoverRecording() {
        recordingPollJob?.cancel()
        _isRecordingVoice.value = false
        _recordingAmplitude.value = 0f
        val uri = audioRecorder.stopRecording()
        if (uri != null) {
            importAudioUris(listOf(uri), isVoiceover = true)
        } else {
            postStatus("Voiceover saved empty or canceled")
        }
    }

    fun updateAudioClip(clip: AudioClip) {
        val newList = _timeline.value.audioTracks.map { if (it.id == clip.id) clip else it }
        commitTimeline(_timeline.value.copy(audioTracks = newList))
    }

    fun deleteAudioClip(id: String) {
        val newList = _timeline.value.audioTracks.filterNot { it.id == id }
        commitTimeline(_timeline.value.copy(audioTracks = newList))
        _selectedAudioId.value = newList.firstOrNull()?.id
    }

    // --- Export ---

    fun startExport(settings: ExportSettings) {
        val name = _currentProject.value?.name ?: "MindSuX_Short"
        exportManager.startExport(
            timeline = _timeline.value,
            settings = settings,
            projectName = name,
            scope = viewModelScope,
            onStateChange = { _exportState.value = it }
        )
    }

    fun cancelExport() {
        exportManager.cancelExport()
        _exportState.value = ExportState.Idle
    }

    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    fun createShareIntent(file: File): Intent = exportManager.createShareIntent(file)

    // --- Settings ---

    fun updateAppSettings(settings: AppSettings) {
        _appSettings.value = settings
        repo.saveSettings(settings)
    }

    fun clearThumbnailCache() {
        MediaMetadataHelper.clearThumbnailCache()
        postStatus("Thumbnail cache cleared")
    }

    override fun onCleared() {
        super.onCleared()
        autosaveJob?.cancel()
        recordingPollJob?.cancel()
        exportManager.cancelExport()
    }
}
