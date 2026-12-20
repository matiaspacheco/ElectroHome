package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.DateFormatUtil
import com.example.data.local.ProjectEntity
import com.example.domain.model.ExperienceMode
import com.example.domain.model.ProjectProgressCalculator
import com.example.domain.model.SupplyType
import com.example.ui.components.BrandWordmark
import com.example.ui.components.CircularProgressBadge
import com.example.ui.components.DemoTagChip
import com.example.ui.components.GuidedTipCard
import com.example.ui.components.ProjectStatusBadge
import com.example.ui.components.SafetyDisclaimerBanner
import com.example.ui.components.StagePill
import com.example.ui.theme.AutomationTurquoise
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.viewmodel.MainUiState

@Composable
fun HomeScreen(
    state: MainUiState,
    onCreateProject: () -> Unit,
    onLoadDemoProject: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenProjectDetail: (String) -> Unit,
    onOpenElectrical: () -> Unit,
    onOpenPanel: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenDocs: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    val activeProject = state.activeProject
    val activeProgress = remember(activeProject) {
        activeProject?.let { ProjectProgressCalculator.evaluate(it) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Gradient Top Header + Hero Smart Home Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(extra.headerStart, extra.headerEnd)
                            ),
                            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandWordmark(
                            appName = state.preferences.appDisplayName,
                            textColor = Color.White,
                            accentColor = ElectricCyan
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenAbout,
                                modifier = Modifier.testTag("home_about_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "Acerca de la aplicación",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.settings_button_desc),
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (state.preferences.experienceMode == ExperienceMode.GUIADO) {
                            "Bienvenido · Modo Guiado"
                        } else {
                            "Panel de Ingeniería · Modo Técnico"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan.copy(alpha = 0.92f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Hero Smart Home Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                onClick = {
                                    if (activeProject != null) onOpenProjectDetail(activeProject.id)
                                    else onCreateProject()
                                }
                            )
                            .testTag("home_hero_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF0A1D35)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_smart_home_hero),
                                contentDescription = stringResource(R.string.hero_image_desc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0x22081426),
                                                Color(0x88081426),
                                                Color(0xE8081426)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (activeProject != null) "Proyecto activo" else "Comenzá tu primer proyecto",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan
                                    )
                                    if (activeProject?.isDemo == true) {
                                        DemoTagChip()
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeProject?.name ?: "Crear proyecto eléctrico",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (activeProject != null) {
                                                val loc = listOf(activeProject.locality, activeProject.province)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(", ")
                                                val supply = SupplyType.fromName(activeProject.supplyType).label
                                                "$supply · ${activeProject.voltage}V · ${loc.ifBlank { activeProject.country }}"
                                            } else {
                                                "Guardado local offline en SQLite · Sin servidor"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = AutomationTurquoise,
                                        shape = CircleShape
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (activeProject != null) {
                                                    Icons.AutoMirrored.Rounded.ArrowForward
                                                } else {
                                                    Icons.Rounded.Add
                                                },
                                                contentDescription = if (activeProject != null) "Abrir proyecto" else "Crear proyecto",
                                                tint = Color(0xFF04221C),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Primary CTA Row inside header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreateProject,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_create_project_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = Color(0xFF041C2E)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nuevo Proyecto", fontWeight = FontWeight.Bold)
                        }
                        if (state.projects.isEmpty()) {
                            OutlinedButton(
                                onClick = onLoadDemoProject,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_load_demo_button"),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Cargar DEMO")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenProjects,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_all_projects_button"),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Todos (${state.projects.size})")
                            }
                        }
                    }
                }
            }

            // Guided Mode tip
            if (state.preferences.experienceMode == ExperienceMode.GUIADO) {
                item {
                    GuidedTipCard(
                        title = "Versión 1.0 completa · 100% offline",
                        body = "Todos los módulos están activos en SQLite local: Instalación eléctrica y cálculos, Tablero DIN interactivo, Catálogo (alias 'botineras'), Domótica con simulación e Informes PDF multipágina.",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // 2x2 Main Modules Grid (matching reference image!)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Módulos de diseño",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        StagePill(text = "v1.0 completa", isActive = true)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModuleTileCard(
                            title = "Instalación\nEléctrica",
                            subtitle = "Cargas, circuitos\ny protecciones",
                            stageLabel = "Activa",
                            icon = Icons.Rounded.Bolt,
                            backgroundColor = extra.electricalBg,
                            accentColor = extra.electricalAccent,
                            onClick = onOpenElectrical,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("module_electrical_card")
                        )
                        ModuleTileCard(
                            title = "Tablero\nEléctrico",
                            subtitle = "Diseño y\nconfiguración",
                            stageLabel = "Activa",
                            icon = Icons.Rounded.GridView,
                            backgroundColor = extra.panelBg,
                            accentColor = extra.panelAccent,
                            onClick = onOpenPanel,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("module_panel_card")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModuleTileCard(
                            title = "Domótica",
                            subtitle = "Cableada e\ninalámbrica",
                            stageLabel = "Activa",
                            icon = Icons.Rounded.Home,
                            backgroundColor = extra.automationBg,
                            accentColor = extra.automationAccent,
                            onClick = onOpenAutomation,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("module_automation_card")
                        )
                        ModuleTileCard(
                            title = "Documentación",
                            subtitle = "Planos, cálculos\ny PDF",
                            stageLabel = "Activa",
                            icon = Icons.Rounded.Description,
                            backgroundColor = extra.docsBg,
                            accentColor = extra.docsAccent,
                            onClick = onOpenDocs,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("module_docs_card")
                        )
                    }

                    // Secondary Quick Actions Row: Catálogo, Ajustes, Ayuda
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickChipCard(
                            label = "Catálogo",
                            sublabel = "Activa",
                            icon = Icons.Rounded.Inventory2,
                            onClick = onOpenCatalog,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_catalog_button")
                        )
                        QuickChipCard(
                            label = "Ajustes",
                            sublabel = "Tema / Backup",
                            icon = Icons.Rounded.Settings,
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                        QuickChipCard(
                            label = "Ayuda",
                            sublabel = "Guía rápida",
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            onClick = onOpenHelp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_help_button")
                        )
                    }
                }
            }

            // Active Project Summary Bar (100% real data!)
            if (activeProject != null && activeProgress != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenProjectDetail(activeProject.id) }
                            .testTag("home_summary_card"),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.subtleBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Resumen del Proyecto",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(onClick = { onOpenProjectDetail(activeProject.id) }) {
                                    Text("Ver detalle")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SummaryMetricBox(
                                    value = "${activeProgress.completedCount}/${activeProgress.totalCount}",
                                    label = "Datos base",
                                    accent = extra.electricalAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricBox(
                                    value = "${activeProject.voltage} V",
                                    label = SupplyType.fromName(activeProject.supplyType).label,
                                    accent = extra.panelAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricBox(
                                    value = "${activeProgress.percentage}%",
                                    label = "Ficha lista",
                                    accent = extra.success,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Recent Projects Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Proyectos recientes",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.projects.isNotEmpty()) {
                        TextButton(onClick = onOpenProjects) {
                            Text("Ver todos")
                        }
                    }
                }
            }

            if (state.recentProjects.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.subtleBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_projects_empty),
                                contentDescription = stringResource(R.string.empty_projects_desc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = "Todavía no tenés proyectos guardados",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Todo se guarda de forma real y offline en SQLite en este dispositivo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onCreateProject) {
                                    Text("Crear proyecto")
                                }
                                FilledTonalButton(onClick = onLoadDemoProject) {
                                    Text("Cargar DEMO")
                                }
                            }
                        }
                    }
                }
            } else {
                items(state.recentProjects, key = { it.id }) { project ->
                    RecentProjectCard(
                        project = project,
                        onClick = { onOpenProjectDetail(project.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            item {
                SafetyDisclaimerBanner(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun ModuleTileCard(
    title: String,
    subtitle: String,
    stageLabel: String,
    icon: ImageVector,
    backgroundColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(152.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        color = backgroundColor,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(accentColor.copy(alpha = 0.14f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(25.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = stageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun QuickChipCard(
    label: String,
    sublabel: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, extra.subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SummaryMetricBox(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecentProjectCard(
    project: ProjectEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    val progress = remember(project) { ProjectProgressCalculator.evaluate(project) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.subtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressBadge(percentage = progress.percentage, size = 48.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (project.isDemo) {
                        DemoTagChip()
                    }
                }
                val location = listOf(project.locality, project.province)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                Text(
                    text = "${SupplyType.fromName(project.supplyType).label} · ${project.voltage}V · ${location.ifBlank { project.country }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProjectStatusBadge(statusRaw = project.status)
                    Text(
                        text = DateFormatUtil.formatShortDate(project.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
