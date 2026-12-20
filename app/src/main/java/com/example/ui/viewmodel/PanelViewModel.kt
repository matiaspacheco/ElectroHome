package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CatalogComponentEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.repository.BoardRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.TerminalAnchorCodec
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.WireType
import com.example.engineering.BoardGeometryValidator
import com.example.engineering.BoardValidationSummary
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class BoardLayoutSnapshot(
    val placements: List<BoardPlacementEntity>,
    val connections: List<BoardConnectionEntity>
)

data class PanelUiState(
    val projects: List<ProjectEntity> = emptyList(),
    val boards: List<BoardEntity> = emptyList(),
    val catalogDinItems: List<CatalogComponentEntity> = emptyList(),
    val catalogAllItems: List<CatalogComponentEntity> = emptyList(),
    val activeProjectCircuits: List<CircuitEntity> = emptyList(),
    val selectedBoardId: String? = null,
    val placements: List<BoardPlacementEntity> = emptyList(),
    val connections: List<BoardConnectionEntity> = emptyList(),
    val selectedPlacementIds: Set<String> = emptySet(),
    val connectSourceId: String? = null,
    val showConnectionPoints: Boolean = true,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeBoard: BoardEntity? = null,
    val validation: BoardValidationSummary? = null,
    val primarySelectedPlacement: BoardPlacementEntity? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PanelViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ElectroHomeDatabase.getInstance(application)
    private val boardRepo = BoardRepository(db.boardDao())
    private val projectRepo = ProjectRepository(db.projectDao())
    private val catalogRepo = CatalogRepository(db.catalogDao())
    private val prefsRepo = PreferencesRepository(db.preferenceDao())
    private val electricalDao = db.electricalDao()

    private val selectedBoardIdFlow = MutableStateFlow<String?>(null)
    private val selectedPlacementIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val connectSourceIdFlow = MutableStateFlow<String?>(null)
    private val historyMutex = Mutex()
    private val undoStack = ArrayDeque<BoardLayoutSnapshot>()
    private val redoStack = ArrayDeque<BoardLayoutSnapshot>()
    private val undoFlagsFlow = MutableStateFlow(false to false)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            catalogRepo.seedIfEmpty()
        }
    }

    private val activeBoardIdFlow = combine(
        boardRepo.allBoards,
        selectedBoardIdFlow
    ) { boards, selectedId ->
        boards.firstOrNull { it.id == selectedId }?.id ?: boards.firstOrNull()?.id
    }.distinctUntilChanged()

    private val activeBoardProjectIdFlow = combine(
        boardRepo.allBoards,
        activeBoardIdFlow
    ) { boards, activeId ->
        boards.firstOrNull { it.id == activeId }?.projectId
    }.distinctUntilChanged()

    private val placementsFlow = activeBoardIdFlow.flatMapLatest { boardId ->
        if (boardId == null) flowOf(emptyList()) else boardRepo.observePlacements(boardId)
    }

    private val connectionsFlow = activeBoardIdFlow.flatMapLatest { boardId ->
        if (boardId == null) flowOf(emptyList()) else boardRepo.observeConnections(boardId)
    }

    private val activeProjectCircuitsFlow = activeBoardProjectIdFlow.flatMapLatest { projectId ->
        if (projectId.isNullOrBlank()) flowOf(emptyList()) else electricalDao.observeCircuits(projectId)
    }

    private val showConnectionPointsFlow = prefsRepo.preferencesFlow
        .map { it.showConnectionPoints }
        .distinctUntilChanged()

    val uiState: StateFlow<PanelUiState> = combine(
        combine(
            projectRepo.allProjects,
            boardRepo.allBoards,
            catalogRepo.allComponents,
            activeBoardIdFlow,
            activeProjectCircuitsFlow
        ) { projects, boards, catalog, activeId, circuits ->
            PanelCatalogBundle(projects, boards, catalog, activeId, circuits)
        },
        combine(
            placementsFlow,
            connectionsFlow,
            selectedPlacementIdsFlow,
            connectSourceIdFlow,
            undoFlagsFlow
        ) { placements, connections, selectedIds, connectSource, undoFlags ->
            PanelSelectionBundle(placements, connections, selectedIds, connectSource, undoFlags)
        },
        showConnectionPointsFlow
    ) { catalogBundle, bundle, showPoints ->
        val boards = catalogBundle.boards
        val activeBoard = boards.firstOrNull { it.id == catalogBundle.activeBoardId } ?: boards.firstOrNull()
        val validSelection = if (bundle.selectedIds.isEmpty()) {
            emptySet()
        } else {
            val existingIds = bundle.placements.mapTo(HashSet(bundle.placements.size)) { it.id }
            bundle.selectedIds.filterTo(LinkedHashSet()) { it in existingIds }
        }
        val primarySelected = validSelection.firstOrNull()?.let { id ->
            bundle.placements.firstOrNull { it.id == id }
        }
        val validation = activeBoard?.let { BoardGeometryValidator.validate(it, bundle.placements) }
        PanelUiState(
            projects = catalogBundle.projects,
            boards = boards,
            catalogDinItems = catalogBundle.catalogAll.filter { it.dinModules > 0 },
            catalogAllItems = catalogBundle.catalogAll,
            activeProjectCircuits = catalogBundle.circuits,
            selectedBoardId = catalogBundle.activeBoardId,
            placements = bundle.placements,
            connections = bundle.connections,
            selectedPlacementIds = validSelection,
            connectSourceId = bundle.connectSourceId,
            showConnectionPoints = showPoints,
            canUndo = bundle.undoFlags.first,
            canRedo = bundle.undoFlags.second,
            activeBoard = activeBoard,
            validation = validation,
            primarySelectedPlacement = primarySelected
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PanelUiState()
        )

    private data class PanelCatalogBundle(
        val projects: List<ProjectEntity>,
        val boards: List<BoardEntity>,
        val catalogAll: List<CatalogComponentEntity>,
        val activeBoardId: String?,
        val circuits: List<CircuitEntity>
    )

    private data class PanelSelectionBundle(
        val placements: List<BoardPlacementEntity>,
        val connections: List<BoardConnectionEntity>,
        val selectedIds: Set<String>,
        val connectSourceId: String?,
        val undoFlags: Pair<Boolean, Boolean>
    )

    fun selectBoard(boardId: String) {
        if (selectedBoardIdFlow.value != boardId) {
            selectedBoardIdFlow.value = boardId
            selectedPlacementIdsFlow.value = emptySet()
            connectSourceIdFlow.value = null
            viewModelScope.launch {
                historyMutex.withLock {
                    undoStack.clear()
                    redoStack.clear()
                    syncUndoFlags()
                }
            }
        }
    }

    fun setShowConnectionPoints(show: Boolean) {
        viewModelScope.launch {
            runCatching { prefsRepo.setShowConnectionPoints(show) }
        }
    }

    fun selectPlacement(id: String?, multiSelect: Boolean = false) {
        if (id == null) {
            selectedPlacementIdsFlow.value = emptySet()
            return
        }
        selectedPlacementIdsFlow.value = if (multiSelect) {
            val current = selectedPlacementIdsFlow.value
            if (id in current) current - id else current + id
        } else {
            setOf(id)
        }
    }

    fun startOrCancelConnectMode(sourceId: String?) {
        connectSourceIdFlow.value = sourceId
    }

    fun createOrUpdateBoard(board: BoardEntity) {
        viewModelScope.launch {
            runCatching { boardRepo.saveBoard(board) }
                .onSuccess { saved ->
                    selectedBoardIdFlow.value = saved.id
                    _events.emit("Gabinete guardado: ${saved.name}")
                }
                .onFailure { err ->
                    _events.emit("Error al guardar gabinete: ${err.message}")
                }
        }
    }

    fun deleteBoard(boardId: String) {
        viewModelScope.launch {
            runCatching { boardRepo.deleteBoard(boardId) }
                .onSuccess {
                    if (selectedBoardIdFlow.value == boardId) {
                        selectedBoardIdFlow.value = null
                    }
                    historyMutex.withLock {
                        undoStack.clear()
                        redoStack.clear()
                        syncUndoFlags()
                    }
                    _events.emit("Tablero eliminado")
                }
                .onFailure { err -> _events.emit("Error al eliminar tablero: ${err.message}") }
        }
    }

    fun addComponentFromCatalog(component: CatalogComponentEntity) {
        val board = uiState.value.activeBoard ?: return
        val currentPlacements = uiState.value.placements
        val width = component.dinModules.coerceAtLeast(1)
        val slot = BoardGeometryValidator.findFirstFreeSlot(board, currentPlacements, width)

        if (slot == null) {
            viewModelScope.launch {
                _events.emit("Sin espacio contiguo libre para $width mód. en este gabinete.")
            }
            return
        }

        val (row, startMod) = slot
        val nextNumber = currentPlacements.count { it.family == component.family } + 1
        val prefix = when (component.family) {
            "TERMOMAGNETICO" -> "TM"
            "DIFERENCIAL" -> "ID"
            "PROTECTOR_TENSION" -> "PT"
            "DPS" -> "DPS"
            "CONTACTOR" -> "KM"
            "RELE" -> "RL"
            "TEMPORIZADOR" -> "KT"
            "GUARDAMOTOR" -> "GM"
            "FUSIBLE" -> "FU"
            "MEDIDOR" -> "ME"
            "TRANSFORMADOR" -> "TR"
            "FUENTE" -> "FA"
            "BORNERA" -> "BN"
            "BARRA" -> "BR"
            else -> "C"
        }
        val defaultTerminals = TerminalAnchorDefaults.forFamily(component.family, component.poles, width)
        val placement = BoardPlacementEntity(
            id = UUID.randomUUID().toString(),
            boardId = board.id,
            componentId = component.id,
            label = "$prefix$nextNumber",
            family = component.family,
            manufacturer = component.manufacturer,
            model = component.name,
            rowIndex = row,
            startModule = startMod,
            moduleWidth = width,
            poles = component.poles,
            ratedCurrentA = component.ratedCurrentA,
            curveType = component.curveType,
            differentialMa = component.differentialMa,
            breakingCapacityKa = component.breakingCapacityKa,
            isGeneric = component.isGeneric,
            terminalsJson = TerminalAnchorCodec.encode(defaultTerminals)
        )

        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.upsertPlacement(placement)
            }.onSuccess {
                selectedPlacementIdsFlow.value = setOf(placement.id)
                _events.emit("${placement.label} agregado en Fila ${row + 1}, mód. ${startMod + 1}")
            }.onFailure { err ->
                _events.emit("Error al agregar componente: ${err.message}")
            }
        }
    }

    fun movePlacement(placementId: String, newRow: Int, newStartModule: Int, pushUndo: Boolean = true) {
        val board = uiState.value.activeBoard ?: return
        val existing = uiState.value.placements.firstOrNull { it.id == placementId } ?: return
        val clampedRow = newRow.coerceIn(0, board.rows - 1)
        val clampedStart = newStartModule.coerceIn(0, (board.modulesPerRow - 1).coerceAtLeast(0))
        if (clampedRow == existing.rowIndex && clampedStart == existing.startModule) return

        viewModelScope.launch {
            runCatching {
                if (pushUndo) pushUndoSnapshot(board.id)
                boardRepo.upsertPlacement(
                    existing.copy(rowIndex = clampedRow, startModule = clampedStart)
                )
            }
        }
    }

    /**
     * Moves ONLY one independent terminal anchor on a component using normalized (0.0..1.0)
     * coordinates. Does NOT alter any other anchor point, device bounds, or connected wire data.
     */
    fun updateSingleTerminalAnchor(
        placementId: String,
        terminalId: String,
        newNormX: Float,
        newNormY: Float
    ) {
        val board = uiState.value.activeBoard ?: return
        val existing = uiState.value.placements.firstOrNull { it.id == placementId } ?: return
        val currentAnchors = TerminalAnchorDefaults.resolveForPlacement(existing)
        val updatedAnchors = TerminalAnchorDefaults.updateSingleTerminal(currentAnchors, terminalId, newNormX, newNormY)
        val encoded = TerminalAnchorCodec.encode(updatedAnchors)
        if (encoded == existing.terminalsJson) return

        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.updatePlacementTerminals(board.id, existing.id, encoded)
            }.onFailure { err ->
                _events.emit("Error al guardar punto de conexión: ${err.message}")
            }
        }
    }

    fun resetSingleTerminalAnchor(placementId: String, terminalId: String) {
        val board = uiState.value.activeBoard ?: return
        val existing = uiState.value.placements.firstOrNull { it.id == placementId } ?: return
        val updatedAnchors = TerminalAnchorDefaults.resetSingleTerminal(existing, terminalId)
        val encoded = TerminalAnchorCodec.encode(updatedAnchors)

        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.updatePlacementTerminals(board.id, existing.id, encoded)
            }.onSuccess {
                _events.emit("Borne restablecido a su posición original")
            }.onFailure { err ->
                _events.emit("Error al restablecer borne: ${err.message}")
            }
        }
    }

    fun resetAllTerminalAnchors(placementId: String) {
        val board = uiState.value.activeBoard ?: return
        val existing = uiState.value.placements.firstOrNull { it.id == placementId } ?: return
        val defaults = TerminalAnchorDefaults.forFamily(existing.family, existing.poles, existing.moduleWidth)
        val encoded = TerminalAnchorCodec.encode(defaults)

        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.updatePlacementTerminals(board.id, existing.id, encoded)
            }.onSuccess {
                _events.emit("Todos los bornes de ${existing.label} restablecidos")
            }.onFailure { err ->
                _events.emit("Error al restablecer bornes: ${err.message}")
            }
        }
    }

    fun notifyTerminalsSaved(label: String) {
        viewModelScope.launch {
            _events.emit("Distribución de bornes de $label guardada en SQLite")
        }
    }

    fun rotateSelectedPlacement() {
        val placement = uiState.value.primarySelectedPlacement ?: return
        val board = uiState.value.activeBoard ?: return
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                val nextRot = if (placement.rotationDeg == 0) 180 else 0
                boardRepo.upsertPlacement(placement.copy(rotationDeg = nextRot))
            }.onSuccess {
                val nextRot = if (placement.rotationDeg == 0) 180 else 0
                _events.emit("${placement.label} girado a ${nextRot}°")
            }
        }
    }

    fun updatePlacementDetails(placementId: String, newLabel: String, newNotes: String) {
        val board = uiState.value.activeBoard ?: return
        val existing = uiState.value.placements.firstOrNull { it.id == placementId } ?: return
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.upsertPlacement(
                    existing.copy(label = newLabel.trim().ifBlank { existing.label }, notes = newNotes.trim())
                )
            }.onSuccess {
                _events.emit("Componente actualizado")
            }
        }
    }

    fun duplicateSelectedPlacement() {
        val source = uiState.value.primarySelectedPlacement ?: return
        val board = uiState.value.activeBoard ?: return
        val slot = BoardGeometryValidator.findFirstFreeSlot(board, uiState.value.placements, source.moduleWidth)
        if (slot == null) {
            viewModelScope.launch { _events.emit("No hay espacio libre suficiente para duplicar.") }
            return
        }
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            label = "${source.label}-B",
            rowIndex = slot.first,
            startModule = slot.second
        )
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.upsertPlacement(copy)
            }.onSuccess {
                selectedPlacementIdsFlow.value = setOf(copy.id)
                _events.emit("Duplicado como ${copy.label}")
            }
        }
    }

    fun deleteSelectedPlacements() {
        val board = uiState.value.activeBoard ?: return
        val ids = uiState.value.selectedPlacementIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                ids.forEach { boardRepo.deletePlacement(it) }
            }.onSuccess {
                selectedPlacementIdsFlow.value = emptySet()
                _events.emit("${ids.size} componente(s) eliminado(s)")
            }.onFailure { err ->
                _events.emit("Error al eliminar: ${err.message}")
            }
        }
    }

    fun alignActiveRowLeft() {
        val board = uiState.value.activeBoard ?: return
        val targetRow = uiState.value.primarySelectedPlacement?.rowIndex ?: 0
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                val aligned = BoardGeometryValidator.alignRowLeft(board, uiState.value.placements, targetRow)
                boardRepo.replaceBoardLayout(board.id, aligned, uiState.value.connections)
            }.onSuccess {
                _events.emit("Fila ${targetRow + 1} alineada a la izquierda")
            }
        }
    }

    fun distributeActiveRow() {
        val board = uiState.value.activeBoard ?: return
        val targetRow = uiState.value.primarySelectedPlacement?.rowIndex ?: 0
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                val distributed = BoardGeometryValidator.distributeRowEvenly(board, uiState.value.placements, targetRow)
                boardRepo.replaceBoardLayout(board.id, distributed, uiState.value.connections)
            }.onSuccess {
                _events.emit("Fila ${targetRow + 1} distribuida uniformemente")
            }
        }
    }

    fun addConnection(
        fromId: String,
        toId: String,
        wireType: WireType,
        sectionMm2: String,
        terminalFrom: String,
        terminalTo: String,
        label: String,
        fromTerminalId: String = "",
        toTerminalId: String = "",
        circuitCode: String = ""
    ) {
        val board = uiState.value.activeBoard ?: return
        if (fromId == toId) {
            viewModelScope.launch { _events.emit("Origen y destino deben ser diferentes.") }
            return
        }
        val conn = BoardConnectionEntity(
            id = UUID.randomUUID().toString(),
            boardId = board.id,
            fromPlacementId = fromId,
            toPlacementId = toId,
            wireType = wireType.name,
            sectionMm2 = sectionMm2.trim(),
            terminalFrom = terminalFrom.trim().ifBlank { "Salida" },
            terminalTo = terminalTo.trim().ifBlank { "Entrada" },
            label = label.trim(),
            fromTerminalId = fromTerminalId,
            toTerminalId = toTerminalId,
            circuitCode = circuitCode.trim()
        )
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.upsertConnection(conn)
            }.onSuccess {
                connectSourceIdFlow.value = null
                _events.emit("Conexión ${wireType.shortLabel} (${conn.sectionMm2}) registrada")
            }.onFailure { err ->
                _events.emit("Error al crear conexión: ${err.message}")
            }
        }
    }

    fun updateConnection(updated: BoardConnectionEntity) {
        val board = uiState.value.activeBoard ?: return
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.updateConnection(updated)
            }.onSuccess {
                _events.emit("Conexión actualizada (${updated.sectionMm2.ifBlank { "sin sección" }})")
            }.onFailure { err ->
                _events.emit("Error al actualizar conexión: ${err.message}")
            }
        }
    }

    fun deleteConnection(connectionId: String) {
        val board = uiState.value.activeBoard ?: return
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.deleteConnection(connectionId)
            }.onSuccess {
                _events.emit("Conexión eliminada")
            }
        }
    }

    fun undo() {
        val board = uiState.value.activeBoard ?: return
        viewModelScope.launch {
            val previous = historyMutex.withLock {
                if (undoStack.isEmpty()) return@withLock null
                val current = BoardLayoutSnapshot(
                    placements = boardRepo.getPlacementsOnce(board.id),
                    connections = boardRepo.getConnectionsOnce(board.id)
                )
                redoStack.addLast(current)
                val prev = undoStack.removeLast()
                syncUndoFlags()
                prev
            } ?: return@launch
            runCatching {
                boardRepo.replaceBoardLayout(board.id, previous.placements, previous.connections)
            }.onSuccess {
                _events.emit("Deshecho")
            }.onFailure { err ->
                _events.emit("Error al deshacer: ${err.message}")
            }
        }
    }

    fun redo() {
        val board = uiState.value.activeBoard ?: return
        viewModelScope.launch {
            val next = historyMutex.withLock {
                if (redoStack.isEmpty()) return@withLock null
                val current = BoardLayoutSnapshot(
                    placements = boardRepo.getPlacementsOnce(board.id),
                    connections = boardRepo.getConnectionsOnce(board.id)
                )
                undoStack.addLast(current)
                val n = redoStack.removeLast()
                syncUndoFlags()
                n
            } ?: return@launch
            runCatching {
                boardRepo.replaceBoardLayout(board.id, next.placements, next.connections)
            }.onSuccess {
                _events.emit("Rehecho")
            }.onFailure { err ->
                _events.emit("Error al rehacer: ${err.message}")
            }
        }
    }

    private suspend fun pushUndoSnapshot(boardId: String) {
        historyMutex.withLock {
            val snapshot = BoardLayoutSnapshot(
                placements = boardRepo.getPlacementsOnce(boardId),
                connections = boardRepo.getConnectionsOnce(boardId)
            )
            if (undoStack.size >= 25) undoStack.removeFirst()
            undoStack.addLast(snapshot)
            redoStack.clear()
            syncUndoFlags()
        }
    }

    private fun syncUndoFlags() {
        undoFlagsFlow.value = undoStack.isNotEmpty() to redoStack.isNotEmpty()
    }
}
