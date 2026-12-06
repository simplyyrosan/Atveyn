package com.atveyn.app.feature.presets

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.database.entity.TimetableEntryEntity
import com.atveyn.app.core.presets.ApplyPresetMode
import com.atveyn.app.core.presets.ApplyPresetResult
import com.atveyn.app.core.presets.ApplyPresetUseCase
import com.atveyn.app.core.presets.CommunityPresetSummary
import com.atveyn.app.core.presets.OverlapResolution
import com.atveyn.app.core.presets.PresetConflictDetector
import com.atveyn.app.core.presets.PresetConflictReport
import com.atveyn.app.core.presets.PresetMetadata
import com.atveyn.app.core.presets.PresetRemoteRepository
import com.atveyn.app.core.presets.PresetSchemaValidator
import com.atveyn.app.core.presets.PresetSerializer
import com.atveyn.app.core.presets.PresetSortOrder
import com.atveyn.app.core.presets.SubjectConflictResolution
import com.atveyn.app.core.presets.TimetablePreset
import com.atveyn.app.domain.repository.SubjectRepository
import com.atveyn.app.domain.repository.TimetableRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CommunityListState {
    object Loading : CommunityListState
    data class Success(val presets: List<CommunityPresetSummary>) : CommunityListState
    data class Error(val message: String, val isUnconfigured: Boolean = false) : CommunityListState
}

data class PresetConfirmUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val remotePresetId: String? = null,
    val creatorName: String? = null,
    val downloadCount: Int = 0,
    val preset: TimetablePreset? = null,
    val applyMode: ApplyPresetMode = ApplyPresetMode.MERGE,
    val overlapResolution: OverlapResolution = OverlapResolution.SKIP_CONFLICTING,
    val subjectResolution: SubjectConflictResolution = SubjectConflictResolution.USE_EXISTING_SUBJECT,
    val conflictReport: PresetConflictReport? = null,
    val isApplying: Boolean = false,
    val appliedResult: ApplyPresetResult? = null
)

data class ExportPresetUiState(
    val title: String = "",
    val description: String = "",
    val institution: String = "",
    val course: String = "",
    val semester: String = "",
    val tagsRaw: String = "",
    val previewPreset: TimetablePreset? = null,
    val validationErrors: List<String> = emptyList(),
    val isPublishing: Boolean = false
)

@HiltViewModel
class PresetsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val subjectRepository: SubjectRepository,
    private val timetableRepository: TimetableRepository,
    private val remoteRepository: PresetRemoteRepository,
    private val applyPresetUseCase: ApplyPresetUseCase
) : ViewModel() {

    private val _communityState = MutableStateFlow<CommunityListState>(CommunityListState.Loading)
    val communityState: StateFlow<CommunityListState> = _communityState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSemester = MutableStateFlow("")
    val selectedSemester: StateFlow<String> = _selectedSemester.asStateFlow()

    private val _sortOrder = MutableStateFlow(PresetSortOrder.POPULAR)
    val sortOrder: StateFlow<PresetSortOrder> = _sortOrder.asStateFlow()

    private val _confirmState = MutableStateFlow(PresetConfirmUiState())
    val confirmState: StateFlow<PresetConfirmUiState> = _confirmState.asStateFlow()

    private val _exportState = MutableStateFlow(ExportPresetUiState())
    val exportState: StateFlow<ExportPresetUiState> = _exportState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var cachedSubjects: List<SubjectEntity> = emptyList()
    private var cachedEntries: List<TimetableEntryEntity> = emptyList()

    init {
        refreshCommunityPresets()
    }

    fun getWebGalleryUrl(): String = remoteRepository.buildWebPresetsGalleryUrl()
    fun getWebUploadUrl(): String = remoteRepository.buildWebUploadUrl()
    fun isBackendConfigured(): Boolean = remoteRepository.isBackendConfigured()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSemesterFilter(semester: String) {
        _selectedSemester.value = semester
        refreshCommunityPresets()
    }

    fun updateSortOrder(order: PresetSortOrder) {
        _sortOrder.value = order
        refreshCommunityPresets()
    }

    fun refreshCommunityPresets() {
        viewModelScope.launch {
            if (!remoteRepository.isBackendConfigured()) {
                _communityState.value = CommunityListState.Error(
                    message = "Community server not linked in this build. You can still Export/Import JSON presets locally or browse via the web.",
                    isUnconfigured = true
                )
                return@launch
            }
            _communityState.value = CommunityListState.Loading
            val res = remoteRepository.fetchPublishedPresets(
                query = _searchQuery.value,
                semester = _selectedSemester.value,
                sortOrder = _sortOrder.value
            )
            res.fold(
                onSuccess = { list -> _communityState.value = CommunityListState.Success(list) },
                onFailure = { err ->
                    _communityState.value = CommunityListState.Error(
                        message = err.localizedMessage ?: "Failed to load community presets.",
                        isUnconfigured = false
                    )
                }
            )
        }
    }

    // ==================== EXPORT FLOW ====================

    fun prepareExportPreview() {
        viewModelScope.launch {
            cachedSubjects = subjectRepository.getAllSubjectsSync()
            cachedEntries = timetableRepository.getAllEntriesSync()
            rebuildExportPreset()
        }
    }

    fun updateExportField(
        title: String? = null,
        description: String? = null,
        institution: String? = null,
        course: String? = null,
        semester: String? = null,
        tagsRaw: String? = null
    ) {
        _exportState.update { state ->
            state.copy(
                title = title ?: state.title,
                description = description ?: state.description,
                institution = institution ?: state.institution,
                course = course ?: state.course,
                semester = semester ?: state.semester,
                tagsRaw = tagsRaw ?: state.tagsRaw
            )
        }
        rebuildExportPreset()
    }

    private fun rebuildExportPreset() {
        val s = _exportState.value
        val tags = s.tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val metadata = PresetMetadata(
            title = s.title.ifBlank { "My Timetable Preset" },
            description = s.description,
            institution = s.institution.ifBlank { "College / University" },
            course = s.course,
            semester = s.semester,
            tags = tags
        )
        val preset = PresetSerializer.buildPresetFromTimetable(cachedSubjects, cachedEntries, metadata)
        val validation = PresetSchemaValidator.validateModel(preset)
        _exportState.update {
            it.copy(
                previewPreset = preset,
                validationErrors = validation.errors
            )
        }
    }

    fun buildValidatedPresetForExport(): Result<TimetablePreset> {
        val s = _exportState.value
        if (s.title.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a preset title."))
        }
        if (s.institution.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter an institution name."))
        }
        val tags = s.tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val preset = PresetSerializer.buildPresetFromTimetable(
            cachedSubjects,
            cachedEntries,
            PresetMetadata(
                title = s.title.trim(),
                description = s.description.trim(),
                institution = s.institution.trim(),
                course = s.course.trim(),
                semester = s.semester.trim(),
                tags = tags
            )
        )
        val validation = PresetSchemaValidator.validateModel(preset)
        return if (validation.isValid) {
            Result.success(preset)
        } else {
            Result.failure(IllegalArgumentException(validation.errors.joinToString("\n")))
        }
    }

    fun savePresetToUri(uri: Uri) {
        viewModelScope.launch {
            val result = buildValidatedPresetForExport()
            result.fold(
                onSuccess = { preset ->
                    PresetSerializer.writePresetToUri(context, uri, preset).fold(
                        onSuccess = { _events.emit("Preset JSON exported (no attendance data included).") },
                        onFailure = { _events.emit("Export failed: ${it.localizedMessage}") }
                    )
                },
                onFailure = { err ->
                    _events.emit(err.localizedMessage ?: "Validation failed")
                }
            )
        }
    }

    fun generateExportJsonString(): Result<String> {
        return buildValidatedPresetForExport().map { PresetSerializer.toJsonString(it, prettyPrint = true) }
    }

    // ==================== IMPORT & APPLY FLOW ====================

    fun loadPresetFromRemoteId(presetId: String) {
        viewModelScope.launch {
            _confirmState.value = PresetConfirmUiState(isLoading = true, remotePresetId = presetId)
            val result = remoteRepository.fetchPresetDetail(presetId)
            result.fold(
                onSuccess = { detail ->
                    loadValidatedPresetIntoConfirm(
                        preset = detail.preset,
                        remoteId = detail.summary.id,
                        creatorName = detail.summary.creatorName,
                        downloadCount = detail.summary.downloadCount
                    )
                },
                onFailure = { err ->
                    _confirmState.value = PresetConfirmUiState(
                        isLoading = false,
                        remotePresetId = presetId,
                        error = err.localizedMessage ?: "Unable to fetch preset."
                    )
                }
            )
        }
    }

    fun loadPresetFromUri(uri: Uri) {
        viewModelScope.launch {
            _confirmState.value = PresetConfirmUiState(isLoading = true)
            PresetSerializer.readPresetFromUri(context, uri).fold(
                onSuccess = { preset ->
                    loadValidatedPresetIntoConfirm(preset = preset)
                },
                onFailure = { err ->
                    _confirmState.value = PresetConfirmUiState(
                        isLoading = false,
                        error = err.localizedMessage ?: "Invalid preset JSON file."
                    )
                }
            )
        }
    }

    private suspend fun loadValidatedPresetIntoConfirm(
        preset: TimetablePreset,
        remoteId: String? = null,
        creatorName: String? = null,
        downloadCount: Int = 0
    ) {
        val subjects = subjectRepository.getAllSubjectsSync()
        val entries = timetableRepository.getAllEntriesSync()
        val defaultMode = ApplyPresetMode.MERGE
        val conflicts = PresetConflictDetector.analyze(preset, subjects, entries, defaultMode)

        _confirmState.value = PresetConfirmUiState(
            isLoading = false,
            remotePresetId = remoteId,
            creatorName = creatorName,
            downloadCount = downloadCount,
            preset = preset,
            applyMode = defaultMode,
            conflictReport = conflicts
        )
    }

    fun setApplyMode(mode: ApplyPresetMode) {
        val preset = _confirmState.value.preset ?: return
        viewModelScope.launch {
            val subjects = subjectRepository.getAllSubjectsSync()
            val entries = timetableRepository.getAllEntriesSync()
            val conflicts = PresetConflictDetector.analyze(preset, subjects, entries, mode)
            _confirmState.update {
                it.copy(applyMode = mode, conflictReport = conflicts)
            }
        }
    }

    fun setOverlapResolution(resolution: OverlapResolution) {
        _confirmState.update { it.copy(overlapResolution = resolution) }
    }

    fun setSubjectResolution(resolution: SubjectConflictResolution) {
        _confirmState.update { it.copy(subjectResolution = resolution) }
    }

    fun confirmAndApplyPreset() {
        val state = _confirmState.value
        val preset = state.preset ?: return
        if (state.isApplying) return

        viewModelScope.launch {
            _confirmState.update { it.copy(isApplying = true, error = null) }
            val res = applyPresetUseCase(
                preset = preset,
                mode = state.applyMode,
                overlapResolution = state.overlapResolution,
                subjectResolution = state.subjectResolution
            )
            res.fold(
                onSuccess = { result ->
                    state.remotePresetId?.let { id ->
                        remoteRepository.recordDownload(id)
                    }
                    _confirmState.update {
                        it.copy(isApplying = false, appliedResult = result)
                    }
                    _events.emit(
                        "Timetable updated (${result.entriesAdded} slots added). Attendance history preserved."
                    )
                },
                onFailure = { err ->
                    _confirmState.update {
                        it.copy(
                            isApplying = false,
                            error = err.localizedMessage ?: "Failed to apply preset."
                        )
                    }
                }
            )
        }
    }
}
