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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CatalogComponentEntity
import com.example.domain.model.ComponentFamily
import com.example.domain.model.ComponentVisualGuide
import com.example.domain.model.PanelCatalogCategory
import com.example.domain.model.TerminalAnchor
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.TerminalDirection
import com.example.domain.model.WireType
import com.example.ui.components.TechnicalComponentIllustration
import com.example.ui.theme.ElectroHomeThemeExtras

/**
 * Beginner-friendly visual catalog picker with 8 structured categories, search bar,
 * technical schematic illustrations, real specs, and preview-before-add modal.
 */
@Composable
fun VisualCatalogPickerDialog(
    items: List<CatalogComponentEntity>,
    onDismiss: () -> Unit,
    onAddToBoard: (CatalogComponentEntity) -> Unit
) {
    val extra = ElectroHomeThemeExtras.colors
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(PanelCatalogCategory.TODAS) }
    var previewItem by remember { mutableStateOf<CatalogComponentEntity?>(null) }

    val filtered = remember(query, selectedCategory, items) {
        val q = query.trim().lowercase()
        items.filter { item ->
            val catMatch = selectedCategory == PanelCatalogCategory.TODAS ||
                PanelCatalogCategory.forItem(item) == selectedCategory
            if (!catMatch) return@filter false
            if (q.isEmpty()) true
            else {
                item.name.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.searchAliases.lowercase().contains(q) ||
                    ComponentFamily.fromName(item.family).label.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Catálogo visual de tablero", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Tocá una tarjeta para ver su vista previa y explicación",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar catálogo")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar (ej: térmica, diferencial, fusible)…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visual_catalog_search")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(PanelCatalogCategory.entries, key = { it.name }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.shortLabel, maxLines = 1) }
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No se encontraron componentes en esta categoría.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            val guide = ComponentVisualGuide.guideFor(item.family)
                            val cat = PanelCatalogCategory.forItem(item)
                            val canMountDin = item.dinModules > 0
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { previewItem = item }
                                    .testTag("catalog_card_${item.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, extra.subtleBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        TechnicalComponentIllustration(
                                            family = item.family,
                                            poles = item.poles.coerceAtLeast(1),
                                            moduleWidth = item.dinModules.coerceAtLeast(1),
                                            isGeneric = item.isGeneric,
                                            modifier = Modifier.size(width = 74.dp, height = 84.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = extra.electricalBg,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = cat.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = extra.electricalAccent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (canMountDin) {
                                                    Surface(
                                                        color = extra.panelBg,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "${item.dinModules}M DIN",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = extra.panelAccent,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = guide.shortDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            // Real technical specs summary
                                            val specs = buildList {
                                                if (item.poles > 0) add("${item.poles}P")
                                                if (item.ratedCurrentA > 0) add("${formatCleanNumber(item.ratedCurrentA)}A")
                                                if (item.curveType.isNotBlank()) add("Curva ${item.curveType}")
                                                if (item.differentialMa > 0) add("${item.differentialMa}mA")
                                                if (item.isGeneric) add("Genérico ilustrativo")
                                            }.joinToString(" · ")
                                            if (specs.isNotBlank()) {
                                                Text(
                                                    text = specs,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { previewItem = item },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Vista previa", maxLines = 1)
                                        }
                                        if (canMountDin) {
                                            Button(
                                                onClick = { onAddToBoard(item) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("catalog_add_${item.id}")
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Agregar", maxLines = 1)
                                            }
                                        }
                                    }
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

    if (previewItem != null) {
        val current = previewItem!!
        ComponentPreviewDialog(
            item = current,
            customTerminals = emptyList(),
            canAddToBoard = current.dinModules > 0,
            onDismiss = { previewItem = null },
            onAddToBoard = {
                onAddToBoard(current)
                previewItem = null
            }
        )
    }
}

/**
 * Enlarged preview dialog explaining a component visually and simply ("¿Para qué sirve?"),
 * showing its terminal anchor positions and real catalog specifications.
 */
@Composable
fun ComponentPreviewDialog(
    item: CatalogComponentEntity,
    customTerminals: List<TerminalAnchor>,
    canAddToBoard: Boolean,
    onDismiss: () -> Unit,
    onAddToBoard: () -> Unit
) {
    val extra = ElectroHomeThemeExtras.colors
    val guide = ComponentVisualGuide.guideFor(item.family)
    val family = ComponentFamily.fromName(item.family)
    val anchors = remember(item, customTerminals) {
        if (customTerminals.isNotEmpty()) customTerminals
        else if (item.dinModules > 0) TerminalAnchorDefaults.forFamily(item.family, item.poles.coerceAtLeast(1), item.dinModules.coerceAtLeast(1))
        else emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${family.label} · ${if (item.isGeneric) "Representación esquemática genérica" else item.manufacturer}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TechnicalComponentIllustration(
                    family = item.family,
                    poles = item.poles.coerceAtLeast(1),
                    moduleWidth = item.dinModules.coerceAtLeast(1),
                    isGeneric = item.isGeneric,
                    showTerminalPreview = anchors.isNotEmpty(),
                    terminals = anchors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                )

                Surface(
                    color = extra.automationBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = extra.automationAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "¿Para qué sirve?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = extra.automationAccent
                            )
                        }
                        Text(
                            text = guide.whatIsItFor,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = extra.subtleBorder)

                Text("Características técnicas disponibles", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                PreviewSpecRow("Módulos DIN", if (item.dinModules > 0) "${item.dinModules} módulo(s)" else "Montaje libre / auxiliar")
                if (item.poles > 0) PreviewSpecRow("Polos", "${item.poles}P")
                if (item.ratedCurrentA > 0) PreviewSpecRow("Corriente nominal", "${formatCleanNumber(item.ratedCurrentA)} A")
                if (item.voltageV > 0) PreviewSpecRow("Tensión", "${item.voltageV} V")
                if (item.curveType.isNotBlank()) PreviewSpecRow("Curva de disparo", item.curveType)
                if (item.differentialMa > 0) PreviewSpecRow("Sensibilidad", "${item.differentialMa} mA")
                if (item.breakingCapacityKa > 0) PreviewSpecRow("Poder de corte", "${formatCleanNumber(item.breakingCapacityKa)} kA")
                if (item.admissibleSectionMm2.isNotBlank()) PreviewSpecRow("Sección borne", item.admissibleSectionMm2)
                PreviewSpecRow("Fabricante", if (item.isGeneric) "Genérico (ilustrativo sin marca)" else item.manufacturer)

                if (anchors.isNotEmpty()) {
                    HorizontalDivider(color = extra.subtleBorder)
                    Text("Puntos de conexión (${anchors.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = guide.connectionSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        anchors.forEach { term ->
                            val dir = TerminalDirection.fromName(term.direction)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(Color(dir.badgeHex), CircleShape)
                                )
                                Text(
                                    text = "${term.name} (${dir.label})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (canAddToBoard) {
                Button(onClick = onAddToBoard) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Agregar al tablero")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun PreviewSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Concise 7-step interactive beginner guide for assembling an electrical panel.
 */
@Composable
fun PanelEditorGuideDialog(onDismiss: () -> Unit) {
    val extra = ElectroHomeThemeExtras.colors
    val steps = remember {
        listOf(
            "1. Agregar un dispositivo" to "Tocá \"Agregar\" en la barra inferior, filtrá por categoría o buscá por nombre y revisá la vista previa antes de incorporarlo.",
            "2. Ubicarlo en el tablero" to "En modo \"Mover\", arrastrá el dispositivo sobre el riel DIN o usá las flechas de precisión en la tarjeta inferior.",
            "3. Ajustar sus puntos de conexión" to "Seleccioná un componente y activá \"Editar bornes\". Arrastrá cada círculo de borne por separado para hacerlo coincidir exactamente con la ilustración. Los demás puntos no se mueven.",
            "4. Conectar dos dispositivos" to "Seleccioná el equipo origen, tocá \"Conectar\" y luego tocá el equipo destino. Elegí el borne exacto de salida y entrada.",
            "5. Elegir la sección del conductor" to "Usá el desplegable de sección (0,75 a 120 mm² o personalizada). Si vinculás un circuito real, verás alertas y datos pendientes honestos.",
            "6. Revisar las conexiones" to "Tocá directamente una línea en el tablero (o el ícono de cables arriba) para editar su sección, color o circuito sin afectar otras líneas.",
            "7. Guardar el tablero" to "Todos los cambios (bornes, secciones, conexiones y posiciones) se guardan automáticamente en SQLite local."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guía rápida del editor", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                steps.forEach { (title, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                HorizontalDivider(color = extra.subtleBorder)
                Text("Leyenda de colores de conductores", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WireType.entries.forEach { wire ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(Color(wire.hexColor), CircleShape)
                            )
                            Text(wire.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Entendido") }
        }
    )
}
