package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BoardCircuitLinkEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.RoomEntity
import com.example.domain.model.ConduitRouteCodec
import com.example.domain.model.ConduitRouteSegment
import com.example.domain.model.ConduitRouteSegmentKind
import com.example.domain.model.ConduitType
import com.example.domain.model.EarthingScheme
import com.example.domain.model.ElectricalTerminalCompatibility
import com.example.domain.model.PanelCircuitRow
import com.example.domain.model.ValidationRuleRecord
import com.example.domain.model.calculateConduitOccupancy
import com.example.domain.model.linkedPointIds
import com.example.domain.model.routeSegments
import com.example.domain.model.withLinkedPointIds
import com.example.engineering.ValidationRuleStatus
import com.example.ui.theme.ElectroHomeThemeExtras
import java.util.Locale
import java.util.UUID

@Composable
fun ProjectCircuitsDialog(
    circuitRows: List<PanelCircuitRow>,
    onIncorporate: (CircuitEntity) -> Unit,
    onEditLink: (PanelCircuitRow) -> Unit,
    onFocusOutput: (PanelCircuitRow) -> Unit = {},
    onRemoveLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extra = ElectroHomeThemeExtras.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("CIRCUITOS DISPONIBLES (${circuitRows.size})") },
        text = {
            if (circuitRows.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "No hay circuitos cargados en este proyecto todavía.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Crealos en la sección «Instalación eléctrica → Circuitos» y aparecerán automáticamente acá para incorporarlos al tablero sin duplicarlos.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(circuitRows, key = { it.circuit.id }) { row ->
                        val (badgeBg, badgeFg) = when (row.reviewStatus) {
                            ValidationRuleStatus.CONFORME -> extra.successBg to extra.success
                            ValidationRuleStatus.NO_CONFORME -> extra.errorBg to cs.error
                            ValidationRuleStatus.ADVERTENCIA -> extra.warningBg to extra.warning
                            else -> extra.infoBg to extra.info
                        }
                        Surface(
                            color = cs.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "${row.circuit.code} · ${row.circuit.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            row.reviewStatus.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    "Tipo: ${row.circuit.circuitType} · " +
                                        "Pot.: ${row.circuit.powerW.toInt()} W · " +
                                        "I est.: ${String.format(Locale.US, "%.1f", row.calculatedCurrentA)} A · " +
                                        "Puntos: ${row.pointCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    "Amb.: ${row.roomNames.joinToString(", ").ifBlank { "Sin asignar" }} · " +
                                        "Secc.: ${if (row.circuit.sectionMm2 > 0) "${row.circuit.sectionMm2} mm²" else "s/d"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    "Salida: ${row.outputPlacement?.label ?: "Sin crear"} · " +
                                        "L:${if (row.hasLConnection) "OK" else "pend."} " +
                                        "N:${if (row.hasNConnection) "OK" else "pend."} " +
                                        "PE:${if (row.hasPeConnection) "OK" else "pend."}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "Prot.: ${row.protectionPlacement?.label ?: "Sin asignar"} · " +
                                        "Cañ.: ${row.outputConduit?.name ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(row.statusNote, style = MaterialTheme.typography.labelSmall, color = badgeFg)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (!row.isIncorporated || !row.hasPhysicalOutput) {
                                        Button(
                                            onClick = { onIncorporate(row.circuit) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (row.isIncorporated) "CREAR SALIDA" else "AGREGAR AL TABLERO")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onFocusOutput(row) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Ver", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { onEditLink(row) },
                                            modifier = Modifier.weight(1.2f)
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("Configurar", maxLines = 1)
                                        }
                                        IconButton(onClick = { row.link?.id?.let(onRemoveLink) }) {
                                            Icon(
                                                Icons.Outlined.LinkOff,
                                                contentDescription = "Desvincular del tablero",
                                                tint = cs.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircuitOutputLinkDialog(
    row: PanelCircuitRow,
    placements: List<BoardPlacementEntity>,
    conduits: List<ConduitEntity>,
    onSave: (BoardCircuitLinkEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val existing = row.link ?: return
    val neutralOptions = remember(placements) { placements.filter { ElectricalTerminalCompatibility.isNeutralPlacement(it) } }
    val peOptions = remember(placements) { placements.filter { ElectricalTerminalCompatibility.isPePlacement(it) } }

    var protId by remember { mutableStateOf(existing.protectionPlacementId) }
    var neuId by remember { mutableStateOf(existing.neutralPlacementId) }
    var peId by remember { mutableStateOf(existing.pePlacementId) }
    var conduitId by remember { mutableStateOf(existing.outputConduitId) }
    var outLabel by remember { mutableStateOf(existing.outputTerminalLabel) }
    var secL by remember { mutableStateOf(existing.phaseSectionMm2) }
    var secN by remember { mutableStateOf(existing.neutralSectionMm2) }
    var secPe by remember { mutableStateOf(existing.peSectionMm2) }
    var notes by remember { mutableStateOf(existing.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Salida de ${row.circuit.code} · ${row.circuit.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptionalEntityDropdown(
                    label = "Protección asignada (L / Termomagnética)",
                    options = placements.map { it.id to "${it.label} (${it.model})" },
                    selectedId = protId,
                    onSelected = { protId = it }
                )
                OptionalEntityDropdown(
                    label = "Barra / Bornera de Neutro (N)",
                    options = (neutralOptions.ifEmpty { placements }).map { it.id to it.label },
                    selectedId = neuId,
                    onSelected = { neuId = it }
                )
                OptionalEntityDropdown(
                    label = "Barra / Bornera de Tierra (PE)",
                    options = (peOptions.ifEmpty { placements }).map { it.id to it.label },
                    selectedId = peId,
                    onSelected = { peId = it }
                )
                OptionalEntityDropdown(
                    label = "Canalización de salida hacia ambiente",
                    options = conduits.map { it.id to "${it.name} (${ConduitType.fromName(it.conduitType).shortLabel})" },
                    selectedId = conduitId,
                    onSelected = { conduitId = it }
                )
                OutlinedTextField(
                    value = outLabel,
                    onValueChange = { outLabel = it },
                    label = { Text("Etiqueta de salida") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = secL,
                        onValueChange = { secL = it },
                        label = { Text("Secc. L") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = secN,
                        onValueChange = { secN = it },
                        label = { Text("Secc. N") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = secPe,
                        onValueChange = { secPe = it },
                        label = { Text("Secc. PE") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones de salida") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    existing.copy(
                        protectionPlacementId = protId,
                        neutralPlacementId = neuId,
                        pePlacementId = peId,
                        outputConduitId = conduitId,
                        outputTerminalLabel = outLabel.trim(),
                        phaseSectionMm2 = secL.trim(),
                        neutralSectionMm2 = secN.trim(),
                        peSectionMm2 = secPe.trim(),
                        notes = notes.trim()
                    )
                )
            }) { Text("Guardar salida") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionalEntityDropdown(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String?,
    onSelected: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedText = options.firstOrNull { it.first == selectedId }?.second ?: "Sin asignar"
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Sin asignar") },
                onClick = { onSelected(null); expanded = false }
            )
            options.forEach { (id, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = { onSelected(id); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConduitEditorDialog(
    projectId: String,
    existing: ConduitEntity?,
    circuits: List<CircuitEntity>,
    rooms: List<RoomEntity>,
    points: List<ElectricalPointEntity> = emptyList(),
    defaultCircuitId: String? = null,
    defaultExitPlacementId: String? = null,
    defaultDestRoomId: String? = null,
    onSave: (ConduitEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(ConduitType.fromName(existing?.conduitType ?: ConduitType.CANERIA.name)) }
    var material by remember { mutableStateOf(existing?.material ?: "PVC rígido / corrugado (a confirmar)") }
    var diameter by remember { mutableStateOf(existing?.diameterOrSize ?: "") }
    var innerArea by remember { mutableStateOf(if ((existing?.innerAreaMm2 ?: 0.0) > 0) existing!!.innerAreaMm2.toString() else "") }
    var lengthM by remember { mutableStateOf(if ((existing?.lengthM ?: 0.0) > 0) existing!!.lengthM.toString() else "") }
    var condCount by remember { mutableStateOf(if ((existing?.conductorCount ?: 0) > 0) existing!!.conductorCount.toString() else "") }
    var condOuterArea by remember { mutableStateOf(if ((existing?.conductorOuterAreaMm2 ?: 0.0) > 0) existing!!.conductorOuterAreaMm2.toString() else "") }
    var bends by remember { mutableStateOf(if ((existing?.bendsCount ?: 0) > 0) existing!!.bendsCount.toString() else "0") }
    var circuitId by remember { mutableStateOf(existing?.circuitId ?: defaultCircuitId) }
    var originRoomId by remember { mutableStateOf(existing?.originRoomId) }
    var destRoomId by remember { mutableStateOf(existing?.destRoomId ?: defaultDestRoomId) }
    var branches by remember { mutableStateOf(existing?.branchesNote ?: "") }
    var routeNotes by remember { mutableStateOf(existing?.routeNotes ?: "") }
    var routeSegments by remember {
        mutableStateOf(existing?.routeSegments().orEmpty())
    }
    var newSegKind by remember { mutableStateOf(ConduitRouteSegmentKind.TRAMO) }
    var newSegLabel by remember { mutableStateOf("") }
    var newSegLen by remember { mutableStateOf("") }
    var selectedPointIds by remember {
        mutableStateOf(existing?.linkedPointIds()?.toSet().orEmpty())
    }

    val draft = ConduitEntity(
        id = existing?.id ?: UUID.randomUUID().toString(),
        projectId = projectId,
        circuitId = circuitId,
        conduitType = type.name,
        name = name.trim(),
        material = material.trim(),
        diameterOrSize = diameter.trim(),
        innerAreaMm2 = innerArea.replace(',', '.').toDoubleOrNull() ?: 0.0,
        lengthM = lengthM.replace(',', '.').toDoubleOrNull() ?: 0.0,
        conductorCount = condCount.toIntOrNull() ?: 0,
        conductorOuterAreaMm2 = condOuterArea.replace(',', '.').toDoubleOrNull() ?: 0.0,
        originRoomId = originRoomId,
        destRoomId = destRoomId,
        bendsCount = bends.toIntOrNull() ?: 0,
        branchesNote = branches.trim(),
        routeNotes = routeNotes.trim(),
        routeSegmentsJson = ConduitRouteCodec.encode(routeSegments),
        exitPlacementId = existing?.exitPlacementId ?: defaultExitPlacementId
    ).withLinkedPointIds(selectedPointIds)
    val occupancy = calculateConduitOccupancy(draft)
    val extra = ElectroHomeThemeExtras.colors
    val candidatePoints = remember(points, circuitId, destRoomId) {
        val byCircuit = if (!circuitId.isNullOrBlank()) points.filter { it.circuitId == circuitId } else emptyList()
        val byRoom = if (!destRoomId.isNullOrBlank()) points.filter { it.roomId == destRoomId } else emptyList()
        (byCircuit + byRoom + points).distinctBy { it.id }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nueva canalización externa" else "Editar canalización") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre / Código * (ej. Cañería C1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ConduitType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.shortLabel) })
                    }
                }
                OutlinedTextField(
                    value = material,
                    onValueChange = { material = it },
                    label = { Text("Material") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = diameter,
                        onValueChange = { diameter = it },
                        label = { Text("Diám./Medida") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lengthM,
                        onValueChange = { lengthM = it },
                        label = { Text("Long. (m)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = innerArea,
                        onValueChange = { innerArea = it },
                        label = { Text("Área int. mm²") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = condCount,
                        onValueChange = { condCount = it },
                        label = { Text("N° cond.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = condOuterArea,
                        onValueChange = { condOuterArea = it },
                        label = { Text("Área cond.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(color = extra.infoBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${occupancy.status.label}: ${occupancy.message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.info,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                OptionalEntityDropdown(
                    label = "Circuito vinculado",
                    options = circuits.map { it.id to "${it.code} · ${it.name}" },
                    selectedId = circuitId,
                    onSelected = { circuitId = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        OptionalEntityDropdown(
                            label = "Origen",
                            options = rooms.map { it.id to it.name },
                            selectedId = originRoomId,
                            onSelected = { originRoomId = it }
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        OptionalEntityDropdown(
                            label = "Destino",
                            options = rooms.map { it.id to it.name },
                            selectedId = destRoomId,
                            onSelected = { destRoomId = it }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = bends,
                        onValueChange = { bends = it },
                        label = { Text("Cambios dir.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = branches,
                        onValueChange = { branches = it },
                        label = { Text("Derivaciones") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                OutlinedTextField(
                    value = routeNotes,
                    onValueChange = { routeNotes = it },
                    label = { Text("Recorrido / Observaciones") },
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text(
                    "Recorrido: tramos, cajas de paso y derivaciones (${routeSegments.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                routeSegments.forEach { seg ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${seg.kind.shortLabel}: ${seg.label}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                if (seg.lengthM > 0.0) {
                                    Text("${seg.lengthM} m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { routeSegments = routeSegments.filterNot { it.id == seg.id } }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Quitar tramo", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConduitRouteSegmentKind.entries.forEach { k ->
                        FilterChip(selected = newSegKind == k, onClick = { newSegKind = k }, label = { Text(k.shortLabel) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newSegLabel,
                        onValueChange = { newSegLabel = it },
                        label = { Text("Etiqueta tramo/caja") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = newSegLen,
                        onValueChange = { newSegLen = it },
                        label = { Text("m") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.6f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        val lbl = newSegLabel.trim().ifBlank { "${newSegKind.shortLabel} ${routeSegments.size + 1}" }
                        val len = newSegLen.replace(',', '.').toDoubleOrNull() ?: 0.0
                        routeSegments = routeSegments + ConduitRouteSegment(UUID.randomUUID().toString(), newSegKind, lbl, len)
                        if (len > 0.0 && (lengthM.replace(',', '.').toDoubleOrNull() ?: 0.0) == 0.0) {
                            lengthM = String.format(Locale.US, "%.1f", routeSegments.sumOf { it.lengthM })
                        }
                        newSegLabel = ""
                        newSegLen = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Agregar ${newSegKind.shortLabel.lowercase(Locale.getDefault())}")
                }
                if (candidatePoints.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        "Puntos eléctricos vinculados (${selectedPointIds.size}/${candidatePoints.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        candidatePoints.forEach { pt ->
                            val isLinked = pt.id in selectedPointIds
                            FilterChip(
                                selected = isLinked,
                                onClick = {
                                    selectedPointIds = if (isLinked) selectedPointIds - pt.id else selectedPointIds + pt.id
                                },
                                label = { Text("${pt.name} (${pt.pointType})") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onSave(draft.copy(fillPercent = occupancy.fillPercent)) }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

/**
 * Vista B: Instalación eléctrica integrada desde los mismos registros SQLite.
 * Muestra el flujo completo: TABLERO → C1 → Protección / L / N / PE → Canalización → Puntos del ambiente.
 */
@Composable
fun InstallationOverviewPanel(
    board: BoardEntity?,
    circuitRows: List<PanelCircuitRow>,
    conduits: List<ConduitEntity>,
    rooms: List<RoomEntity>,
    points: List<ElectricalPointEntity>,
    onAddConduit: () -> Unit,
    onEditConduit: (ConduitEntity) -> Unit,
    onDeleteConduit: (String) -> Unit,
    onOpenCircuits: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val extra = ElectroHomeThemeExtras.colors
    val roomById = remember(rooms) { rooms.associateBy { it.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(color = cs.surface, shape = RoundedCornerShape(14.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Vista de instalación vinculada", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${board?.name ?: "Sin tablero"} · ${rooms.size} amb. · ${points.size} puntos · ${circuitRows.size} circuitos · ${conduits.size} canalizaciones",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenCircuits) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Circuitos")
                        }
                        Button(onClick = onAddConduit) {
                            Icon(Icons.Outlined.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Canalización")
                        }
                    }
                }
            }
        }

        item {
            Text("Recorrido: Tablero → Circuito → Canalización → Puntos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }

        items(circuitRows, key = { it.circuit.id }) { row ->
            val pointById = remember(points) { points.associateBy { it.id } }
            val explicitPoints = row.outputConduit?.linkedPointIds()?.mapNotNull(pointById::get).orEmpty()
            val shownPoints = (explicitPoints + row.linkedPoints).distinctBy { it.id }
            val segs = row.outputConduit?.routeSegments().orEmpty()
            Surface(color = cs.surface, shape = RoundedCornerShape(12.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${board?.name ?: "Tablero"} → ${row.protectionPlacement?.label ?: "Prot. pend."} → ${row.outputPlacement?.label ?: "Salida pend."} → ${row.circuit.code}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${row.circuit.name} · L:${if (row.hasLConnection) "OK" else "pend."} · N:${if (row.hasNConnection) "OK" else "pend."} · PE:${if (row.hasPeConnection) "OK" else "pend."}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        "Canalización: ${row.outputConduit?.let { "${it.name} (${it.diameterOrSize.ifBlank { "diám. s/d" }}, ${it.lengthM} m)" } ?: "Sin vincular"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.outputConduit != null) cs.primary else extra.warning
                    )
                    if (segs.isNotEmpty()) {
                        Text(
                            "Recorrido: ${segs.joinToString(" → ") { "${it.kind.shortLabel}: ${it.label}" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Text(
                        "Destino: ${row.roomNames.joinToString(", ").ifBlank { "Sin ambiente" }} · " +
                            if (shownPoints.isEmpty()) "0 puntos vinculados"
                            else shownPoints.joinToString(", ") { "${it.name} (${it.pointType})" },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Canalizaciones externas (${conduits.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }

        if (conduits.isEmpty()) {
            item {
                Surface(color = extra.infoBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Todavía no hay cañerías, conductos, bandejas o cajas registradas. Tocá «Canalización» para crearlas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.info,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        } else {
            items(conduits, key = { it.id }) { c ->
                val occ = calculateConduitOccupancy(c)
                Surface(color = cs.surface, shape = RoundedCornerShape(12.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Cable, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${c.name} · ${ConduitType.fromName(c.conduitType).shortLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${c.material} · ${c.diameterOrSize.ifBlank { "medida s/d" }} · ${c.lengthM} m · ${c.conductorCount} cond.",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                "${c.originRoomId?.let(roomById::get)?.name ?: "Tablero"} → ${c.destRoomId?.let(roomById::get)?.name ?: "Destino s/d"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Text("${occ.status.label}: ${occ.message}", style = MaterialTheme.typography.labelSmall, color = extra.info)
                        }
                        IconButton(onClick = { onEditConduit(c) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Editar canalización")
                        }
                        IconButton(onClick = { onDeleteConduit(c.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar canalización", tint = cs.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanelValidationSummaryDialog(
    rules: List<ValidationRuleRecord>,
    earthingScheme: EarthingScheme,
    onEarthingSchemeChange: (EarthingScheme) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extra = ElectroHomeThemeExtras.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Validaciones e integridad eléctrica") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Esquema de conexión a tierra:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EarthingScheme.entries.forEach { scheme ->
                        FilterChip(
                            selected = earthingScheme == scheme,
                            onClick = { onEarthingSchemeChange(scheme) },
                            label = { Text(scheme.name.replace('_', '-')) }
                        )
                    }
                }
                HorizontalDivider()
                rules.forEach { rule ->
                    val (bg, fg, icon) = when (rule.status) {
                        ValidationRuleStatus.CONFORME -> Triple(extra.successBg, extra.success, Icons.Outlined.CheckCircle)
                        ValidationRuleStatus.NO_CONFORME -> Triple(extra.errorBg, cs.error, Icons.Outlined.ErrorOutline)
                        ValidationRuleStatus.ADVERTENCIA -> Triple(extra.warningBg, extra.warning, Icons.Outlined.WarningAmber)
                        else -> Triple(extra.infoBg, extra.info, Icons.Outlined.Info)
                    }
                    Surface(color = bg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${rule.id} · ${rule.title} (${rule.status.label})", style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.Bold)
                                Text(rule.message, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                                Text("Acción: ${rule.correction}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}
