package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.RoomEntity
import com.example.domain.model.ConduitType
import com.example.domain.model.calculateConduitOccupancy
import com.example.engineering.ValidationRuleStatus
import com.example.ui.components.GuidedTipCard
import com.example.ui.components.SafetyDisclaimerBanner
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.viewmodel.WorkspaceUiState
import java.util.UUID

private val roomTypes = listOf("DORMITORIO", "COCINA", "BAÑO", "LIVING", "COMEDOR", "LAVADERO", "GARAJE", "PATIO", "PASILLO", "EXTERIOR", "OTRO")
private val circuitTypes = listOf("ILUMINACION", "TUG", "TUE", "ESPECIAL", "AC", "BOMBA", "AUTOMATIZACION")
private val pointTypes = listOf("LUMINARIA", "INTERRUPTOR", "TUG", "TUE", "AIRE_ACOND", "EXTRACTOR", "VENTILADOR", "BOMBA", "SENSOR", "SALIDA_EQUIPO")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElectricalScreen(
    state: WorkspaceUiState,
    isGuidedMode: Boolean,
    onBack: () -> Unit,
    onCreateProject: () -> Unit,
    onDemandFactorChange: (Double) -> Unit,
    onSaveRoom: (RoomEntity) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onSaveCircuit: (CircuitEntity) -> Unit,
    onDeleteCircuit: (String) -> Unit,
    onSavePoint: (ElectricalPointEntity) -> Unit,
    onDeletePoint: (String) -> Unit,
    onSaveConduit: (ConduitEntity) -> Unit = {},
    onDeleteConduit: (String) -> Unit = {}
) {
    BackHandler { onBack() }
    val extra = ElectroHomeThemeExtras.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingRoom by remember { mutableStateOf<RoomEntity?>(null) }
    var showAddRoom by remember { mutableStateOf(false) }
    var editingCircuit by remember { mutableStateOf<CircuitEntity?>(null) }
    var showAddCircuit by remember { mutableStateOf(false) }
    var editingPoint by remember { mutableStateOf<ElectricalPointEntity?>(null) }
    var showAddPoint by remember { mutableStateOf(false) }
    var editingConduit by remember { mutableStateOf<ConduitEntity?>(null) }
    var showAddConduit by remember { mutableStateOf(false) }

    val activeProject = state.activeProject
    val report = state.electricalReport

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Instalación Eléctrica")
                        if (activeProject != null) {
                            Text(
                                text = activeProject.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_button_desc))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            if (activeProject != null && selectedTab in 0..3) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> { editingRoom = null; showAddRoom = true }
                            1 -> { editingPoint = null; showAddPoint = true }
                            2 -> { editingCircuit = null; showAddCircuit = true }
                            3 -> { editingConduit = null; showAddConduit = true }
                        }
                    },
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF041D30),
                    modifier = Modifier.testTag("electrical_fab_add")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Agregar")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (activeProject == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = extra.electricalAccent, modifier = Modifier.size(56.dp))
                    Text("Primero creá un proyecto", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onCreateProject) { Text("Crear proyecto") }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Ambientes (${state.rooms.size})", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Puntos (${state.points.size})", maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Circuitos (${state.circuits.size})", maxLines = 1) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Canalizaciones (${state.conduits.size})", maxLines = 1) })
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Cálculos", maxLines = 1) })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isGuidedMode && selectedTab == 0) {
                    item {
                        GuidedTipCard(
                            title = "Organizá tu vivienda paso a paso",
                            body = "1) Cargá ambientes. 2) Creá circuitos (IUG, TUG, TUE, AC). 3) Agregá puntos de utilización vinculados. 4) Revisá los cálculos trazables y las verificaciones."
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (state.rooms.isEmpty()) {
                            item { EmptyTabNote("No hay ambientes cargados. Tocá + para agregar dormitorios, cocina, baño, living, etc.") }
                        } else {
                            items(state.rooms, key = { it.id }) { room ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.MeetingRoom, contentDescription = null, tint = extra.electricalAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(room.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${room.roomType} · ${if (room.areaM2 > 0) "${formatCleanNumber(room.areaM2)} m²" else "Superficie s/d"} · h=${formatCleanNumber(room.heightM)} m",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { editingRoom = room; showAddRoom = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Editar ambiente", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteRoom(room.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar ambiente", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (state.points.isEmpty()) {
                            item { EmptyTabNote("No hay puntos de utilización cargados. Agregá luminarias, tomas TUG/TUE, extractores, bombas o aires.") }
                        } else {
                            val roomMap = state.rooms.associateBy { it.id }
                            val circuitMap = state.circuits.associateBy { it.id }
                            items(state.points, key = { it.id }) { pt ->
                                val roomName = pt.roomId?.let { roomMap[it]?.name } ?: "Sin ambiente"
                                val circuitCode = pt.circuitId?.let { circuitMap[it]?.code } ?: "Sin circuito"
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Power, contentDescription = null, tint = extra.panelAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${pt.quantity}× ${pt.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${pt.pointType} · $roomName · $circuitCode · ${formatCleanNumber(pt.powerW * pt.quantity)} W",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { editingPoint = pt; showAddPoint = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Editar punto", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeletePoint(pt.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar punto", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (state.circuits.isEmpty()) {
                            item { EmptyTabNote("No hay circuitos configurados. Tocá + para crear C1 Iluminación, C2 TUG, C3 Cocina, etc.") }
                        } else {
                            items(state.circuits, key = { it.id }) { c ->
                                val summary = report?.circuitSummaries?.firstOrNull { it.circuit.id == c.id }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            color = extra.electricalBg,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                c.code,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = extra.electricalAccent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${c.circuitType} · ${if (c.phases == 3) "3F" else "1F"} ${c.voltageV}V · ${summary?.effectivePowerW?.let { formatCleanNumber(it) } ?: "0"}W · ${summary?.estimatedCurrentA?.let { String.format(java.util.Locale.US, "%.2fA", it) } ?: "I s/d"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "L=${formatCleanNumber(c.lengthM)}m · S=${if (c.sectionMm2 > 0) "${formatCleanNumber(c.sectionMm2)}mm²" else "s/d"}${if (c.protectionLabel.isNotBlank()) " · ${c.protectionLabel}" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { editingCircuit = c; showAddCircuit = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Editar circuito", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteCircuit(c.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar circuito", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        if (state.conduits.isEmpty()) {
                            item { EmptyTabNote("No hay canalizaciones externas registradas. Tocá + para cargar cañerías, conductos, bandejas o cajas de paso.") }
                        } else {
                            val roomMap = state.rooms.associateBy { it.id }
                            val circuitMap = state.circuits.associateBy { it.id }
                            items(state.conduits, key = { it.id }) { c ->
                                val occ = calculateConduitOccupancy(c)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Cable, contentDescription = null, tint = extra.panelAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${c.name} · ${ConduitType.fromName(c.conduitType).shortLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${c.material} · ${c.diameterOrSize.ifBlank { "diám. s/d" }} · ${formatCleanNumber(c.lengthM)} m · ${c.conductorCount} cond.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                "Cto: ${c.circuitId?.let { circuitMap[it]?.code } ?: "—"} · ${c.originRoomId?.let { roomMap[it]?.name } ?: "Tablero"} → ${c.destRoomId?.let { roomMap[it]?.name } ?: "Destino s/d"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text("${occ.status.label}: ${occ.message}", style = MaterialTheme.typography.labelSmall, color = extra.info)
                                        }
                                        IconButton(onClick = { editingConduit = c; showAddConduit = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Editar canalización", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteConduit(c.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar canalización", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        if (report != null) {
                            // Demand Factor Slider
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            "Factor de simultaneidad configurable: ${String.format(java.util.Locale.US, "%.2f", state.demandFactor)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Slider(
                                            value = state.demandFactor.toFloat(),
                                            onValueChange = { onDemandFactorChange(it.toDouble()) },
                                            valueRange = 0.2f..1.0f
                                        )
                                        Text(
                                            "P. instalada: ${formatCleanNumber(report.totalInstalledW)} W · P. demanda: ${formatCleanNumber(report.demandPowerW)} W · I est.: ${report.totalEstimatedCurrentA?.let { String.format(java.util.Locale.US, "%.2f A", it) } ?: "s/d"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            item {
                                Text("Cálculos trazables", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(report.calculations, key = { it.id }) { calc ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(calc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Resultado: ${calc.result}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (calc.isComplete) extra.success else extra.warning
                                        )
                                        Text("Fórmula: ${calc.formula}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Entradas: ${calc.inputs}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Supuestos: ${calc.assumptions}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Fuente: ${calc.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Verificaciones y normativa (AEA 90364 / IRAM)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(report.rules, key = { it.id }) { rule ->
                                val (bg, fg) = when (rule.status) {
                                    ValidationRuleStatus.CONFORME -> extra.successBg to extra.success
                                    ValidationRuleStatus.NO_CONFORME -> extra.errorBg to MaterialTheme.colorScheme.error
                                    ValidationRuleStatus.ADVERTENCIA -> extra.warningBg to extra.warning
                                    ValidationRuleStatus.NO_VERIFICADO -> extra.infoBg to extra.info
                                    ValidationRuleStatus.NO_APLICA -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(rule.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                                                Text(
                                                    rule.status.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = fg,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(rule.reason, style = MaterialTheme.typography.bodySmall)
                                        Text("Fuente: ${rule.source} · Edición: ${rule.edition}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Jurisdicción: ${rule.jurisdiction}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            item { SafetyDisclaimerBanner() }
                        }
                    }
                }
            }
        }
    }

    if (showAddRoom && activeProject != null) {
        AddRoomDialog(
            projectId = activeProject.id,
            existing = editingRoom,
            onDismiss = { showAddRoom = false; editingRoom = null },
            onSave = {
                onSaveRoom(it)
                showAddRoom = false
                editingRoom = null
            }
        )
    }

    if (showAddCircuit && activeProject != null) {
        AddCircuitDialog(
            projectId = activeProject.id,
            existing = editingCircuit,
            rooms = state.rooms,
            nextCode = "C${state.circuits.size + 1}",
            defaultVoltage = activeProject.voltage,
            onDismiss = { showAddCircuit = false; editingCircuit = null },
            onSave = {
                onSaveCircuit(it)
                showAddCircuit = false
                editingCircuit = null
            }
        )
    }

    if (showAddPoint && activeProject != null) {
        AddPointDialog(
            projectId = activeProject.id,
            existing = editingPoint,
            rooms = state.rooms,
            circuits = state.circuits,
            onDismiss = { showAddPoint = false; editingPoint = null },
            onSave = {
                onSavePoint(it)
                showAddPoint = false
                editingPoint = null
            }
        )
    }

    if (showAddConduit && activeProject != null) {
        ConduitEditorDialog(
            projectId = activeProject.id,
            existing = editingConduit,
            circuits = state.circuits,
            rooms = state.rooms,
            points = state.points,
            onSave = {
                onSaveConduit(it)
                showAddConduit = false
                editingConduit = null
            },
            onDismiss = { showAddConduit = false; editingConduit = null }
        )
    }
}

@Composable
private fun EmptyTabNote(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRoomDialog(
    projectId: String,
    existing: RoomEntity? = null,
    onDismiss: () -> Unit,
    onSave: (RoomEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.roomType ?: roomTypes.first()) }
    var length by remember { mutableStateOf(if ((existing?.lengthM ?: 0.0) > 0) existing!!.lengthM.toString() else "") }
    var width by remember { mutableStateOf(if ((existing?.widthM ?: 0.0) > 0) existing!!.widthM.toString() else "") }
    var height by remember { mutableStateOf((existing?.heightM ?: 2.6).toString()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo ambiente" else "Editar ambiente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = type, onValueChange = {}, readOnly = true, label = { Text("Tipo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        roomTypes.forEach { t -> DropdownMenuItem(text = { Text(t) }, onClick = { type = t; if (name.isBlank()) name = t.lowercase().replaceFirstChar(Char::uppercase); expanded = false }) }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = length, onValueChange = { length = it }, label = { Text("Largo (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = width, onValueChange = { width = it }, label = { Text("Ancho (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text("Alto (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val l = length.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val w = width.replace(',', '.').toDoubleOrNull() ?: 0.0
                    onSave(
                        (existing ?: RoomEntity(UUID.randomUUID().toString(), projectId, name)).copy(
                            name = name,
                            roomType = type,
                            lengthM = l,
                            widthM = w,
                            heightM = height.replace(',', '.').toDoubleOrNull() ?: 2.6,
                            areaM2 = l * w
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCircuitDialog(
    projectId: String,
    existing: CircuitEntity? = null,
    rooms: List<RoomEntity> = emptyList(),
    nextCode: String,
    defaultVoltage: Int,
    onDismiss: () -> Unit,
    onSave: (CircuitEntity) -> Unit
) {
    var code by remember { mutableStateOf(existing?.code ?: nextCode) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.circuitType ?: "TUG") }
    var roomId by remember { mutableStateOf(existing?.roomId) }
    var powerW by remember { mutableStateOf(if ((existing?.powerW ?: 0.0) > 0) existing!!.powerW.toString() else "") }
    var lengthM by remember { mutableStateOf(if ((existing?.lengthM ?: 0.0) > 0) existing!!.lengthM.toString() else "") }
    var sectionMm2 by remember { mutableStateOf(if ((existing?.sectionMm2 ?: 0.0) > 0) existing!!.sectionMm2.toString() else "2.5") }
    var phases by remember { mutableIntStateOf(existing?.phases ?: 1) }
    var protection by remember { mutableStateOf(existing?.protectionLabel ?: "") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo circuito" else "Editar circuito ${existing.code}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("ID *") }, singleLine = true, modifier = Modifier.weight(0.4f))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre *") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = type, onValueChange = {}, readOnly = true, label = { Text("Tipo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        circuitTypes.forEach { t -> DropdownMenuItem(text = { Text(t) }, onClick = { type = t; expanded = false }) }
                    }
                }
                if (rooms.isNotEmpty()) {
                    OptionalEntityDropdown(
                        label = "Ambiente principal (opcional)",
                        options = rooms.map { it.id to it.name },
                        selectedId = roomId,
                        onSelected = { roomId = it }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = powerW, onValueChange = { powerW = it }, label = { Text("Potencia (W)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lengthM, onValueChange = { lengthM = it }, label = { Text("Longitud (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sectionMm2, onValueChange = { sectionMm2 = it }, label = { Text("Sección (mm²)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = protection, onValueChange = { protection = it }, label = { Text("Protección") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = existing ?: CircuitEntity(
                        id = UUID.randomUUID().toString(),
                        projectId = projectId,
                        code = code,
                        name = name,
                        voltageV = defaultVoltage
                    )
                    onSave(
                        base.copy(
                            code = code,
                            name = name,
                            circuitType = type,
                            phases = phases,
                            powerW = powerW.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            lengthM = lengthM.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            sectionMm2 = sectionMm2.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            protectionLabel = protection,
                            roomId = roomId
                        )
                    )
                },
                enabled = code.isNotBlank() && name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPointDialog(
    projectId: String,
    existing: ElectricalPointEntity? = null,
    rooms: List<RoomEntity>,
    circuits: List<CircuitEntity>,
    onDismiss: () -> Unit,
    onSave: (ElectricalPointEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.pointType ?: "TUG") }
    var qty by remember { mutableStateOf((existing?.quantity ?: 1).toString()) }
    var powerW by remember { mutableStateOf((existing?.powerW ?: 150.0).toString()) }
    var roomId by remember { mutableStateOf(existing?.roomId ?: rooms.firstOrNull()?.id) }
    var circuitId by remember { mutableStateOf(existing?.circuitId ?: circuits.firstOrNull()?.id) }
    var typeExpanded by remember { mutableStateOf(false) }
    var roomExpanded by remember { mutableStateOf(false) }
    var circuitExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo punto de utilización" else "Editar punto") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = it }) {
                    OutlinedTextField(
                        value = type, onValueChange = {}, readOnly = true, label = { Text("Tipo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        pointTypes.forEach { t -> DropdownMenuItem(text = { Text(t) }, onClick = { type = t; if (name.isBlank()) name = t.replace('_', ' '); typeExpanded = false }) }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Descripción *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text("Cant.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.4f))
                    OutlinedTextField(value = powerW, onValueChange = { powerW = it }, label = { Text("W c/u") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.6f))
                }
                if (rooms.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = roomExpanded, onExpandedChange = { roomExpanded = it }) {
                        OutlinedTextField(
                            value = rooms.firstOrNull { it.id == roomId }?.name ?: "Sin ambiente",
                            onValueChange = {}, readOnly = true, label = { Text("Ambiente") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roomExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = roomExpanded, onDismissRequest = { roomExpanded = false }) {
                            rooms.forEach { r -> DropdownMenuItem(text = { Text(r.name) }, onClick = { roomId = r.id; roomExpanded = false }) }
                        }
                    }
                }
                if (circuits.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = circuitExpanded, onExpandedChange = { circuitExpanded = it }) {
                        OutlinedTextField(
                            value = circuits.firstOrNull { it.id == circuitId }?.let { "${it.code} · ${it.name}" } ?: "Sin circuito",
                            onValueChange = {}, readOnly = true, label = { Text("Circuito") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(circuitExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = circuitExpanded, onDismissRequest = { circuitExpanded = false }) {
                            circuits.forEach { c -> DropdownMenuItem(text = { Text("${c.code} · ${c.name}") }, onClick = { circuitId = c.id; circuitExpanded = false }) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = existing ?: ElectricalPointEntity(
                        id = UUID.randomUUID().toString(),
                        projectId = projectId,
                        name = name
                    )
                    onSave(
                        base.copy(
                            roomId = roomId,
                            circuitId = circuitId,
                            pointType = type,
                            name = name,
                            quantity = (qty.toIntOrNull() ?: 1).coerceAtLeast(1),
                            powerW = powerW.replace(',', '.').toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
