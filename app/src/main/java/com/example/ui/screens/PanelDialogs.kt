package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ProjectEntity
import com.example.domain.model.ConductorEvaluationContext
import com.example.domain.model.CompatibilitySeverity
import com.example.domain.model.EarthingScheme
import com.example.domain.model.ElectricalTerminalCompatibility
import com.example.domain.model.EnclosureType
import com.example.domain.model.PanelZone
import com.example.domain.model.TerminalAnchor
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.WireType
import com.example.ui.components.ConductorSectionSelector
import com.example.ui.theme.ElectroHomeThemeExtras
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardConfigDialog(
    existing: BoardEntity?,
    projects: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSave: (BoardEntity) -> Unit
) {
    var selectedProjectId by remember {
        mutableStateOf(existing?.projectId ?: projects.firstOrNull()?.id.orEmpty())
    }
    var name by remember { mutableStateOf(existing?.name ?: "Tablero Principal (TP)") }
    var enclosureType by remember {
        mutableStateOf(EnclosureType.fromName(existing?.enclosureType ?: EnclosureType.EMBUTIR.name))
    }
    var manufacturer by remember { mutableStateOf(existing?.manufacturer ?: "Genérico") }
    var model by remember { mutableStateOf(existing?.model ?: "Gabinete DIN 2×12") }
    var rowsText by remember { mutableStateOf((existing?.rows ?: 2).toString()) }
    var modulesText by remember { mutableStateOf((existing?.modulesPerRow ?: 12).toString()) }
    var widthText by remember { mutableStateOf((existing?.widthMm ?: 340).toString()) }
    var heightText by remember { mutableStateOf((existing?.heightMm ?: 460).toString()) }
    var depthText by remember { mutableStateOf((existing?.depthMm ?: 110).toString()) }
    var ipRating by remember { mutableStateOf(existing?.ipRating ?: "IP40") }
    var accessories by remember { mutableStateOf(existing?.accessories ?: "Riel DIN, barra N y PE") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var projExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo Gabinete / Tablero" else "Configurar Gabinete") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (projects.isNotEmpty() && existing == null) {
                    ExposedDropdownMenuBox(
                        expanded = projExpanded,
                        onExpandedChange = { projExpanded = it }
                    ) {
                        val currentLabel = projects.firstOrNull { it.id == selectedProjectId }?.name ?: "Seleccionar proyecto"
                        OutlinedTextField(
                            value = currentLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Proyecto asociado") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = projExpanded, onDismissRequest = { projExpanded = false }) {
                            projects.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        selectedProjectId = p.id
                                        projExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del tablero *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EnclosureType.entries.forEach { t ->
                        FilterChip(
                            selected = enclosureType == t,
                            onClick = { enclosureType = t },
                            label = { Text(t.label, maxLines = 1) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rowsText, onValueChange = { rowsText = it.filter(Char::isDigit) }, label = { Text("Filas DIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = modulesText, onValueChange = { modulesText = it.filter(Char::isDigit) }, label = { Text("Mód./fila") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ipRating, onValueChange = { ipRating = it }, label = { Text("Grado IP") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = widthText, onValueChange = { widthText = it.filter(Char::isDigit) }, label = { Text("Ancho mm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = heightText, onValueChange = { heightText = it.filter(Char::isDigit) }, label = { Text("Alto mm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = depthText, onValueChange = { depthText = it.filter(Char::isDigit) }, label = { Text("Prof. mm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manufacturer, onValueChange = { manufacturer = it }, label = { Text("Fabricante") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = accessories, onValueChange = { accessories = it }, label = { Text("Accesorios") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observaciones") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = BoardEntity(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        projectId = selectedProjectId,
                        name = name,
                        enclosureType = enclosureType.name,
                        manufacturer = manufacturer,
                        model = model,
                        widthMm = widthText.toIntOrNull() ?: 340,
                        heightMm = heightText.toIntOrNull() ?: 460,
                        depthMm = depthText.toIntOrNull() ?: 110,
                        rows = (rowsText.toIntOrNull() ?: 2).coerceIn(1, 6),
                        modulesPerRow = (modulesText.toIntOrNull() ?: 12).coerceIn(4, 36),
                        ipRating = ipRating.ifBlank { "IP40" },
                        accessories = accessories,
                        notes = notes
                    )
                    onSave(entity)
                },
                enabled = name.isNotBlank() && selectedProjectId.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun NewConnectionDialog(
    from: BoardPlacementEntity,
    to: BoardPlacementEntity,
    circuits: List<CircuitEntity>,
    earthingScheme: EarthingScheme = EarthingScheme.A_CONFIRMAR,
    onDismiss: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    val fromAnchors = remember(from) { TerminalAnchorDefaults.resolveForPlacement(from) }
    val toAnchors = remember(to) { TerminalAnchorDefaults.resolveForPlacement(to) }
    val initialFrom = remember(from) { TerminalAnchorDefaults.resolveAnchor(from, "", "", isOrigin = true) }
    val initialTo = remember(to) { TerminalAnchorDefaults.resolveAnchor(to, "", "", isOrigin = false) }
    val suggestedWire = remember(from, to, initialFrom, initialTo) {
        when {
            ElectricalTerminalCompatibility.isPePlacement(from) || ElectricalTerminalCompatibility.isPePlacement(to) -> WireType.PE
            ElectricalTerminalCompatibility.isNeutralPlacement(from) || ElectricalTerminalCompatibility.isNeutralPlacement(to) -> WireType.NEUTRO
            else -> WireType.FASE
        }
    }

    ConnectionEditorDialogContent(
        dialogTitle = "Conectar ${from.label} → ${to.label}",
        confirmLabel = "Crear conexión",
        from = from,
        to = to,
        fromAnchors = fromAnchors,
        toAnchors = toAnchors,
        circuits = circuits,
        earthingScheme = earthingScheme,
        initialWireType = suggestedWire,
        initialSection = "2,5 mm²",
        initialFromAnchor = initialFrom,
        initialToAnchor = initialTo,
        initialCircuitCode = "",
        initialLabel = "",
        initialInsulation = "",
        initialMaterial = "Cobre",
        initialConductorCount = 1,
        initialLengthM = 0.0,
        initialAmbientTempC = 40.0,
        initialInstallMethod = "",
        onDismiss = onDismiss,
        onDelete = null,
        onConfirm = { wire, section, fromAnchor, toAnchor, circuitCode, circuitId, label, insul, mat, count, len, temp, method ->
            onConfirm(wire, section, fromAnchor.name, toAnchor.name, label, fromAnchor.id, toAnchor.id, circuitCode, circuitId, insul, mat, count, len, temp, method)
        }
    )
}

@Composable
fun EditConnectionDialog(
    connection: BoardConnectionEntity,
    from: BoardPlacementEntity,
    to: BoardPlacementEntity,
    circuits: List<CircuitEntity>,
    earthingScheme: EarthingScheme = EarthingScheme.A_CONFIRMAR,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (BoardConnectionEntity) -> Unit
) {
    val fromAnchors = remember(from) { TerminalAnchorDefaults.resolveForPlacement(from) }
    val toAnchors = remember(to) { TerminalAnchorDefaults.resolveForPlacement(to) }
    val initialFrom = remember(from, connection) {
        TerminalAnchorDefaults.resolveAnchor(from, connection.fromTerminalId, connection.terminalFrom, isOrigin = true)
    }
    val initialTo = remember(to, connection) {
        TerminalAnchorDefaults.resolveAnchor(to, connection.toTerminalId, connection.terminalTo, isOrigin = false)
    }

    ConnectionEditorDialogContent(
        dialogTitle = "Editar conexión ${from.label} → ${to.label}",
        confirmLabel = "Guardar cambios",
        from = from,
        to = to,
        fromAnchors = fromAnchors,
        toAnchors = toAnchors,
        circuits = circuits,
        earthingScheme = earthingScheme,
        initialWireType = WireType.fromName(connection.wireType),
        initialSection = connection.sectionMm2.ifBlank { "2,5 mm²" },
        initialFromAnchor = initialFrom,
        initialToAnchor = initialTo,
        initialCircuitCode = connection.circuitCode,
        initialLabel = connection.label,
        initialInsulation = connection.insulationType,
        initialMaterial = connection.conductorMaterial.ifBlank { "Cobre" },
        initialConductorCount = connection.conductorCount.coerceAtLeast(1),
        initialLengthM = connection.lengthM,
        initialAmbientTempC = connection.ambientTempC,
        initialInstallMethod = connection.installMethod,
        onDismiss = onDismiss,
        onDelete = onDelete,
        onConfirm = { wire, section, fromAnchor, toAnchor, circuitCode, circuitId, label, insul, mat, count, len, temp, method ->
            onSave(
                connection.copy(
                    wireType = wire.name,
                    sectionMm2 = section.trim(),
                    terminalFrom = fromAnchor.name,
                    terminalTo = toAnchor.name,
                    fromTerminalId = fromAnchor.id,
                    toTerminalId = toAnchor.id,
                    circuitCode = circuitCode.trim(),
                    circuitId = circuitId,
                    label = label.trim(),
                    insulationType = insul.trim(),
                    conductorMaterial = mat.trim().ifBlank { "Cobre" },
                    conductorCount = count.coerceAtLeast(1),
                    lengthM = len.coerceAtLeast(0.0),
                    ambientTempC = temp,
                    installMethod = method.trim()
                )
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectionEditorDialogContent(
    dialogTitle: String,
    confirmLabel: String,
    from: BoardPlacementEntity,
    to: BoardPlacementEntity,
    fromAnchors: List<TerminalAnchor>,
    toAnchors: List<TerminalAnchor>,
    circuits: List<CircuitEntity>,
    earthingScheme: EarthingScheme,
    initialWireType: WireType,
    initialSection: String,
    initialFromAnchor: TerminalAnchor,
    initialToAnchor: TerminalAnchor,
    initialCircuitCode: String,
    initialLabel: String,
    initialInsulation: String,
    initialMaterial: String,
    initialConductorCount: Int,
    initialLengthM: Double,
    initialAmbientTempC: Double,
    initialInstallMethod: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onConfirm: (WireType, String, TerminalAnchor, TerminalAnchor, String, String?, String, String, String, Int, Double, Double, String) -> Unit
) {
    var selectedWire by remember { mutableStateOf(initialWireType) }
    var section by remember { mutableStateOf(initialSection) }
    var selectedFromAnchor by remember { mutableStateOf(initialFromAnchor) }
    var selectedToAnchor by remember { mutableStateOf(initialToAnchor) }
    var selectedCircuitCode by remember { mutableStateOf(initialCircuitCode) }
    var label by remember { mutableStateOf(initialLabel) }
    var insulation by remember { mutableStateOf(initialInsulation) }
    var material by remember { mutableStateOf(initialMaterial) }
    var conductorCountText by remember { mutableStateOf(initialConductorCount.toString()) }
    var lengthText by remember { mutableStateOf(if (initialLengthM > 0) initialLengthM.toString() else "") }
    var tempText by remember { mutableStateOf(initialAmbientTempC.toString()) }
    var installMethod by remember { mutableStateOf(initialInstallMethod) }

    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }
    var circuitExpanded by remember { mutableStateOf(false) }

    val linkedCircuit = remember(circuits, selectedCircuitCode) {
        circuits.firstOrNull { it.code.equals(selectedCircuitCode, ignoreCase = true) }
    }
    val evalCtx = remember(linkedCircuit, from, to) {
        ConductorEvaluationContext.fromProjectData(linkedCircuit, from, to)
    }
    val compatibility = remember(selectedWire, selectedFromAnchor, selectedToAnchor, from, to, earthingScheme) {
        ElectricalTerminalCompatibility.validateConnection(
            wireType = selectedWire,
            fromAnchor = selectedFromAnchor,
            toAnchor = selectedToAnchor,
            fromPlacement = from,
            toPlacement = to,
            earthingScheme = earthingScheme
        )
    }
    val extra = ElectroHomeThemeExtras.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tipo de conductor / color:", style = MaterialTheme.typography.labelLarge)
                WireType.entries.chunked(2).forEach { rowTypes ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowTypes.forEach { wire ->
                            FilterChip(
                                selected = selectedWire == wire,
                                onClick = { selectedWire = wire },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(Color(wire.hexColor), CircleShape)
                                    )
                                },
                                label = { Text(wire.shortLabel, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Optional circuit linker for real data-driven recommendations
                if (circuits.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = circuitExpanded,
                        onExpandedChange = { circuitExpanded = !circuitExpanded }
                    ) {
                        OutlinedTextField(
                            value = linkedCircuit?.let { "${it.code} · ${it.name}" } ?: "Sin circuito vinculado",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Circuito asociado (opcional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = circuitExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = circuitExpanded, onDismissRequest = { circuitExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Sin circuito vinculado") },
                                onClick = {
                                    selectedCircuitCode = ""
                                    circuitExpanded = false
                                }
                            )
                            circuits.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.code} · ${c.name} (${c.voltageV}V)") },
                                    onClick = {
                                        selectedCircuitCode = c.code
                                        circuitExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = selectedCircuitCode,
                        onValueChange = { selectedCircuitCode = it },
                        label = { Text("ID Circuito (ej: C1, opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Material 3 ExposedDropdownMenuBox for conductor cross-sections
                ConductorSectionSelector(
                    selectedSection = section,
                    wireType = selectedWire,
                    evaluationContext = evalCtx,
                    linkedCircuit = linkedCircuit,
                    onSectionChange = { section = it }
                )

                // Independent logical terminal anchor dropdowns
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = fromExpanded,
                        onExpandedChange = { fromExpanded = !fromExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedFromAnchor.name,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Borne ${from.label}") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = fromExpanded, onDismissRequest = { fromExpanded = false }) {
                            fromAnchors.forEach { anchor ->
                                DropdownMenuItem(
                                    text = { Text(anchor.name) },
                                    onClick = {
                                        selectedFromAnchor = anchor
                                        fromExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = toExpanded,
                        onExpandedChange = { toExpanded = !toExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedToAnchor.name,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Borne ${to.label}") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = toExpanded, onDismissRequest = { toExpanded = false }) {
                            toAnchors.forEach { anchor ->
                                DropdownMenuItem(
                                    text = { Text(anchor.name) },
                                    onClick = {
                                        selectedToAnchor = anchor
                                        toExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (compatibility.severity != CompatibilitySeverity.OK) {
                    val bannerBg = if (compatibility.isBlocked) extra.errorBg else extra.warningBg
                    val bannerFg = if (compatibility.isBlocked) MaterialTheme.colorScheme.error else extra.warning
                    Surface(color = bannerBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(compatibility.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = bannerFg)
                            Text(compatibility.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                // Extended conductor metadata (optional)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = material,
                        onValueChange = { material = it },
                        label = { Text("Material") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = insulation,
                        onValueChange = { insulation = it },
                        label = { Text("Aislación") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = conductorCountText,
                        onValueChange = { conductorCountText = it.filter(Char::isDigit) },
                        label = { Text("Cant.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = lengthText,
                        onValueChange = { lengthText = it },
                        label = { Text("Long. (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tempText,
                        onValueChange = { tempText = it },
                        label = { Text("Temp. °C") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = installMethod,
                    onValueChange = { installMethod = it },
                    label = { Text("Método de instalación (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Etiqueta / nota (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        selectedWire,
                        section,
                        selectedFromAnchor,
                        selectedToAnchor,
                        selectedCircuitCode,
                        linkedCircuit?.id,
                        label,
                        insulation,
                        material,
                        conductorCountText.toIntOrNull() ?: 1,
                        lengthText.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        tempText.replace(',', '.').toDoubleOrNull() ?: 40.0,
                        installMethod
                    )
                },
                enabled = section.isNotBlank() && !compatibility.isBlocked,
                modifier = Modifier.testTag("connection_confirm_button")
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
}

@Composable
fun ConnectionsListDialog(
    connections: List<BoardConnectionEntity>,
    placements: List<BoardPlacementEntity>,
    onDismiss: () -> Unit,
    onEditConnection: (BoardConnectionEntity) -> Unit,
    onDeleteConnection: (String) -> Unit
) {
    val extra = ElectroHomeThemeExtras.colors
    val byId = remember(placements) { placements.associateBy { it.id } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Conexiones registradas (${connections.size})") },
        text = {
            if (connections.isEmpty()) {
                Text("No hay conexiones explícitas todavía. Recordá que la cercanía visual no equivale a una conexión válida.")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(connections, key = { it.id }) { conn ->
                        val wire = WireType.fromName(conn.wireType)
                        val fromLabel = byId[conn.fromPlacementId]?.label ?: "?"
                        val toLabel = byId[conn.toPlacementId]?.label ?: "?"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, extra.subtleBorder),
                            modifier = Modifier.clickable { onEditConnection(conn) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(Color(wire.hexColor), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "$fromLabel → $toLabel (${wire.shortLabel})${if (conn.circuitCode.isNotBlank()) " · ${conn.circuitCode}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${conn.terminalFrom} → ${conn.terminalTo}${if (conn.sectionMm2.isNotBlank()) " · ${conn.sectionMm2}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onEditConnection(conn) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar conexión", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteConnection(conn.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Eliminar conexión", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPlacementDialog(
    placement: BoardPlacementEntity,
    onDismiss: () -> Unit,
    onSave: (label: String, notes: String, zoneId: String, terminalCapacity: Int) -> Unit
) {
    var label by remember { mutableStateOf(placement.label) }
    var notes by remember { mutableStateOf(placement.notes) }
    var zone by remember { mutableStateOf(PanelZone.fromName(placement.zoneId)) }
    var zoneExpanded by remember { mutableStateOf(false) }
    var capacityText by remember { mutableStateOf(if (placement.terminalCapacity > 0) placement.terminalCapacity.toString() else "") }
    val showCapacity = placement.family == "BARRA" || placement.family == "BORNERA"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar ${placement.label}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(placement.model, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Identificador / etiqueta") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = zoneExpanded, onExpandedChange = { zoneExpanded = !zoneExpanded }) {
                    OutlinedTextField(
                        value = "${zone.shortLabel} — ${zone.label}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Zona del tablero (1–10)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zoneExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = zoneExpanded, onDismissRequest = { zoneExpanded = false }) {
                        PanelZone.entries.forEach { z ->
                            DropdownMenuItem(
                                text = { Text("${z.shortLabel} — ${z.label}") },
                                onClick = { zone = z; zoneExpanded = false }
                            )
                        }
                    }
                }
                if (showCapacity) {
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it.filter(Char::isDigit) },
                        label = { Text("Capacidad de bornes (ej. 8)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observaciones") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(label, notes, zone.name, capacityText.toIntOrNull() ?: placement.terminalCapacity) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
