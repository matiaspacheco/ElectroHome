package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.DateFormatUtil
import com.example.services.PdfReportGenerator
import com.example.services.PdfReportSections
import com.example.ui.components.ElectroHomeLogoBadge
import com.example.ui.components.SafetyDisclaimerBanner
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.viewmodel.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentationScreen(
    state: WorkspaceUiState,
    onBack: () -> Unit,
    onCreateProject: () -> Unit,
    onSavePdf: (sections: PdfReportSections, versionTag: String) -> Unit,
    onSharePdf: (sections: PdfReportSections, versionTag: String) -> Unit
) {
    BackHandler { onBack() }
    val extra = ElectroHomeThemeExtras.colors
    val activeProject = state.activeProject

    var versionTag by remember { mutableStateOf("Rev 1.0") }
    var incOverview by remember { mutableStateOf(true) }
    var incRooms by remember { mutableStateOf(true) }
    var incCircuits by remember { mutableStateOf(true) }
    var incBoard by remember { mutableStateOf(true) }
    var incMaterials by remember { mutableStateOf(true) }
    var incAutomation by remember { mutableStateOf(true) }
    var incValidations by remember { mutableStateOf(true) }

    val sections = PdfReportSections(
        includeOverview = incOverview,
        includeRoomsAndPoints = incRooms,
        includeCircuitsAndCalcs = incCircuits,
        includeBoardDiagram = incBoard,
        includeMaterialsBom = incMaterials,
        includeAutomation = incAutomation,
        includeValidations = incValidations
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Informe del Proyecto (PDF)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_button_desc))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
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
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = extra.docsAccent, modifier = Modifier.size(56.dp))
                    Text("Primero creá un proyecto", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onCreateProject) { Text("Crear proyecto") }
                }
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Report Preview Card (inspired by 4th phone screen in ElectroHome concept!)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.subtleBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ElectroHomeLogoBadge(size = 40.dp)
                                Column {
                                    Text("ElectroHome — Vista previa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(activeProject.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = extra.subtleBorder)
                            PreviewStatRow("Ambientes / Puntos", "${state.rooms.size} / ${state.points.size}")
                            PreviewStatRow("Circuitos cargados", "${state.circuits.size}")
                            PreviewStatRow(
                                "Tablero principal",
                                state.primaryBoard?.let { "${it.name} (${state.primaryBoardPlacements.size} elem., ${state.primaryBoardConnections.size} conex.)" } ?: "Sin tablero"
                            )
                            PreviewStatRow("Domótica", "${state.automationDevices.size} disp. · ${state.automationRules.size} reglas")
                            PreviewStatRow(
                                "Potencia instalada",
                                state.electricalReport?.let { "${formatCleanNumber(it.totalInstalledW)} W" } ?: "0 W"
                            )
                        }
                    }
                }

                // Section selector
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.subtleBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Secciones a incluir en el PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            OutlinedTextField(
                                value = versionTag,
                                onValueChange = { versionTag = it },
                                label = { Text("Etiqueta de versión del informe") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            SectionCheckRow("Portada y datos del proyecto", incOverview) { incOverview = it }
                            SectionCheckRow("Ambientes y puntos de utilización", incRooms) { incRooms = it }
                            SectionCheckRow("Tabla de circuitos y cálculos trazables", incCircuits) { incCircuits = it }
                            SectionCheckRow("Plano frontal del tablero y conexiones", incBoard) { incBoard = it }
                            SectionCheckRow("Listado consolidado de materiales", incMaterials) { incMaterials = it }
                            SectionCheckRow("Diseño domótico y automatizaciones", incAutomation) { incAutomation = it }
                            SectionCheckRow("Verificaciones, advertencias y no verificados", incValidations) { incValidations = it }
                        }
                    }
                }

                // Action buttons: Save PDF + Share PDF
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSavePdf(sections, versionTag.ifBlank { "Rev 1.0" }) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("docs_save_pdf_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar PDF")
                        }
                        OutlinedButton(
                            onClick = { onSharePdf(sections, versionTag.ifBlank { "Rev 1.0" }) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("docs_share_pdf_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir")
                        }
                    }
                }

                item {
                    SafetyDisclaimerBanner(text = PdfReportGenerator.MANDATORY_DISCLAIMER)
                }

                // Generated Documents History
                item {
                    Text(
                        text = "Historial de informes generados (${state.documents.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.documents.isEmpty()) {
                    item {
                        Text(
                            "Todavía no generaste un PDF para este proyecto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(state.documents, key = { it.id }) { doc ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extra.subtleBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${doc.title} · ${doc.versionTag}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${doc.pageCount} pág. · ${doc.byteSize / 1024} KB · ${DateFormatUtil.formatDateTime(doc.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(doc.sectionsCsv, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewStatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SectionCheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
