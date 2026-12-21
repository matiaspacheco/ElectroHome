package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupParseResult
import com.example.data.backup.ElectroHomeBackupPayload
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectHistoryEntity
import com.example.data.repository.AppPreferences
import com.example.data.repository.BoardRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.ExperienceMode
import com.example.domain.model.ProjectStatus
import androidx.room.withTransaction
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ProjectFilter(val label: String) {
    TODOS("Todos"),
    ACTIVOS("Activos"),
    BORRADORES("Borradores"),
    MONOFASICO("Monofásico"),
    TRIFASICO("Trifásico"),
    ARCHIVADOS("Archivados")
}

data class MainUiState(
    val isLoading: Boolean = true,
    val projects: List<ProjectEntity> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val searchQuery: String = "",
    val selectedFilter: ProjectFilter = ProjectFilter.TODOS,
    val pendingRestorePayload: ElectroHomeBackupPayload? = null,
    val lastError: String? = null,
    val activeProject: ProjectEntity? = null,
    val recentProjects: List<ProjectEntity> = emptyList(),
    val filteredProjects: List<ProjectEntity> = emptyList()
)

private fun computeActiveProject(
    projects: List<ProjectEntity>,
    activeId: String?
): ProjectEntity? =
    projects.firstOrNull { it.id == activeId }
        ?: projects.firstOrNull { it.status != ProjectStatus.ARCHIVADO.name }
        ?: projects.firstOrNull()

private fun computeRecentProjects(projects: List<ProjectEntity>): List<ProjectEntity> =
    projects
        .filter { it.status != ProjectStatus.ARCHIVADO.name }
        .sortedByDescending { it.updatedAt }
        .take(5)

private fun computeFilteredProjects(
    projects: List<ProjectEntity>,
    searchQuery: String,
    selectedFilter: ProjectFilter
): List<ProjectEntity> {
    val q = searchQuery.trim().lowercase()
    return projects.filter { project ->
        val matchesFilter = when (selectedFilter) {
            ProjectFilter.TODOS -> true
            ProjectFilter.ACTIVOS -> project.status == ProjectStatus.EN_CURSO.name ||
                project.status == ProjectStatus.EN_REVISION.name
            ProjectFilter.BORRADORES -> project.status == ProjectStatus.BORRADOR.name
            ProjectFilter.MONOFASICO -> project.supplyType == "MONOFASICO"
            ProjectFilter.TRIFASICO -> project.supplyType == "TRIFASICO"
            ProjectFilter.ARCHIVADOS -> project.status == ProjectStatus.ARCHIVADO.name
        }
        val matchesQuery = q.isEmpty() ||
            project.name.lowercase().contains(q) ||
            project.clientName.lowercase().contains(q) ||
            project.locality.lowercase().contains(q) ||
            project.province.lowercase().contains(q)
        matchesFilter && matchesQuery
    }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ElectroHomeDatabase.getInstance(application)
    private val backupManager = BackupManager()
    val projectRepository = ProjectRepository(database.projectDao(), backupManager)
    val preferencesRepository = PreferencesRepository(database.preferenceDao())
    val catalogRepository = CatalogRepository(database.catalogDao())
    val boardRepository = BoardRepository(database.boardDao())

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedFilterFlow = MutableStateFlow(ProjectFilter.TODOS)
    private val pendingRestoreFlow = MutableStateFlow<ElectroHomeBackupPayload?>(null)
    private val lastErrorFlow = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        projectRepository.allProjects,
        preferencesRepository.preferencesFlow,
        searchQueryFlow,
        selectedFilterFlow,
        combine(pendingRestoreFlow, lastErrorFlow) { a, b -> a to b }
    ) { projects, prefs, query, filter, (pendingRestore, error) ->
        MainUiState(
            isLoading = false,
            projects = projects,
            preferences = prefs,
            searchQuery = query,
            selectedFilter = filter,
            pendingRestorePayload = pendingRestore,
            lastError = error,
            activeProject = computeActiveProject(projects, prefs.activeProjectId),
            recentProjects = computeRecentProjects(projects),
            filteredProjects = computeFilteredProjects(projects, query, filter)
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MainUiState(isLoading = true)
        )

    fun observeProject(id: String): Flow<ProjectEntity?> = projectRepository.observeProject(id)

    fun observeHistory(projectId: String): Flow<List<ProjectHistoryEntity>> =
        projectRepository.observeHistory(projectId)

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun setSelectedFilter(filter: ProjectFilter) {
        selectedFilterFlow.value = filter
    }

    fun setActiveProject(projectId: String) {
        viewModelScope.launch {
            preferencesRepository.setActiveProjectId(projectId)
        }
    }

    fun clearError() {
        lastErrorFlow.value = null
    }

    fun saveProject(
        project: ProjectEntity,
        actionLabel: String = "Proyecto actualizado",
        detail: String = "",
        silent: Boolean = false,
        onSaved: ((ProjectEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            runCatching {
                val saved = projectRepository.saveProject(project, actionLabel, detail)
                if (uiState.value.preferences.activeProjectId == null) {
                    preferencesRepository.setActiveProjectId(saved.id)
                }
                saved
            }.onSuccess { saved ->
                if (!silent) emitMessage("Proyecto guardado localmente en SQLite")
                onSaved?.invoke(saved)
            }.onFailure { err ->
                val msg = "No se pudo guardar: ${err.message ?: "error desconocido"}"
                lastErrorFlow.value = msg
                emitMessage(msg)
            }
        }
    }

    fun duplicateProject(projectId: String, onDuplicated: ((ProjectEntity) -> Unit)? = null) {
        viewModelScope.launch {
            runCatching { projectRepository.duplicateProject(projectId) }
                .onSuccess { copy ->
                    if (copy != null) {
                        emitMessage("Proyecto duplicado: ${copy.name}")
                        onDuplicated?.invoke(copy)
                    }
                }
                .onFailure { err ->
                    val msg = "Error al duplicar: ${err.message}"
                    lastErrorFlow.value = msg
                    emitMessage(msg)
                }
        }
    }

    fun toggleArchiveProject(projectId: String) {
        viewModelScope.launch {
            runCatching { projectRepository.toggleArchive(projectId) }
                .onSuccess { updated ->
                    if (updated != null) {
                        val isArch = updated.status == ProjectStatus.ARCHIVADO.name
                        emitMessage(if (isArch) "Proyecto archivado" else "Proyecto restaurado")
                    }
                }
                .onFailure { err ->
                    lastErrorFlow.value = err.message
                    emitMessage("Error al cambiar estado: ${err.message}")
                }
        }
    }

    fun deleteProject(projectId: String, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            runCatching {
                projectRepository.deleteProject(projectId)
                if (uiState.value.preferences.activeProjectId == projectId) {
                    val remaining = projectRepository.getAllOnce().firstOrNull()
                    preferencesRepository.setActiveProjectId(remaining?.id)
                }
            }.onSuccess {
                emitMessage("Proyecto eliminado permanentemente")
                onDeleted?.invoke()
            }.onFailure { err ->
                lastErrorFlow.value = err.message
                emitMessage("Error al eliminar: ${err.message}")
            }
        }
    }

    fun createDemoProject(onCreated: ((ProjectEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            runCatching {
                val demo = projectRepository.createDemoProject(
                    defaultProvince = prefs.defaultProvince,
                    defaultLocality = prefs.defaultLocality
                )
                preferencesRepository.setActiveProjectId(demo.id)
                demo
            }.onSuccess { demo ->
                emitMessage("Proyecto DEMO creado (identificado como ejemplo)")
                onCreated?.invoke(demo)
            }.onFailure { err ->
                lastErrorFlow.value = err.message
                emitMessage("No se pudo crear el ejemplo: ${err.message}")
            }
        }
    }

    // Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setExperienceMode(mode: ExperienceMode) {
        viewModelScope.launch {
            preferencesRepository.setExperienceMode(mode)
            emitMessage("Cambiado a ${mode.label}")
        }
    }

    fun setAppDisplayName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            preferencesRepository.setAppDisplayName(name)
            emitMessage("Nombre comercial actualizado")
        }
    }

    fun setDeveloperName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            preferencesRepository.setDeveloperName(name)
            emitMessage("Datos del desarrollador actualizados")
        }
    }

    fun setDefaultJurisdiction(province: String, locality: String, utility: String) {
        viewModelScope.launch {
            preferencesRepository.setDefaultProvince(province)
            preferencesRepository.setDefaultLocality(locality)
            preferencesRepository.setDefaultUtility(utility)
            emitMessage("Jurisdicción predeterminada guardada")
        }
    }

    // Backup & Restore (all I/O & JSON serialization off main thread; atomic restore transaction)
    suspend fun generateFullBackupJson(): String = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.getAllEntitiesOnce()
        val catalog = catalogRepository.getAllOnce()
        val boards = boardRepository.getAllBoardsOnce()
        val placements = boardRepository.getAllPlacementsOnce()
        val connections = boardRepository.getAllConnectionsOnce()
        val rooms = database.electricalDao().getAllRoomsOnce()
        val circuits = database.electricalDao().getAllCircuitsOnce()
        val points = database.electricalDao().getAllPointsOnce()
        val devices = database.automationDao().getAllDevicesOnce()
        val rules = database.automationDao().getAllRulesOnce()
        val docs = database.documentDao().getAllDocumentsOnce()
        val conduits = database.conduitDao().getAllConduitsOnce()
        val links = database.boardCircuitLinkDao().getAllLinksOnce()
        projectRepository.buildFullBackupJson(
            preferences = prefs,
            catalogComponents = catalog,
            boards = boards,
            boardPlacements = placements,
            boardConnections = connections,
            rooms = rooms,
            circuits = circuits,
            electricalPoints = points,
            automationDevices = devices,
            automationRules = rules,
            documents = docs,
            conduits = conduits,
            boardCircuitLinks = links
        )
    }

    suspend fun generateSingleProjectBackupJson(projectId: String): String? = withContext(Dispatchers.IO) {
        projectRepository.buildSingleProjectBackupJson(
            projectId = projectId,
            boards = boardRepository.getAllBoardsOnce(),
            boardPlacements = boardRepository.getAllPlacementsOnce(),
            boardConnections = boardRepository.getAllConnectionsOnce(),
            rooms = database.electricalDao().getAllRoomsOnce(),
            circuits = database.electricalDao().getAllCircuitsOnce(),
            electricalPoints = database.electricalDao().getAllPointsOnce(),
            automationDevices = database.automationDao().getAllDevicesOnce(),
            automationRules = database.automationDao().getAllRulesOnce(),
            documents = database.documentDao().getAllDocumentsOnce(),
            conduits = database.conduitDao().getAllConduitsOnce(),
            boardCircuitLinks = database.boardCircuitLinkDao().getAllLinksOnce()
        )
    }

    fun stageRestoreFromJson(rawJson: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                backupManager.parseJson(rawJson)
            }
            when (result) {
                is BackupParseResult.Success -> {
                    pendingRestoreFlow.value = result.payload
                }
                is BackupParseResult.Error -> {
                    lastErrorFlow.value = result.message
                    emitMessage(result.message)
                }
            }
        }
    }

    fun cancelPendingRestore() {
        pendingRestoreFlow.value = null
    }

    fun confirmPendingRestore(includePreferences: Boolean = true) {
        val payload = pendingRestoreFlow.value ?: return
        pendingRestoreFlow.value = null
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    database.withTransaction {
                        val restoredProjects = projectRepository.restoreProjectsFromPayload(payload)
                        if (includePreferences && payload.preferences.isNotEmpty()) {
                            preferencesRepository.restoreEntities(payload.preferences)
                        }
                        if (payload.catalogComponents.isNotEmpty()) {
                            catalogRepository.restoreAll(payload.catalogComponents)
                        }
                        val validProjectIds = payload.projects.map { it.id }.toSet()
                        val validBoards = payload.boards.filter { it.projectId in validProjectIds }
                        val validBoardIds = validBoards.map { it.id }.toSet()
                        if (validBoards.isNotEmpty()) {
                            boardRepository.restoreAll(
                                boards = validBoards,
                                placements = payload.boardPlacements,
                                connections = payload.boardConnections
                            )
                        }
                        val validRooms = payload.rooms.filter { it.projectId in validProjectIds }
                        val validCircuits = payload.circuits.filter { it.projectId in validProjectIds }
                        val validCircuitIds = validCircuits.map { it.id }.toSet()
                        val validPoints = payload.electricalPoints.filter { it.projectId in validProjectIds }
                        val validDevices = payload.automationDevices.filter { it.projectId in validProjectIds }
                        val validRules = payload.automationRules.filter { it.projectId in validProjectIds }
                        val validDocs = payload.documents.filter { it.projectId in validProjectIds }
                        val validConduits = payload.conduits.filter { it.projectId in validProjectIds }
                        val validLinks = payload.boardCircuitLinks.filter {
                            it.boardId in validBoardIds && it.circuitId in validCircuitIds
                        }
                        if (validRooms.isNotEmpty()) database.electricalDao().upsertRooms(validRooms)
                        if (validCircuits.isNotEmpty()) database.electricalDao().upsertCircuits(validCircuits)
                        if (validPoints.isNotEmpty()) database.electricalDao().upsertPoints(validPoints)
                        if (validDevices.isNotEmpty()) database.automationDao().upsertDevices(validDevices)
                        if (validRules.isNotEmpty()) database.automationDao().upsertRules(validRules)
                        if (validDocs.isNotEmpty()) database.documentDao().upsertDocuments(validDocs)
                        if (validConduits.isNotEmpty()) database.conduitDao().upsertConduits(validConduits)
                        if (validLinks.isNotEmpty()) database.boardCircuitLinkDao().upsertLinks(validLinks)
                        Triple(restoredProjects, payload.catalogComponents.size, validBoards.size)
                    }
                }
            }.onSuccess { (pCount, cCount, bCount) ->
                emitMessage("Restaurado: $pCount proyecto(s), $cCount ítem(s) catálogo, $bCount tablero(s)")
            }.onFailure { err ->
                val msg = "Error al restaurar respaldo: ${err.message}"
                lastErrorFlow.value = msg
                emitMessage(msg)
            }
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch { emitMessage(message) }
    }

    private suspend fun emitMessage(message: String) {
        _events.emit(message)
    }
}
