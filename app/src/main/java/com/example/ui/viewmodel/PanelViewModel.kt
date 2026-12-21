package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BoardCircuitLinkEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CatalogComponentEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import com.example.data.repository.BoardRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.EarthingScheme
import com.example.domain.model.ElectricalTerminalCompatibility
import com.example.domain.model.PanelCircuitRow
import com.example.domain.model.PanelIntegrationValidator
import com.example.domain.model.PanelZone
import com.example.domain.model.TerminalAnchorCodec
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.ValidationRuleRecord
import com.example.domain.model.WireType
import com.example.engineering.BoardGeometryValidator
import com.example.engineering.BoardValidationSummary
import com.example.engineering.ElectricalCalculator
import com.example.engineering.ValidationRuleStatus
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
    val activeProjectRooms: List<RoomEntity> = emptyList(),
    val activeProjectPoints: List<ElectricalPointEntity> = emptyList(),
    val activeProjectConduits: List<ConduitEntity> = emptyList(),
    val circuitLinks: List<BoardCircuitLinkEntity> = emptyList(),
    val circuitRows: List<PanelCircuitRow> = emptyList(),
    val integrationRules: List<ValidationRuleRecord> = emptyList(),
    val earthingScheme: EarthingScheme = EarthingScheme.A_CONFIRMAR,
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
    private val conduitDao = db.conduitDao()
    private val linkDao = db.boardCircuitLinkDao()
    private val earthingSchemeFlow = MutableStateFlow(EarthingScheme.A_CONFIRMAR)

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

    private val activeProjectIntegrationFlow = activeBoardProjectIdFlow.flatMapLatest { projectId ->
        if (projectId.isNullOrBlank()) {
            flowOf(ProjectIntegrationData())
        } else {
            combine(
                electricalDao.observeCircuits(projectId),
                electricalDao.observeRooms(projectId),
                electricalDao.observePoints(projectId),
                conduitDao.observeConduitsByProject(projectId)
            ) { circuits, rooms, points, conduits ->
                ProjectIntegrationData(circuits, rooms, points, conduits)
            }
        }
    }

    private val circuitLinksFlow = activeBoardIdFlow.flatMapLatest { boardId ->
        if (boardId == null) flowOf(emptyList()) else linkDao.observeLinksByBoard(boardId)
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
            activeProjectIntegrationFlow
        ) { projects, boards, catalog, activeId, integration ->
            PanelCatalogBundle(projects, boards, catalog, activeId, integration)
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
        combine(
            showConnectionPointsFlow,
            circuitLinksFlow,
            earthingSchemeFlow
        ) { showPoints, links, scheme -> Triple(showPoints, links, scheme) }
    ) { catalogBundle, bundle, (showPoints, links, scheme) ->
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
        val integration = catalogBundle.integration
        val roomById = integration.rooms.associateBy { it.id }
        val placementById = bundle.placements.associateBy { it.id }
        val conduitById = integration.conduits.associateBy { it.id }
        val linkByCircuitId = links.associateBy { it.circuitId }
        val circuitRows = integration.circuits.map { circuit ->
            val linkedPoints = integration.points.filter { it.circuitId == circuit.id }
            val pointRoomNames = linkedPoints.mapNotNull { it.roomId?.let(roomById::get)?.name }.distinct()
            val primaryRoomName = circuit.roomId?.let(roomById::get)?.name
            val roomNames = (listOfNotNull(primaryRoomName) + pointRoomNames).distinct()
            val pointsPower = linkedPoints.sumOf { it.powerW * it.quantity }
            val effectivePower = if (circuit.powerW > 0.0) circuit.powerW else pointsPower
            val calcCurrent = ElectricalCalculator.estimateCurrentA(
                powerW = effectivePower,
                voltageV = circuit.voltageV,
                phases = circuit.phases,
                powerFactor = circuit.powerFactor
            )
            val link = linkByCircuitId[circuit.id]
            val prot = link?.protectionPlacementId?.let(placementById::get)
            val neu = link?.neutralPlacementId?.let(placementById::get)
            val pe = link?.pePlacementId?.let(placementById::get)
            val outputPlacement = link?.outputPlacementId?.let(placementById::get)
                ?: bundle.placements.firstOrNull { it.family == "SALIDA_CIRCUITO" && it.circuitId == circuit.id }
            val conduit = (link?.outputConduitId
                ?: outputPlacement?.id?.let { outId -> integration.conduits.firstOrNull { it.exitPlacementId == outId }?.id }
                ?: integration.conduits.firstOrNull { it.circuitId == circuit.id }?.id)
                ?.let(conduitById::get)
            val connCount = bundle.connections.count {
                it.circuitId == circuit.id ||
                    it.circuitCode.equals(circuit.code, ignoreCase = true) ||
                    (outputPlacement != null && (it.fromPlacementId == outputPlacement.id || it.toPlacementId == outputPlacement.id))
            }
            val outputConns = if (outputPlacement == null) emptyList() else {
                bundle.connections.filter { it.fromPlacementId == outputPlacement.id || it.toPlacementId == outputPlacement.id }
            }
            val hasL = outputConns.any { conn ->
                conn.wireType == WireType.FASE.name || conn.fromTerminalId == "in_l" || conn.toTerminalId == "in_l"
            }
            val hasN = outputConns.any { conn ->
                conn.wireType == WireType.NEUTRO.name || conn.fromTerminalId == "in_n" || conn.toTerminalId == "in_n"
            }
            val hasPe = outputConns.any { conn ->
                conn.wireType == WireType.PE.name || conn.fromTerminalId == "in_pe" || conn.toTerminalId == "in_pe"
            }
            val (status, note) = when {
                link == null -> ValidationRuleStatus.NO_VERIFICADO to "No incorporado al tablero"
                outputPlacement == null -> ValidationRuleStatus.ADVERTENCIA to "Sin salida gráfica en tablero"
                prot == null && !hasL -> ValidationRuleStatus.NO_CONFORME to "Sin protección / fase L conectada"
                !hasN || !hasPe -> ValidationRuleStatus.ADVERTENCIA to "Falta conectar ${if (!hasN) "N" else ""}${if (!hasN && !hasPe) " y " else ""}${if (!hasPe) "PE" else ""} en la salida"
                conduit == null -> ValidationRuleStatus.NO_VERIFICADO to "Sin canalización de salida"
                else -> ValidationRuleStatus.CONFORME to "Vinculado (salida L/N/PE y canalización)"
            }
            PanelCircuitRow(
                circuit = circuit,
                roomNames = roomNames,
                pointCount = linkedPoints.sumOf { it.quantity },
                linkedPointsPowerW = pointsPower,
                calculatedCurrentA = calcCurrent,
                link = link,
                protectionPlacement = prot,
                neutralPlacement = neu,
                pePlacement = pe,
                outputConduit = conduit,
                connectionCount = connCount,
                reviewStatus = status,
                statusNote = note,
                outputPlacement = outputPlacement,
                linkedPoints = linkedPoints,
                hasLConnection = hasL,
                hasNConnection = hasN,
                hasPeConnection = hasPe
            )
        }
        val integrationRules = PanelIntegrationValidator.evaluateBoardIntegration(
            board = activeBoard,
            placements = bundle.placements,
            connections = bundle.connections,
            circuits = integration.circuits,
            links = links,
            conduits = integration.conduits,
            rooms = integration.rooms,
            points = integration.points,
            earthingScheme = scheme
        )
        PanelUiState(
            projects = catalogBundle.projects,
            boards = boards,
            catalogDinItems = catalogBundle.catalogAll.filter { it.dinModules > 0 },
            catalogAllItems = catalogBundle.catalogAll,
            activeProjectCircuits = integration.circuits,
            activeProjectRooms = integration.rooms,
            activeProjectPoints = integration.points,
            activeProjectConduits = integration.conduits,
            circuitLinks = links,
            circuitRows = circuitRows,
            integrationRules = integrationRules,
            earthingScheme = scheme,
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

    private data class ProjectIntegrationData(
        val circuits: List<CircuitEntity> = emptyList(),
        val rooms: List<RoomEntity> = emptyList(),
        val points: List<ElectricalPointEntity> = emptyList(),
        val conduits: List<ConduitEntity> = emptyList()
    )

    private data class PanelCatalogBundle(
        val projects: List<ProjectEntity>,
        val boards: List<BoardEntity>,
        val catalogAll: List<CatalogComponentEntity>,
        val activeBoardId: String?,
        val integration: ProjectIntegrationData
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
            "SALIDA_CIRCUITO" -> "SAL"
            "BARRA" -> "BR"
            else -> "C"
        }
        val defaultZone = PanelZone.defaultForComponent(component.family, component.name)
        val defaultCapacity = if (defaultZone == PanelZone.DIST_NEUTRO || defaultZone == PanelZone.DIST_PE) 8 else 0
        val defaultTerminals = if (component.family == "BARRA" || component.family == "BORNERA") {
            TerminalAnchorDefaults.forBarOrTerminalBlock(
                family = component.family,
                label = component.name,
                poles = component.poles,
                moduleWidth = width,
                terminalCapacity = defaultCapacity
            )
        } else {
            TerminalAnchorDefaults.forFamily(component.family, component.poles, width)
        }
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
            terminalsJson = TerminalAnchorCodec.encode(defaultTerminals),
            zoneId = defaultZone.name,
            terminalCapacity = defaultCapacity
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

    fun updatePlacementDetails(
        placementId: String,
        newLabel: String,
        newNotes: String,
        zoneId: String? = null,
        terminalCapacity: Int? = null
    ) {
        val board = uiState.value.activeBoard ?: return
        val existing = uiState.value.placements.firstOrNull { it.id == placementId } ?: return
        val nextCap = terminalCapacity ?: existing.terminalCapacity
        val updatedTerminalsJson = if (terminalCapacity != null &&
            terminalCapacity != existing.terminalCapacity &&
            (existing.family == "BARRA" || existing.family == "BORNERA")
        ) {
            TerminalAnchorCodec.encode(
                TerminalAnchorDefaults.forBarOrTerminalBlock(
                    family = existing.family,
                    label = newLabel.trim().ifBlank { existing.label },
                    poles = existing.poles,
                    moduleWidth = existing.moduleWidth,
                    terminalCapacity = nextCap
                )
            )
        } else {
            existing.terminalsJson
        }
        viewModelScope.launch {
            runCatching {
                pushUndoSnapshot(board.id)
                boardRepo.upsertPlacement(
                    existing.copy(
                        label = newLabel.trim().ifBlank { existing.label },
                        notes = newNotes.trim(),
                        zoneId = zoneId ?: existing.zoneId,
                        terminalCapacity = nextCap,
                        terminalsJson = updatedTerminalsJson
                    )
                )
            }.onSuccess {
                _events.emit("Componente actualizado")
            }
        }
    }

    fun setEarthingScheme(scheme: EarthingScheme) {
        earthingSchemeFlow.value = scheme
    }

    /**
     * Incorpora un circuito existente del proyecto al tablero sin duplicarlo y crea su
     * componente gráfico interactivo «SALIDA DE CIRCUITO» (con bornes L, N y PE separados).
     */
    fun incorporateCircuitToBoard(
        circuit: CircuitEntity,
        protectionPlacementId: String? = null,
        neutralPlacementId: String? = null,
        pePlacementId: String? = null,
        outputConduitId: String? = null
    ) {
        val board = uiState.value.activeBoard ?: return
        viewModelScope.launch {
            val placements = boardRepo.getPlacementsOnce(board.id)
            val existingLink = linkDao.getLinkOnce(board.id, circuit.id)
            val existingOutput = existingLink?.outputPlacementId?.let { id -> placements.firstOrNull { it.id == id } }
                ?: placements.firstOrNull { it.family == "SALIDA_CIRCUITO" && it.circuitId == circuit.id }

            // Already incorporated with its physical output on canvas -> focus without duplicating
            if (existingLink != null && existingOutput != null) {
                selectedPlacementIdsFlow.value = setOf(existingOutput.id)
                _events.emit("El circuito ${circuit.code} ya está en el tablero (${existingOutput.label}).")
                return@launch
            }

            // Create physical SALIDA_CIRCUITO placement (preferring bottom row for exits)
            val outputWidth = 2
            val freeSlot = findPreferredExitSlot(board, placements, outputWidth)
            val outputPlacement = if (existingOutput != null) {
                existingOutput
            } else if (freeSlot != null) {
                val roomName = circuit.roomId?.let { rid ->
                    uiState.value.activeProjectRooms.firstOrNull { it.id == rid }?.name
                }
                val descLabel = if (!roomName.isNullOrBlank()) "$roomName · ${circuit.name}" else circuit.name
                val anchors = TerminalAnchorDefaults.forFamily("SALIDA_CIRCUITO", poles = 3, moduleWidth = outputWidth)
                val secVal = if (circuit.sectionMm2 > 0.0) "${circuit.sectionMm2} mm²" else ""
                val created = BoardPlacementEntity(
                    id = UUID.randomUUID().toString(),
                    boardId = board.id,
                    componentId = "gen_salida_circuito",
                    label = "SAL ${circuit.code}",
                    family = "SALIDA_CIRCUITO",
                    manufacturer = "Salida del proyecto",
                    model = descLabel,
                    rowIndex = freeSlot.first,
                    startModule = freeSlot.second,
                    moduleWidth = outputWidth,
                    poles = 3,
                    ratedCurrentA = 0.0,
                    curveType = secVal,
                    isGeneric = true,
                    notes = "Salida física vinculada al circuito ${circuit.code} — ${circuit.name}",
                    terminalsJson = TerminalAnchorCodec.encode(anchors),
                    zoneId = PanelZone.SALIDAS_CANALIZACION.name,
                    circuitId = circuit.id
                )
                pushUndoSnapshot(board.id)
                boardRepo.upsertPlacement(created)
                created
            } else {
                null
            }

            if (outputPlacement == null) {
                _events.emit("Sin espacio libre (2 mód.) en el gabinete para crear la salida gráfica de ${circuit.code}. Ampliá filas o módulos.")
                return@launch
            }

            if (existingLink != null) {
                runCatching {
                    linkDao.upsertLink(existingLink.copy(outputPlacementId = outputPlacement.id))
                }.onSuccess {
                    selectedPlacementIdsFlow.value = setOf(outputPlacement.id)
                    _events.emit("Salida gráfica ${outputPlacement.label} creada y vinculada al circuito ${circuit.code}.")
                }.onFailure { err ->
                    _events.emit("Error al vincular salida gráfica: ${err.message}")
                }
                return@launch
            }

            val defaultProt = protectionPlacementId ?: placements.firstOrNull {
                it.circuitId == circuit.id && it.family == "TERMOMAGNETICO"
            }?.id
            val defaultNeu = neutralPlacementId ?: placements.firstOrNull {
                ElectricalTerminalCompatibility.isNeutralPlacement(it)
            }?.id
            val defaultPe = pePlacementId ?: placements.firstOrNull {
                ElectricalTerminalCompatibility.isPePlacement(it)
            }?.id
            val defaultConduit = outputConduitId ?: uiState.value.activeProjectConduits
                .firstOrNull { it.circuitId == circuit.id }?.id
            val secText = if (circuit.sectionMm2 > 0.0) "${circuit.sectionMm2} mm²" else ""
            val link = BoardCircuitLinkEntity(
                id = UUID.randomUUID().toString(),
                boardId = board.id,
                circuitId = circuit.id,
                protectionPlacementId = defaultProt,
                neutralPlacementId = defaultNeu,
                pePlacementId = defaultPe,
                outputConduitId = defaultConduit,
                outputTerminalLabel = "SALIDA ${circuit.code}",
                phaseSectionMm2 = secText,
                neutralSectionMm2 = secText,
                peSectionMm2 = secText,
                outputPlacementId = outputPlacement.id
            )
            runCatching { linkDao.insertLinkIfAbsent(link) }
                .onSuccess { inserted ->
                    selectedPlacementIdsFlow.value = setOf(outputPlacement.id)
                    if (inserted == -1L) {
                        _events.emit("El circuito ${circuit.code} ya estaba vinculado al tablero.")
                    } else {
                        _events.emit("Salida ${outputPlacement.label} agregada al tablero. Conectá L, N y PE.")
                    }
                }
                .onFailure { err ->
                    _events.emit("Error al incorporar circuito: ${err.message}")
                }
        }
    }

    private fun findPreferredExitSlot(
        board: BoardEntity,
        placements: List<BoardPlacementEntity>,
        width: Int
    ): Pair<Int, Int>? {
        val bottomRow = (board.rows - 1).coerceAtLeast(0)
        for (start in 0..(board.modulesPerRow - width)) {
            val occupied = placements.any { p ->
                p.rowIndex == bottomRow && start < p.startModule + p.moduleWidth && start + width > p.startModule
            }
            if (!occupied) return bottomRow to start
        }
        return BoardGeometryValidator.findFirstFreeSlot(board, placements, width)
    }

    fun updateCircuitLink(link: BoardCircuitLinkEntity) {
        viewModelScope.launch {
            runCatching { linkDao.upsertLink(link) }
                .onSuccess { _events.emit("Salida del circuito actualizada") }
                .onFailure { err -> _events.emit("Error al actualizar salida: ${err.message}") }
        }
    }

    fun removeCircuitLink(linkId: String) {
        viewModelScope.launch {
            runCatching { linkDao.deleteLink(linkId) }
                .onSuccess { _events.emit("Vínculo retirado del tablero (el circuito del proyecto se conserva)") }
                .onFailure { err -> _events.emit("Error al desvincular circuito: ${err.message}") }
        }
    }

    fun saveConduit(conduit: ConduitEntity) {
        val clean = conduit.copy(name = conduit.name.trim())
        val board = uiState.value.activeBoard
        viewModelScope.launch {
            runCatching {
                conduitDao.upsertConduit(clean)
                if (board != null && !clean.circuitId.isNullOrBlank()) {
                    val link = linkDao.getLinkOnce(board.id, clean.circuitId)
                    if (link != null && link.outputConduitId != clean.id) {
                        linkDao.upsertLink(link.copy(outputConduitId = clean.id))
                    }
                }
            }.onSuccess { _events.emit("Canalización guardada: ${clean.name}") }
                .onFailure { err -> _events.emit("Error al guardar canalización: ${err.message}") }
        }
    }

    fun deleteConduit(conduitId: String) {
        viewModelScope.launch {
            runCatching { conduitDao.deleteConduit(conduitId) }
                .onSuccess { _events.emit("Canalización eliminada") }
                .onFailure { err -> _events.emit("Error al eliminar canalización: ${err.message}") }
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
                val links = linkDao.getLinksByBoardOnce(board.id)
                links.filter { it.outputPlacementId in ids }.forEach { link ->
                    linkDao.upsertLink(link.copy(outputPlacementId = null))
                }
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
        circuitCode: String = "",
        circuitId: String? = null,
        insulationType: String = "",
        conductorMaterial: String = "Cobre",
        conductorCount: Int = 1,
        lengthM: Double = 0.0,
        ambientTempC: Double = 40.0,
        installMethod: String = ""
    ) {
        val board = uiState.value.activeBoard ?: return
        if (fromId == toId) {
            viewModelScope.launch { _events.emit("Origen y destino deben ser diferentes.") }
            return
        }
        val fromP = uiState.value.placements.firstOrNull { it.id == fromId }
        val toP = uiState.value.placements.firstOrNull { it.id == toId }
        if (fromP != null && toP != null) {
            val fromA = TerminalAnchorDefaults.resolveAnchor(fromP, fromTerminalId, terminalFrom, true)
            val toA = TerminalAnchorDefaults.resolveAnchor(toP, toTerminalId, terminalTo, false)
            val check = ElectricalTerminalCompatibility.validateConnection(
                wireType = wireType,
                fromAnchor = fromA,
                toAnchor = toA,
                fromPlacement = fromP,
                toPlacement = toP,
                earthingScheme = earthingSchemeFlow.value
            )
            if (check.isBlocked) {
                viewModelScope.launch { _events.emit("Bloqueado: ${check.title}. ${check.reason}") }
                return
            }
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
            circuitCode = circuitCode.trim(),
            circuitId = circuitId,
            insulationType = insulationType.trim(),
            conductorMaterial = conductorMaterial.trim().ifBlank { "Cobre" },
            conductorCount = conductorCount.coerceAtLeast(1),
            lengthM = lengthM.coerceAtLeast(0.0),
            ambientTempC = ambientTempC,
            installMethod = installMethod.trim()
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
        val fromP = uiState.value.placements.firstOrNull { it.id == updated.fromPlacementId }
        val toP = uiState.value.placements.firstOrNull { it.id == updated.toPlacementId }
        if (fromP != null && toP != null) {
            val fromA = TerminalAnchorDefaults.resolveAnchor(fromP, updated.fromTerminalId, updated.terminalFrom, true)
            val toA = TerminalAnchorDefaults.resolveAnchor(toP, updated.toTerminalId, updated.terminalTo, false)
            val check = ElectricalTerminalCompatibility.validateConnection(
                wireType = WireType.fromName(updated.wireType),
                fromAnchor = fromA,
                toAnchor = toA,
                fromPlacement = fromP,
                toPlacement = toP,
                earthingScheme = earthingSchemeFlow.value
            )
            if (check.isBlocked) {
                viewModelScope.launch { _events.emit("Bloqueado: ${check.title}. ${check.reason}") }
                return
            }
        }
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
