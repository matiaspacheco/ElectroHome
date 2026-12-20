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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CatalogComponentEntity
import com.example.domain.model.ComponentFamily
import com.example.domain.model.MountingType
import com.example.ui.components.GuidedTipCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.viewmodel.CatalogOriginFilter
import com.example.ui.viewmodel.CatalogUiState
import java.util.UUID

@Composable
fun CatalogScreen(
    state: CatalogUiState,
    isGuidedMode: Boolean,
    onSearchChange: (String) -> Unit,
    onFamilySelect: (ComponentFamily?) -> Unit,
    onOriginFilterSelect: (CatalogOriginFilter) -> Unit,
    onSaveComponent: (CatalogComponentEntity) -> Unit,
    onDuplicateAsCustom: (String) -> Unit,
    onDeleteComponent: (String) -> Unit,
    onUpdateFamilyAliases: (ComponentFamily, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var detailItem by remember { mutableStateOf<CatalogComponentEntity?>(null) }
    var editingItem by remember { mutableStateOf<CatalogComponentEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAliasDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<CatalogComponentEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ElectricCyan,
                contentColor = Color(0xFF041D30),
                modifier = Modifier.testTag("catalog_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Crear componente personalizado")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Catálogo Eléctrico",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${state.components.size} ficha(s) local(es) · Genéricos identificados",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showAliasDialog = true },
                            modifier = Modifier.testTag("catalog_alias_button")
                        ) {
                            Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Alias")
                        }
                    }

                    if (isGuidedMode) {
                        GuidedTipCard(
                            title = "Buscá también por alias configurables",
                            body = "Probá buscar \"botineras\" para encontrar borneras y repartidores. Todo ítem sin marca real está etiquetado como GENÉRICO."
                        )
                    }

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Buscar componente, modelo o alias (ej: botineras)…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotBlank()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CatalogOriginFilter.entries, key = { it.name }) { origin ->
                            FilterChip(
                                selected = state.originFilter == origin,
                                onClick = { onOriginFilterSelect(origin) },
                                label = { Text(origin.label) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedFamily == null,
                                onClick = { onFamilySelect(null) },
                                label = { Text("Todas las familias") }
                            )
                        }
                        items(ComponentFamily.entries, key = { it.name }) { family ->
                            FilterChip(
                                selected = state.selectedFamily == family,
                                onClick = {
                                    onFamilySelect(if (state.selectedFamily == family) null else family)
                                },
                                label = { Text(family.shortLabel) }
                            )
                        }
                    }
                }

                if (state.filteredComponents.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Sin componentes coincidentes",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Cambiá los filtros o creá un componente personalizado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.filteredComponents, key = { it.id }) { item ->
                            CatalogItemCard(
                                item = item,
                                onClick = { detailItem = item }
                            )
                        }
                    }
                }
            }
        }
    }

    if (detailItem != null) {
        val current = detailItem!!
        CatalogDetailDialog(
            item = current,
            onDismiss = { detailItem = null },
            onEdit = {
                detailItem = null
                editingItem = current
            },
            onDuplicate = {
                detailItem = null
                onDuplicateAsCustom(current.id)
            },
            onDelete = {
                detailItem = null
                itemToDelete = current
            }
        )
    }

    if (showCreateDialog || editingItem != null) {
        CatalogEditorDialog(
            existing = editingItem,
            onDismiss = {
                showCreateDialog = false
                editingItem = null
            },
            onSave = { entity ->
                onSaveComponent(entity)
                showCreateDialog = false
                editingItem = null
            }
        )
    }

    if (showAliasDialog) {
        FamilyAliasEditorDialog(
            components = state.components,
            onDismiss = { showAliasDialog = false },
            onSave = { family, csv ->
                onUpdateFamilyAliases(family, csv)
                showAliasDialog = false
            }
        )
    }

    if (itemToDelete != null) {
        val target = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("¿Eliminar componente?") },
            text = { Text("Se quitará \"${target.name}\" del catálogo local.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteComponent(target.id)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CatalogItemCard(
    item: CatalogComponentEntity,
    onClick: () -> Unit
) {
    val extra = ElectroHomeThemeExtras.colors
    val family = ComponentFamily.fromName(item.family)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("catalog_item_${item.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extra.subtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${family.shortLabel} · ${item.manufacturer}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (item.dinModules > 0) {
                        Surface(
                            color = extra.electricalBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${item.dinModules}M",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.electricalAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        color = if (item.isCustom) extra.successBg else extra.warningBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (item.isCustom) "CUSTOM" else "GENÉRICO",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isCustom) extra.success else extra.warning,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            val specs = buildList {
                if (item.poles > 0) add("${item.poles}P")
                if (item.ratedCurrentA > 0) add("${formatCleanNumber(item.ratedCurrentA)}A")
                if (item.curveType.isNotBlank()) add("Curva ${item.curveType}")
                if (item.differentialMa > 0) add("${item.differentialMa}mA")
                if (item.breakingCapacityKa > 0) add("${formatCleanNumber(item.breakingCapacityKa)}kA")
                if (item.admissibleSectionMm2.isNotBlank()) add(item.admissibleSectionMm2)
            }.joinToString(" · ")
            if (specs.isNotBlank()) {
                Text(
                    text = specs,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (item.searchAliases.isNotBlank()) {
                Text(
                    text = "Alias: ${item.searchAliases}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CatalogDetailDialog(
    item: CatalogComponentEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(item.description, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                CatalogSpecRow("Familia", ComponentFamily.fromName(item.family).label)
                CatalogSpecRow("Fabricante", item.manufacturer)
                CatalogSpecRow("Modelo", item.model)
                CatalogSpecRow("Montaje", MountingType.fromName(item.mountingType).label)
                if (item.dinModules > 0) CatalogSpecRow("Ancho DIN", "${item.dinModules} módulo(s)")
                if (item.poles > 0) CatalogSpecRow("Polos", "${item.poles}P")
                if (item.ratedCurrentA > 0) CatalogSpecRow("Corriente nominal", "${formatCleanNumber(item.ratedCurrentA)} A")
                if (item.voltageV > 0) CatalogSpecRow("Tensión", "${item.voltageV} V")
                if (item.curveType.isNotBlank()) CatalogSpecRow("Curva", item.curveType)
                if (item.differentialMa > 0) CatalogSpecRow("Sensibilidad", "${item.differentialMa} mA")
                if (item.breakingCapacityKa > 0) CatalogSpecRow("Poder de corte", "${formatCleanNumber(item.breakingCapacityKa)} kA")
                if (item.admissibleSectionMm2.isNotBlank()) CatalogSpecRow("Sección admisible", item.admissibleSectionMm2)
                if (item.widthMm > 0 || item.heightMm > 0) {
                    CatalogSpecRow("Dimensiones", "${formatCleanNumber(item.widthMm)}×${formatCleanNumber(item.heightMm)}×${formatCleanNumber(item.depthMm)} mm")
                }
                if (item.declaredStandard.isNotBlank()) CatalogSpecRow("Norma declarada", item.declaredStandard)
                if (item.compatibilities.isNotBlank()) CatalogSpecRow("Compatibilidades", item.compatibilities)
                if (item.searchAliases.isNotBlank()) CatalogSpecRow("Alias búsqueda", item.searchAliases)
                CatalogSpecRow("Fuente", item.sourceInfo)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clonar")
                }
                Button(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("Eliminar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogEditorDialog(
    existing: CatalogComponentEntity?,
    onDismiss: () -> Unit,
    onSave: (CatalogComponentEntity) -> Unit
) {
    var family by remember { mutableStateOf(ComponentFamily.fromName(existing?.family ?: ComponentFamily.TERMOMAGNETICO.name)) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var manufacturer by remember { mutableStateOf(existing?.manufacturer ?: "") }
    var model by remember { mutableStateOf(existing?.model ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var poles by remember { mutableStateOf((existing?.poles ?: 2).toString()) }
    var currentA by remember { mutableStateOf(if ((existing?.ratedCurrentA ?: 0.0) > 0) formatCleanNumber(existing!!.ratedCurrentA) else "") }
    var voltageV by remember { mutableStateOf((existing?.voltageV ?: 230).toString()) }
    var curve by remember { mutableStateOf(existing?.curveType ?: "") }
    var diffMa by remember { mutableStateOf(if ((existing?.differentialMa ?: 0) > 0) existing!!.differentialMa.toString() else "") }
    var breakingKa by remember { mutableStateOf(if ((existing?.breakingCapacityKa ?: 0.0) > 0) formatCleanNumber(existing!!.breakingCapacityKa) else "") }
    var dinModules by remember { mutableStateOf((existing?.dinModules ?: 2).toString()) }
    var section by remember { mutableStateOf(existing?.admissibleSectionMm2 ?: "") }
    var sourceInfo by remember { mutableStateOf(existing?.sourceInfo ?: "") }
    var aliases by remember { mutableStateOf(existing?.searchAliases ?: "") }
    var isGeneric by remember { mutableStateOf(existing?.isGeneric ?: true) }
    var familyExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo componente" else "Editar componente") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = familyExpanded,
                    onExpandedChange = { familyExpanded = it }
                ) {
                    OutlinedTextField(
                        value = family.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Familia") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = familyExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = familyExpanded,
                        onDismissRequest = { familyExpanded = false }
                    ) {
                        ComponentFamily.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    family = option
                                    familyExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manufacturer, onValueChange = { manufacturer = it }, label = { Text("Fabricante") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dinModules, onValueChange = { dinModules = it.filter(Char::isDigit) }, label = { Text("Mód. DIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = poles, onValueChange = { poles = it.filter(Char::isDigit) }, label = { Text("Polos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = currentA, onValueChange = { currentA = it }, label = { Text("In (A)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = curve, onValueChange = { curve = it }, label = { Text("Curva") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = diffMa, onValueChange = { diffMa = it.filter(Char::isDigit) }, label = { Text("Sens. mA") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = breakingKa, onValueChange = { breakingKa = it }, label = { Text("kA") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = voltageV, onValueChange = { voltageV = it.filter(Char::isDigit) }, label = { Text("Tensión (V)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Sección admisible") }, singleLine = true)
                OutlinedTextField(value = aliases, onValueChange = { aliases = it }, label = { Text("Alias de búsqueda (separados por coma)") }, singleLine = true)
                OutlinedTextField(value = sourceInfo, onValueChange = { sourceInfo = it }, label = { Text("Fuente técnica / documento") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isGeneric, onCheckedChange = { isGeneric = it })
                    Text("Marcar como componente GENÉRICO", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = (existing ?: CatalogComponentEntity(
                        id = UUID.randomUUID().toString(),
                        family = family.name,
                        name = name
                    )).copy(
                        family = family.name,
                        name = name,
                        manufacturer = manufacturer,
                        model = model,
                        description = description,
                        poles = poles.toIntOrNull() ?: 0,
                        ratedCurrentA = currentA.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        voltageV = voltageV.toIntOrNull() ?: 0,
                        curveType = curve,
                        differentialMa = diffMa.toIntOrNull() ?: 0,
                        breakingCapacityKa = breakingKa.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        dinModules = dinModules.toIntOrNull() ?: 0,
                        admissibleSectionMm2 = section,
                        sourceInfo = sourceInfo,
                        searchAliases = aliases,
                        isGeneric = isGeneric,
                        isCustom = true
                    )
                    onSave(entity)
                },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FamilyAliasEditorDialog(
    components: List<CatalogComponentEntity>,
    onDismiss: () -> Unit,
    onSave: (ComponentFamily, String) -> Unit
) {
    var selectedFamily by remember { mutableStateOf(ComponentFamily.BORNERA) }
    var expanded by remember { mutableStateOf(false) }
    val currentAliases = remember(selectedFamily, components) {
        components.filter { it.family == selectedFamily.name }
            .flatMap { it.searchAliases.split(",") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    }
    var aliasesInput by remember(selectedFamily, currentAliases) { mutableStateOf(currentAliases) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar alias de búsqueda") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Agregá términos locales o sinónimos separados por coma (ej.: \"botineras\" para Borneras).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedFamily.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Familia") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ComponentFamily.entries.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.label) },
                                onClick = {
                                    selectedFamily = f
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = aliasesInput,
                    onValueChange = { aliasesInput = it },
                    label = { Text("Alias (coma)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedFamily, aliasesInput) }) { Text("Guardar alias") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CatalogSpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.58f)
        )
    }
}

fun formatCleanNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
