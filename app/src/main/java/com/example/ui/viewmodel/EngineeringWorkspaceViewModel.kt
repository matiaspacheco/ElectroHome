package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.AutomationSimulator
import com.example.automation.CompatibilityIssue
import com.example.data.local.AutomationDeviceEntity
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BoardCircuitLinkEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import com.example.engineering.ElectricalAnalysisReport
import com.example.engineering.ElectricalCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkspaceUiState(
    val projects: List<ProjectEntity> = emptyList(),
    val selectedProjectId: String? = null,
    val rooms: List<RoomEntity> = emptyList(),
    val circuits: List<CircuitEntity> = emptyList(),
    val points: List<ElectricalPointEntity> = emptyList(),
    val boards: List<BoardEntity> = emptyList(),
    val primaryBoardPlacements: List<BoardPlacementEntity> = emptyList(),
    val primaryBoardConnections: List<BoardConnectionEntity> = emptyList(),
    val primaryBoardCircuitLinks: List<BoardCircuitLinkEntity> = emptyList(),
    val conduits: List<ConduitEntity> = emptyList(),
    val automationDevices: List<AutomationDeviceEntity> = emptyList(),
    val automationRules: List<AutomationRuleEntity> = emptyList(),
    val documents: List<DocumentEntity> = emptyList(),
    val demandFactor: Double = 0.8,
    val activeProject: ProjectEntity? = null,
    val primaryBoard: BoardEntity? = null,
    val electricalReport: ElectricalAnalysisReport? = null,
    val compatibilityIssues: List<CompatibilityIssue> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class EngineeringWorkspaceViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ElectroHomeDatabase.getInstance(application)
    private val projectDao = db.projectDao()
    private val electricalDao = db.electricalDao()
    private val automationDao = db.automationDao()
    private val boardDao = db.boardDao()
    private val documentDao = db.documentDao()
    private val conduitDao = db.conduitDao()
    private val linkDao = db.boardCircuitLinkDao()

    private val selectedProjectIdFlow = MutableStateFlow<String?>(null)
    private val demandFactorFlow = MutableStateFlow(0.8)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val activeProjectIdFlow = combine(
        projectDao.observeAll(),
        selectedProjectIdFlow
    ) { projects, selectedId ->
        projects.firstOrNull { it.id == selectedId }?.id ?: projects.firstOrNull()?.id
    }.distinctUntilChanged()

    private data class BoardBundle(
        val boards: List<BoardEntity> = emptyList(),
        val placements: List<BoardPlacementEntity> = emptyList(),
        val connections: List<BoardConnectionEntity> = emptyList(),
        val links: List<BoardCircuitLinkEntity> = emptyList()
    )

    private val boardDataFlow = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == null) flowOf(BoardBundle())
        else boardDao.observeBoardsByProject(pid).flatMapLatest { boards ->
            val firstId = boards.firstOrNull()?.id
            if (firstId == null) flowOf(BoardBundle(boards = boards))
            else combine(
                boardDao.observePlacements(firstId),
                boardDao.observeConnections(firstId),
                linkDao.observeLinksByBoard(firstId)
            ) { pl, co, links -> BoardBundle(boards, pl, co, links) }
        }
    }

    private val conduitsFlow = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else conduitDao.observeConduitsByProject(pid)
    }

    private val electricalBundleFlow = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == null) flowOf(Triple(emptyList(), emptyList(), emptyList()))
        else combine(
            electricalDao.observeRooms(pid),
            electricalDao.observeCircuits(pid),
            electricalDao.observePoints(pid)
        ) { r, c, p -> Triple(r, c, p) }
    }

    private val autoAndDocsFlow = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == null) flowOf(Triple(emptyList(), emptyList(), emptyList()))
        else combine(
            automationDao.observeDevices(pid),
            automationDao.observeRules(pid),
            documentDao.observeDocuments(pid)
        ) { d, r, docs -> Triple(d, r, docs) }
    }

    val uiState: StateFlow<WorkspaceUiState> = combine(
        projectDao.observeAll(),
        activeProjectIdFlow,
        electricalBundleFlow,
        combine(boardDataFlow, conduitsFlow) { b, c -> b to c },
        combine(autoAndDocsFlow, demandFactorFlow) { a, f -> a to f }
    ) { projects, activeId, elec, (boardData, conduits), (autoDocs, df) ->
        val activeProject = projects.firstOrNull { it.id == activeId } ?: projects.firstOrNull()
        val primaryBoard = boardData.boards.firstOrNull()
        val report = activeProject?.let {
            ElectricalCalculator.analyze(
                project = it,
                rooms = elec.first,
                points = elec.third,
                circuits = elec.second,
                board = primaryBoard,
                placements = boardData.placements,
                demandFactor = df
            )
        }
        val issues = AutomationSimulator.checkCompatibility(autoDocs.first)
        WorkspaceUiState(
            projects = projects,
            selectedProjectId = activeId,
            rooms = elec.first,
            circuits = elec.second,
            points = elec.third,
            boards = boardData.boards,
            primaryBoardPlacements = boardData.placements,
            primaryBoardConnections = boardData.connections,
            primaryBoardCircuitLinks = boardData.links,
            conduits = conduits,
            automationDevices = autoDocs.first,
            automationRules = autoDocs.second,
            documents = autoDocs.third,
            demandFactor = df,
            activeProject = activeProject,
            primaryBoard = primaryBoard,
            electricalReport = report,
            compatibilityIssues = issues
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WorkspaceUiState()
        )

    fun selectProject(projectId: String) {
        selectedProjectIdFlow.value = projectId
    }

    fun setDemandFactor(factor: Double) {
        demandFactorFlow.value = factor.coerceIn(0.1, 1.0)
    }

    // Etapa 4 CRUD
    fun saveRoom(room: RoomEntity) = viewModelScope.launch {
        runCatching {
            val computedArea = if (room.lengthM > 0 && room.widthM > 0) room.lengthM * room.widthM else room.areaM2
            electricalDao.upsertRoom(room.copy(name = room.name.trim(), areaM2 = computedArea))
        }.onSuccess {
            _events.emit("Ambiente guardado: ${room.name.trim()}")
        }.onFailure { err ->
            _events.emit("Error al guardar ambiente: ${err.message}")
        }
    }

    fun deleteRoom(id: String) = viewModelScope.launch {
        runCatching { electricalDao.deleteRoom(id) }
            .onSuccess { _events.emit("Ambiente eliminado") }
            .onFailure { err -> _events.emit("Error al eliminar ambiente: ${err.message}") }
    }

    fun saveCircuit(circuit: CircuitEntity) = viewModelScope.launch {
        runCatching {
            electricalDao.upsertCircuit(circuit.copy(code = circuit.code.trim().uppercase(), name = circuit.name.trim()))
        }.onSuccess {
            _events.emit("Circuito guardado: ${circuit.code.trim().uppercase()}")
        }.onFailure { err ->
            _events.emit("Error al guardar circuito: ${err.message}")
        }
    }

    fun deleteCircuit(id: String) = viewModelScope.launch {
        runCatching { electricalDao.deleteCircuit(id) }
            .onSuccess { _events.emit("Circuito eliminado") }
            .onFailure { err -> _events.emit("Error al eliminar circuito: ${err.message}") }
    }

    fun savePoint(point: ElectricalPointEntity) = viewModelScope.launch {
        runCatching { electricalDao.upsertPoint(point.copy(name = point.name.trim())) }
            .onSuccess { _events.emit("Punto guardado: ${point.name.trim()}") }
            .onFailure { err -> _events.emit("Error al guardar punto: ${err.message}") }
    }

    fun deletePoint(id: String) = viewModelScope.launch {
        runCatching { electricalDao.deletePoint(id) }
            .onSuccess { _events.emit("Punto eliminado") }
            .onFailure { err -> _events.emit("Error al eliminar punto: ${err.message}") }
    }

    fun saveConduit(conduit: ConduitEntity) = viewModelScope.launch {
        runCatching { conduitDao.upsertConduit(conduit.copy(name = conduit.name.trim())) }
            .onSuccess { _events.emit("Canalización guardada: ${conduit.name.trim()}") }
            .onFailure { err -> _events.emit("Error al guardar canalización: ${err.message}") }
    }

    fun deleteConduit(id: String) = viewModelScope.launch {
        runCatching { conduitDao.deleteConduit(id) }
            .onSuccess { _events.emit("Canalización eliminada") }
            .onFailure { err -> _events.emit("Error al eliminar canalización: ${err.message}") }
    }

    // Etapa 5 CRUD
    fun saveAutomationDevice(device: AutomationDeviceEntity) = viewModelScope.launch {
        runCatching { automationDao.upsertDevice(device.copy(name = device.name.trim())) }
            .onSuccess { _events.emit("Dispositivo domótico guardado") }
            .onFailure { err -> _events.emit("Error al guardar dispositivo: ${err.message}") }
    }

    fun deleteAutomationDevice(id: String) = viewModelScope.launch {
        runCatching { automationDao.deleteDevice(id) }
            .onSuccess { _events.emit("Dispositivo eliminado") }
            .onFailure { err -> _events.emit("Error al eliminar dispositivo: ${err.message}") }
    }

    fun saveAutomationRule(rule: AutomationRuleEntity) = viewModelScope.launch {
        runCatching { automationDao.upsertRule(rule.copy(name = rule.name.trim())) }
            .onSuccess { _events.emit("Automatización guardada") }
            .onFailure { err -> _events.emit("Error al guardar automatización: ${err.message}") }
    }

    fun toggleAutomationRule(rule: AutomationRuleEntity) = viewModelScope.launch {
        runCatching { automationDao.upsertRule(rule.copy(enabled = !rule.enabled)) }
            .onFailure { err -> _events.emit("Error al actualizar regla: ${err.message}") }
    }

    fun duplicateAutomationRule(rule: AutomationRuleEntity) = viewModelScope.launch {
        runCatching {
            automationDao.upsertRule(
                rule.copy(
                    id = java.util.UUID.randomUUID().toString(),
                    name = "${rule.name} (Copia)"
                )
            )
        }.onSuccess {
            _events.emit("Automatización duplicada")
        }.onFailure { err ->
            _events.emit("Error al duplicar automatización: ${err.message}")
        }
    }

    fun deleteAutomationRule(id: String) = viewModelScope.launch {
        runCatching { automationDao.deleteRule(id) }
            .onSuccess { _events.emit("Automatización eliminada") }
            .onFailure { err -> _events.emit("Error al eliminar automatización: ${err.message}") }
    }

    // Etapa 6 PDF History
    fun recordGeneratedDocument(doc: DocumentEntity) = viewModelScope.launch {
        runCatching { documentDao.upsertDocument(doc) }
            .onSuccess { _events.emit("Informe PDF registrado (${doc.pageCount} págs.)") }
            .onFailure { err -> _events.emit("Error al registrar PDF: ${err.message}") }
    }

    fun deleteDocumentRecord(id: String) = viewModelScope.launch {
        runCatching { documentDao.deleteDocument(id) }
            .onSuccess { _events.emit("Registro de documento eliminado") }
            .onFailure { err -> _events.emit("Error al eliminar documento: ${err.message}") }
    }

    fun notifyMessage(msg: String) = viewModelScope.launch { _events.emit(msg) }
}
