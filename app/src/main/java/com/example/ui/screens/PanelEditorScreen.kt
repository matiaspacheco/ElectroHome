package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BoardCircuitLinkEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CatalogComponentEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.domain.model.EarthingScheme
import com.example.domain.model.PanelCircuitRow
import com.example.domain.model.TerminalAnchor
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.TerminalDirection
import com.example.domain.model.WireType
import com.example.engineering.ValidationRuleStatus
import com.example.ui.components.TechnicalComponentIllustration
import com.example.ui.theme.AutomationTurquoise
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.viewmodel.PanelUiState
import java.util.Locale

private enum class PanelViewMode(val label: String) {
    TABLERO("Tablero"),
    INSTALACION("Instalación"),
    UNIFILAR("Unifilar")
}

@Composable
fun PanelEditorScreen(
    state: PanelUiState,
    onCreateProject: () -> Unit,
    onSelectBoard: (String) -> Unit,
    onSaveBoard: (BoardEntity) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onAddCatalogComponent: (CatalogComponentEntity) -> Unit,
    onSelectPlacement: (String?, Boolean) -> Unit,
    onMovePlacement: (String, Int, Int) -> Unit,
    onRotateSelected: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onUpdatePlacementDetails: (String, String, String, String?, Int?) -> Unit,
    onDeleteSelected: () -> Unit,
    onAlignRowLeft: () -> Unit,
    onDistributeRow: () -> Unit,
    onStartConnect: (String?) -> Unit,
    onAddConnection: (
        fromId: String,
        toId: String,
        wireType: WireType,
        section: String,
        termFrom: String,
        termTo: String,
        label: String,
        fromTerminalId: String,
        toTerminalId: String,
        circuitCode: String,
        circuitId: String?,
        insulationType: String,
        conductorMaterial: String,
        conductorCount: Int,
        lengthM: Double,
        ambientTempC: Double,
        installMethod: String
    ) -> Unit,
    onUpdateConnection: (BoardConnectionEntity) -> Unit,
    onDeleteConnection: (String) -> Unit,
    onToggleShowConnectionPoints: (Boolean) -> Unit,
    onUpdateTerminalAnchor: (placementId: String, terminalId: String, normX: Float, normY: Float) -> Unit,
    onResetTerminalAnchor: (placementId: String, terminalId: String) -> Unit,
    onResetAllTerminalAnchors: (placementId: String) -> Unit,
    onNotifyTerminalsSaved: (label: String) -> Unit,
    onIncorporateCircuit: (CircuitEntity) -> Unit = {},
    onUpdateCircuitLink: (BoardCircuitLinkEntity) -> Unit = {},
    onRemoveCircuitLink: (String) -> Unit = {},
    onSaveConduit: (ConduitEntity) -> Unit = {},
    onDeleteConduit: (String) -> Unit = {},
    onSetEarthingScheme: (EarthingScheme) -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    var boardMenuExpanded by remember { mutableStateOf(false) }
    var showBoardConfig by remember { mutableStateOf(false) }
    var editingExistingBoard by remember { mutableStateOf<BoardEntity?>(null) }
    var showCatalogPicker by remember { mutableStateOf(false) }
    var showConnectionsList by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showEditPlacement by remember { mutableStateOf<BoardPlacementEntity?>(null) }
    var previewPlacement by remember { mutableStateOf<BoardPlacementEntity?>(null) }
    var showDeleteBoardConfirm by remember { mutableStateOf(false) }
    var showDeletePlacementConfirm by remember { mutableStateOf(false) }
    var pendingConnectionPair by remember { mutableStateOf<Pair<BoardPlacementEntity, BoardPlacementEntity>?>(null) }
    var editingConnection by remember { mutableStateOf<BoardConnectionEntity?>(null) }
    var viewMode by remember { mutableStateOf(PanelViewMode.TABLERO) }
    var showProjectCircuits by remember { mutableStateOf(false) }
    var editingCircuitLinkRow by remember { mutableStateOf<PanelCircuitRow?>(null) }
    var showConduitEditor by remember { mutableStateOf(false) }
    var editingConduit by remember { mutableStateOf<ConduitEntity?>(null) }
    var conduitDefaultCircuitId by remember { mutableStateOf<String?>(null) }
    var conduitDefaultExitId by remember { mutableStateOf<String?>(null) }
    var conduitDefaultDestRoomId by remember { mutableStateOf<String?>(null) }
    var highlightedCircuitId by remember { mutableStateOf<String?>(null) }
    var showIntegrationValidation by remember { mutableStateOf(false) }

    var moveModeActive by remember { mutableStateOf(true) }
    var terminalEditMode by remember { mutableStateOf(false) }
    var selectedTerminalId by remember { mutableStateOf<String?>(null) }
    var scale by remember { mutableFloatStateOf(0.86f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val activeBoard = state.activeBoard
    val validation = state.validation
    val selected = state.primarySelectedPlacement
    val connectModeActive = state.connectSourceId != null

    val selectedTerminals = remember(selected) {
        selected?.let { TerminalAnchorDefaults.resolveForPlacement(it) }.orEmpty()
    }

    LaunchedEffect(selected?.id) {
        if (selected == null) {
            terminalEditMode = false
            selectedTerminalId = null
        } else if (selectedTerminalId == null || selectedTerminals.none { it.id == selectedTerminalId }) {
            selectedTerminalId = selectedTerminals.firstOrNull()?.id
        }
    }

    val activeTerminal = remember(selectedTerminals, selectedTerminalId) {
        selectedTerminals.firstOrNull { it.id == selectedTerminalId } ?: selectedTerminals.firstOrNull()
    }

    val selectedConnectionsCount = remember(selected?.id, state.connections) {
        if (selected == null) 0
        else state.connections.count { it.fromPlacementId == selected.id || it.toPlacementId == selected.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar
        Surface(
            color = extra.headerStart,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clickable(enabled = state.boards.isNotEmpty()) { boardMenuExpanded = true }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = activeBoard?.name ?: "Diseñador de Tablero",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeBoard != null) {
                                Text(
                                    text = "${activeBoard.rows}×${activeBoard.modulesPerRow} mód. · ${activeBoard.ipRating}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = boardMenuExpanded,
                        onDismissRequest = { boardMenuExpanded = false }
                    ) {
                        state.boards.forEach { b ->
                            DropdownMenuItem(
                                text = { Text("${b.name} (${b.rows}×${b.modulesPerRow}M)") },
                                onClick = {
                                    boardMenuExpanded = false
                                    onSelectBoard(b.id)
                                    panOffset = Offset.Zero
                                    terminalEditMode = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("+ Nuevo tablero / gabinete") },
                            onClick = {
                                boardMenuExpanded = false
                                editingExistingBoard = null
                                showBoardConfig = true
                            }
                        )
                        if (activeBoard != null) {
                            DropdownMenuItem(
                                text = { Text("Eliminar tablero actual", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    boardMenuExpanded = false
                                    showDeleteBoardConfirm = true
                                }
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onToggleShowConnectionPoints(!state.showConnectionPoints) },
                    enabled = activeBoard != null,
                    modifier = Modifier.testTag("panel_toggle_points_button")
                ) {
                    Icon(
                        imageVector = if (state.showConnectionPoints) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (state.showConnectionPoints) "Ocultar puntos de conexión" else "Mostrar puntos de conexión",
                        tint = if (state.showConnectionPoints) ElectricCyan else Color.White.copy(alpha = 0.6f)
                    )
                }
                IconButton(onClick = { showGuideDialog = true }, modifier = Modifier.testTag("panel_guide_button")) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Guía rápida", tint = Color.White)
                }
                IconButton(onClick = onUndo, enabled = state.canUndo) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Deshacer",
                        tint = if (state.canUndo) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = onRedo, enabled = state.canRedo) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Rehacer",
                        tint = if (state.canRedo) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = { showConnectionsList = true }, enabled = activeBoard != null) {
                    Icon(
                        Icons.Rounded.Cable,
                        contentDescription = "Ver conexiones",
                        tint = if (activeBoard != null) AutomationTurquoise else Color.White.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = {
                        editingExistingBoard = activeBoard
                        showBoardConfig = true
                    },
                    enabled = state.projects.isNotEmpty()
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Configurar gabinete", tint = Color.White)
                }
            }
        }

        // Empty States
        if (state.projects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, tint = extra.panelAccent, modifier = Modifier.size(56.dp))
                    Text("Primero creá un proyecto", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Cada tablero eléctrico se guarda vinculado a un proyecto en SQLite.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onCreateProject) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Crear proyecto")
                    }
                }
            }
            return
        }

        if (activeBoard == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, tint = extra.panelAccent, modifier = Modifier.size(56.dp))
                    Text("Creá tu primer tablero eléctrico", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Configurá filas, módulos DIN y grado IP para empezar a colocar protecciones y conexiones.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            editingExistingBoard = null
                            showBoardConfig = true
                        },
                        modifier = Modifier.testTag("panel_create_board_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Crear Gabinete DIN")
                    }
                }
            }
        } else {
            // Unified 3-View Switcher (Tablero / Instalación / Unifilar) + Circuitos & Validaciones shortcuts
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(PanelViewMode.entries) { mode ->
                        FilterChip(
                            selected = viewMode == mode,
                            onClick = { viewMode = mode },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.testTag("panel_view_${mode.name.lowercase()}")
                        )
                    }
                    item {
                        val pendingCount = state.circuitRows.count { !it.isIncorporated }
                        FilterChip(
                            selected = false,
                            onClick = { showProjectCircuits = true },
                            label = {
                                Text(
                                    if (pendingCount > 0) "Circuitos (${state.circuitRows.size} · $pendingCount pend.)"
                                    else "Circuitos (${state.circuitRows.size})",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("panel_project_circuits_button")
                        )
                    }
                    item {
                        val blockedCount = state.integrationRules.count { it.status == ValidationRuleStatus.NO_CONFORME }
                        FilterChip(
                            selected = blockedCount > 0,
                            onClick = { showIntegrationValidation = true },
                            label = {
                                Text(
                                    if (blockedCount > 0) "Validaciones ($blockedCount err.)" else "Validaciones",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("panel_validation_button")
                        )
                    }
                }
            }

            if (viewMode == PanelViewMode.INSTALACION) {
                InstallationOverviewPanel(
                    board = activeBoard,
                    circuitRows = state.circuitRows,
                    conduits = state.activeProjectConduits,
                    rooms = state.activeProjectRooms,
                    points = state.activeProjectPoints,
                    onAddConduit = {
                        editingConduit = null
                        showConduitEditor = true
                    },
                    onEditConduit = { c ->
                        editingConduit = c
                        showConduitEditor = true
                    },
                    onDeleteConduit = onDeleteConduit,
                    onOpenCircuits = { showProjectCircuits = true },
                    modifier = Modifier.weight(1f)
                )
            } else if (viewMode == PanelViewMode.UNIFILAR) {
                UnifilarDiagramCanvas(
                    board = activeBoard,
                    placements = state.placements,
                    circuitRows = state.circuitRows,
                    earthingScheme = state.earthingScheme,
                    modifier = Modifier.weight(1f)
                )
            } else {
            // Contextual Mode / Validation Banner
            if (validation != null) {
                val bgColor = when {
                    validation.hasCriticalErrors -> extra.errorBg
                    terminalEditMode -> extra.automationBg
                    connectModeActive -> extra.automationBg
                    validation.warnings.isNotEmpty() -> extra.warningBg
                    else -> MaterialTheme.colorScheme.surface
                }
                Surface(color = bgColor, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (validation.hasCriticalErrors || validation.warnings.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (validation.hasCriticalErrors) MaterialTheme.colorScheme.error else extra.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = when {
                                    terminalEditMode -> "Modo bornes: arrastrá cada punto de forma independiente"
                                    connectModeActive -> "Modo conectar: tocá el componente DESTINO"
                                    validation.hasCriticalErrors -> validation.warnings.first()
                                    else -> "Ocupación: ${validation.totalUsed}/${validation.totalCapacity} mód. (${validation.occupancyPercent}%) · ${state.connections.size} conex."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        when {
                            terminalEditMode -> TextButton(onClick = { terminalEditMode = false }) { Text("Listo") }
                            connectModeActive -> TextButton(onClick = { onStartConnect(null) }) { Text("Cancelar") }
                            else -> Text(
                                text = "${validation.totalFree} libres",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extra.success
                            )
                        }
                    }
                }
            }

            // Main Interactive 2-Layer Canvas + Floating Controls + Legend
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                PanelCanvas(
                    board = activeBoard,
                    placements = state.placements,
                    connections = state.connections,
                    validation = validation,
                    selectedIds = state.selectedPlacementIds,
                    selectedConnectionId = editingConnection?.id,
                    selectedTerminalId = selectedTerminalId,
                    connectSourceId = state.connectSourceId,
                    moveModeActive = moveModeActive && !connectModeActive && !terminalEditMode,
                    terminalEditMode = terminalEditMode,
                    showConnectionPoints = state.showConnectionPoints,
                    scale = scale,
                    panOffset = panOffset,
                    onPanChange = { panOffset = it },
                    onPlacementTap = { tapped ->
                        val sourceId = state.connectSourceId
                        if (sourceId != null && sourceId != tapped.id) {
                            val src = state.placements.firstOrNull { it.id == sourceId }
                            if (src != null) pendingConnectionPair = src to tapped
                        } else {
                            if (selected?.id != tapped.id) {
                                terminalEditMode = false
                            }
                            onSelectPlacement(tapped.id, false)
                        }
                    },
                    onConnectionTap = { conn ->
                        editingConnection = conn
                    },
                    onTerminalTap = { _, terminal ->
                        selectedTerminalId = terminal.id
                    },
                    onEmptyTap = {
                        if (connectModeActive) onStartConnect(null)
                        else if (terminalEditMode) terminalEditMode = false
                        else {
                            highlightedCircuitId = null
                            onSelectPlacement(null, false)
                        }
                    },
                    onPlacementDragMove = { id, row, mod -> onMovePlacement(id, row, mod) },
                    onTerminalDragCommit = { placeId, termId, nx, ny ->
                        selectedTerminalId = termId
                        onUpdateTerminalAnchor(placeId, termId, nx, ny)
                    },
                    circuitRows = state.circuitRows,
                    conduits = state.activeProjectConduits,
                    rooms = state.activeProjectRooms,
                    highlightedCircuitId = highlightedCircuitId,
                    onExternalConduitTap = { exitPlacement, existingConduit ->
                        editingConduit = existingConduit
                        conduitDefaultCircuitId = exitPlacement.circuitId
                        conduitDefaultExitId = exitPlacement.id
                        conduitDefaultDestRoomId = state.circuitRows
                            .firstOrNull { it.outputPlacement?.id == exitPlacement.id }
                            ?.circuit?.roomId
                        showConduitEditor = true
                    }
                )

                // Compact top-left legend pill for beginners
                if (state.showConnectionPoints) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(Color(TerminalDirection.ENTRADA.badgeHex), "Ent.")
                            LegendDot(Color(TerminalDirection.SALIDA.badgeHex), "Sal.")
                            LegendDot(Color(TerminalDirection.NEUTRO.badgeHex), "N")
                            LegendDot(Color(TerminalDirection.TIERRA.badgeHex), "PE")
                        }
                    }
                }

                // Floating Right Toolbar
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FloatingRoundControl(Icons.Rounded.Add, "Acercar") {
                        scale = (scale + 0.16f).coerceAtMost(2.4f)
                    }
                    FloatingRoundControl(Icons.Rounded.Remove, "Alejar") {
                        scale = (scale - 0.16f).coerceAtLeast(0.45f)
                    }
                    FloatingRoundControl(Icons.Rounded.CenterFocusStrong, "Centrar vista") {
                        scale = 0.86f
                        panOffset = Offset.Zero
                    }
                    FloatingRoundControl(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Alinear fila a la izquierda") {
                        onAlignRowLeft()
                    }
                    FloatingRoundControl(Icons.Rounded.SpaceBar, "Distribuir fila") {
                        onDistributeRow()
                    }
                }
            }

            // Selected Component Detail Card + Independent Terminal Anchor Editor
            if (selected != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (terminalEditMode) AutomationTurquoise else extra.subtleBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TechnicalComponentIllustration(
                                family = selected.family,
                                poles = selected.poles,
                                moduleWidth = selected.moduleWidth,
                                isGeneric = selected.isGeneric,
                                modifier = Modifier
                                    .size(width = 44.dp, height = 48.dp)
                                    .clickable { previewPlacement = selected }
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showEditPlacement = selected }
                            ) {
                                Text(
                                    text = "${selected.label} · ${selected.model}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "F${selected.rowIndex + 1} · M${selected.startModule + 1}-${selected.startModule + selected.moduleWidth} · ${selected.poles}P · ${
                                        if (selectedConnectionsCount == 0) "Sin conex." else "$selectedConnectionsCount conex."
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedConnectionsCount == 0) extra.warning else extra.success
                                )
                            }
                            IconButton(onClick = { previewPlacement = selected }) {
                                Icon(Icons.Rounded.Info, contentDescription = "Información del componente", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { showEditPlacement = selected }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar componente", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onRotateSelected) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = "Girar 180°", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onDuplicateSelected) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicar", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Dedicated interactive properties strip when a SALIDA_CIRCUITO placement is selected
                        if (selected.family == "SALIDA_CIRCUITO" && !terminalEditMode) {
                            val outRow = state.circuitRows.firstOrNull {
                                it.outputPlacement?.id == selected.id || it.circuit.id == selected.circuitId
                            }
                            if (outRow != null) {
                                Surface(
                                    color = extra.automationBg.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${outRow.circuit.code} — ${outRow.circuit.name} (${outRow.circuit.circuitType})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Amb.: ${outRow.roomNames.joinToString(", ").ifBlank { "Sin asignar" }} · " +
                                                "L:${if (outRow.hasLConnection) "OK" else "pend."} · " +
                                                "N:${if (outRow.hasNConnection) "OK" else "pend."} · " +
                                                "PE:${if (outRow.hasPeConnection) "OK" else "pend."}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Puntos: ${
                                                if (outRow.linkedPoints.isEmpty()) "0"
                                                else outRow.linkedPoints.joinToString(", ") { it.name }
                                            } · Cañ.: ${outRow.outputConduit?.name ?: "Sin canalización"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    highlightedCircuitId = if (highlightedCircuitId == outRow.circuit.id) null else outRow.circuit.id
                                                },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    if (highlightedCircuitId == outRow.circuit.id) "Quitar ruta" else "Ver ruta",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    editingConduit = outRow.outputConduit
                                                    conduitDefaultCircuitId = outRow.circuit.id
                                                    conduitDefaultExitId = selected.id
                                                    conduitDefaultDestRoomId = outRow.circuit.roomId
                                                    showConduitEditor = true
                                                },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text("Canalización", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { editingCircuitLinkRow = outRow },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text("Configurar", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (terminalEditMode) {
                            // Independent Anchor Editor Strip
                            Text(
                                text = "Puntos de conexión (${selectedTerminals.size}) — tocá uno o arrastralo en el tablero:",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.automationAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(selectedTerminals, key = { it.id }) { term ->
                                    val dirColor = Color(TerminalDirection.fromName(term.direction).badgeHex)
                                    FilterChip(
                                        selected = activeTerminal?.id == term.id,
                                        onClick = { selectedTerminalId = term.id },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(dirColor, CircleShape)
                                            )
                                        },
                                        label = { Text(term.name, maxLines = 1) }
                                    )
                                }
                            }
                            if (activeTerminal != null) {
                                Text(
                                    text = "${activeTerminal.name} · X=${fmtCoord(activeTerminal.normX)} · Y=${fmtCoord(activeTerminal.normY)} (coordenadas normalizadas 0–1)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        activeTerminal?.let { onResetTerminalAnchor(selected.id, it.id) }
                                    },
                                    enabled = activeTerminal != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Restab. punto", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onResetAllTerminalAnchors(selected.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Restab. todos", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = {
                                        onNotifyTerminalsSaved(selected.label)
                                        terminalEditMode = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("panel_save_terminals_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Guardar", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else {
                            // Precision DIN rail nudge buttons + Enter terminal anchor edit mode
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onMovePlacement(selected.id, selected.rowIndex, selected.startModule - 1) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Izquierda", modifier = Modifier.size(16.dp)) }
                                OutlinedButton(
                                    onClick = { onMovePlacement(selected.id, selected.rowIndex, selected.startModule + 1) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Derecha", modifier = Modifier.size(16.dp)) }
                                OutlinedButton(
                                    onClick = { onMovePlacement(selected.id, selected.rowIndex - 1, selected.startModule) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Fila arriba", modifier = Modifier.size(16.dp)) }
                                OutlinedButton(
                                    onClick = { onMovePlacement(selected.id, selected.rowIndex + 1, selected.startModule) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Fila abajo", modifier = Modifier.size(16.dp)) }
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onStartConnect(null)
                                        if (!state.showConnectionPoints) onToggleShowConnectionPoints(true)
                                        terminalEditMode = true
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Adjust, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Bornes", maxLines = 1) },
                                    modifier = Modifier.testTag("panel_edit_terminals_button")
                                )
                            }
                        }
                    }
                }
            }

            // Bottom 4-Action Toolbar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BottomActionItem(
                        label = "Agregar",
                        icon = Icons.Rounded.Add,
                        active = false,
                        onClick = { showCatalogPicker = true },
                        modifier = Modifier.testTag("panel_add_button")
                    )
                    BottomActionItem(
                        label = "Conectar",
                        icon = Icons.Rounded.Link,
                        active = connectModeActive,
                        onClick = {
                            terminalEditMode = false
                            if (connectModeActive) onStartConnect(null)
                            else if (selected != null) onStartConnect(selected.id)
                            else showConnectionsList = true
                        },
                        modifier = Modifier.testTag("panel_connect_button")
                    )
                    BottomActionItem(
                        label = "Mover",
                        icon = Icons.Rounded.OpenWith,
                        active = moveModeActive && !connectModeActive && !terminalEditMode,
                        onClick = {
                            onStartConnect(null)
                            terminalEditMode = false
                            moveModeActive = !moveModeActive
                        },
                        modifier = Modifier.testTag("panel_move_button")
                    )
                    BottomActionItem(
                        label = "Eliminar",
                        icon = Icons.Rounded.Delete,
                        active = false,
                        enabled = selected != null,
                        onClick = {
                            if (selectedConnectionsCount > 0) showDeletePlacementConfirm = true
                            else onDeleteSelected()
                        },
                        tint = if (selected != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.testTag("panel_delete_button")
                    )
                }
            }
            } // end Tablero viewMode
        }
    }

    if (showBoardConfig) {
        BoardConfigDialog(
            existing = editingExistingBoard,
            projects = state.projects,
            onDismiss = { showBoardConfig = false },
            onSave = {
                onSaveBoard(it)
                showBoardConfig = false
            }
        )
    }

    if (showCatalogPicker) {
        VisualCatalogPickerDialog(
            items = state.catalogAllItems.ifEmpty { state.catalogDinItems },
            onDismiss = { showCatalogPicker = false },
            onAddToBoard = { item ->
                onAddCatalogComponent(item)
                showCatalogPicker = false
            }
        )
    }

    if (previewPlacement != null) {
        val target = previewPlacement!!
        val catalogItem = remember(target, state.catalogAllItems) {
            state.catalogAllItems.firstOrNull { it.id == target.componentId } ?: CatalogComponentEntity(
                id = target.componentId,
                family = target.family,
                name = target.model.ifBlank { target.label },
                manufacturer = target.manufacturer,
                poles = target.poles,
                ratedCurrentA = target.ratedCurrentA,
                curveType = target.curveType,
                differentialMa = target.differentialMa,
                breakingCapacityKa = target.breakingCapacityKa,
                dinModules = target.moduleWidth,
                isGeneric = target.isGeneric
            )
        }
        ComponentPreviewDialog(
            item = catalogItem,
            customTerminals = TerminalAnchorDefaults.resolveForPlacement(target),
            canAddToBoard = false,
            onDismiss = { previewPlacement = null },
            onAddToBoard = { previewPlacement = null }
        )
    }

    if (pendingConnectionPair != null) {
        val (from, to) = pendingConnectionPair!!
        NewConnectionDialog(
            from = from,
            to = to,
            circuits = state.activeProjectCircuits,
            earthingScheme = state.earthingScheme,
            onDismiss = { pendingConnectionPair = null },
            onConfirm = { wire, section, tf, tt, lbl, fromTermId, toTermId, circuitCode, circuitId, insul, mat, count, len, temp, method ->
                onAddConnection(from.id, to.id, wire, section, tf, tt, lbl, fromTermId, toTermId, circuitCode, circuitId, insul, mat, count, len, temp, method)
                pendingConnectionPair = null
            }
        )
    }

    if (editingConnection != null) {
        val conn = editingConnection!!
        val from = state.placements.firstOrNull { it.id == conn.fromPlacementId }
        val to = state.placements.firstOrNull { it.id == conn.toPlacementId }
        if (from != null && to != null) {
            EditConnectionDialog(
                connection = conn,
                from = from,
                to = to,
                circuits = state.activeProjectCircuits,
                earthingScheme = state.earthingScheme,
                onDismiss = { editingConnection = null },
                onDelete = {
                    onDeleteConnection(conn.id)
                    editingConnection = null
                },
                onSave = { updated ->
                    onUpdateConnection(updated)
                    editingConnection = null
                }
            )
        } else {
            editingConnection = null
        }
    }

    if (showConnectionsList) {
        ConnectionsListDialog(
            connections = state.connections,
            placements = state.placements,
            onDismiss = { showConnectionsList = false },
            onEditConnection = { conn ->
                showConnectionsList = false
                editingConnection = conn
            },
            onDeleteConnection = onDeleteConnection
        )
    }

    if (showEditPlacement != null) {
        val target = showEditPlacement!!
        EditPlacementDialog(
            placement = target,
            onDismiss = { showEditPlacement = null },
            onSave = { label, notes, zoneId, capacity ->
                onUpdatePlacementDetails(target.id, label, notes, zoneId, capacity)
                showEditPlacement = null
            }
        )
    }

    if (showProjectCircuits) {
        ProjectCircuitsDialog(
            circuitRows = state.circuitRows,
            onIncorporate = onIncorporateCircuit,
            onEditLink = { row ->
                showProjectCircuits = false
                editingCircuitLinkRow = row
            },
            onFocusOutput = { row ->
                showProjectCircuits = false
                highlightedCircuitId = row.circuit.id
                row.outputPlacement?.id?.let { onSelectPlacement(it, false) }
            },
            onRemoveLink = onRemoveCircuitLink,
            onDismiss = { showProjectCircuits = false }
        )
    }

    if (editingCircuitLinkRow != null) {
        CircuitOutputLinkDialog(
            row = editingCircuitLinkRow!!,
            placements = state.placements,
            conduits = state.activeProjectConduits,
            onSave = { updated ->
                onUpdateCircuitLink(updated)
                editingCircuitLinkRow = null
            },
            onDismiss = { editingCircuitLinkRow = null }
        )
    }

    if (showConduitEditor && activeBoard != null) {
        ConduitEditorDialog(
            projectId = activeBoard.projectId,
            existing = editingConduit,
            circuits = state.activeProjectCircuits,
            rooms = state.activeProjectRooms,
            points = state.activeProjectPoints,
            defaultCircuitId = conduitDefaultCircuitId,
            defaultExitPlacementId = conduitDefaultExitId,
            defaultDestRoomId = conduitDefaultDestRoomId,
            onSave = { conduit ->
                onSaveConduit(conduit)
                showConduitEditor = false
                conduitDefaultCircuitId = null
                conduitDefaultExitId = null
                conduitDefaultDestRoomId = null
            },
            onDismiss = {
                showConduitEditor = false
                conduitDefaultCircuitId = null
                conduitDefaultExitId = null
                conduitDefaultDestRoomId = null
            }
        )
    }

    if (showIntegrationValidation) {
        PanelValidationSummaryDialog(
            rules = state.integrationRules,
            earthingScheme = state.earthingScheme,
            onEarthingSchemeChange = onSetEarthingScheme,
            onDismiss = { showIntegrationValidation = false }
        )
    }

    if (showGuideDialog) {
        PanelEditorGuideDialog(onDismiss = { showGuideDialog = false })
    }

    if (showDeletePlacementConfirm && selected != null) {
        AlertDialog(
            onDismissRequest = { showDeletePlacementConfirm = false },
            title = { Text("¿Eliminar ${selected.label}?") },
            text = {
                Text("Este dispositivo tiene $selectedConnectionsCount conexión(es) asociada(s). Si lo eliminás, también se eliminarán dichas conexiones.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSelected()
                        showDeletePlacementConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlacementConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteBoardConfirm && activeBoard != null) {
        AlertDialog(
            onDismissRequest = { showDeleteBoardConfirm = false },
            title = { Text("¿Eliminar tablero?") },
            text = { Text("Se eliminarán \"${activeBoard.name}\", sus componentes y conexiones.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBoard(activeBoard.id)
                        showDeleteBoardConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteBoardConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

private fun fmtCoord(value: Float): String = String.format(Locale.US, "%.2f", value).replace('.', ',')

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FloatingRoundControl(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 3.dp,
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun BottomActionItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = if (active) ElectricCyan else MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) tint else tint.copy(alpha = 0.4f),
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}
