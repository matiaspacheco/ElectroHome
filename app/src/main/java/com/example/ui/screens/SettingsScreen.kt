package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.backup.ElectroHomeBackupPayload
import com.example.domain.model.ArgentinaProvinces
import com.example.domain.model.ExperienceMode
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onExperienceModeChange: (ExperienceMode) -> Unit,
    onSaveJurisdiction: (province: String, locality: String, utility: String) -> Unit,
    onExportFullBackup: () -> Unit,
    onImportBackup: () -> Unit,
    pendingRestore: ElectroHomeBackupPayload?,
    onConfirmRestore: (includePreferences: Boolean) -> Unit,
    onCancelRestore: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    val prefs = state.preferences

    var showJurisdictionDialog by remember { mutableStateOf(false) }
    var restorePrefsChecked by remember { mutableStateOf(true) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Configuración",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Preferencias guardadas localmente en SQLite",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Appearance / Theme Mode
            item {
                SettingsCard(
                    title = "Apariencia y tema",
                    icon = Icons.Rounded.Palette
                ) {
                    Text(
                        text = "La selección se mantiene al reiniciar la aplicación.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionChip(
                            label = "Claro",
                            icon = Icons.Rounded.LightMode,
                            selected = prefs.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f).testTag("theme_light_chip")
                        )
                        ThemeOptionChip(
                            label = "Oscuro",
                            icon = Icons.Rounded.DarkMode,
                            selected = prefs.themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeChange(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f).testTag("theme_dark_chip")
                        )
                        ThemeOptionChip(
                            label = "Auto",
                            icon = Icons.Rounded.PhoneAndroid,
                            selected = prefs.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f).testTag("theme_system_chip")
                        )
                    }
                }
            }

            // Experience Mode
            item {
                SettingsCard(
                    title = "Nivel de experiencia",
                    icon = Icons.Rounded.Tune
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExperienceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.experienceMode == mode,
                                onClick = { onExperienceModeChange(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f).testTag("exp_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = prefs.experienceMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Jurisdiction & Units
            item {
                SettingsCard(
                    title = "Jurisdicción y unidades por defecto",
                    icon = Icons.Rounded.Storage
                ) {
                    SettingsRow(
                        label = "País / Provincia",
                        value = "Argentina · ${prefs.defaultProvince}"
                    )
                    SettingsRow(
                        label = "Localidad",
                        value = prefs.defaultLocality.ifBlank { "Sin configurar" }
                    )
                    SettingsRow(
                        label = "Distribuidora",
                        value = prefs.defaultUtility.ifBlank { "A confirmar en cada obra" }
                    )
                    SettingsRow(label = "Unidades", value = prefs.units.label)
                    OutlinedButton(
                        onClick = { showJurisdictionDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Editar jurisdicción predeterminada")
                    }
                }
            }

            // Backups (Offline JSON via SAF)
            item {
                SettingsCard(
                    title = "Copias de seguridad locales (JSON)",
                    icon = Icons.Rounded.Storage
                ) {
                    Text(
                        text = "Base SQLite actual: ${state.projects.size} proyecto(s) almacenado(s). Exportá o restaurá un respaldo sin usar Internet ni permisos invasivos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportFullBackup,
                            modifier = Modifier.weight(1f).testTag("settings_export_backup")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Respaldar")
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier.weight(1f).testTag("settings_import_backup")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar")
                        }
                    }
                }
            }

            // Help, About & Build info
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extra.subtleBorder)
                ) {
                    Column {
                        NavigationSettingsRow(
                            title = "Ayuda y guía de uso",
                            subtitle = "Preguntas frecuentes, modo guiado y alcance normativo",
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            onClick = onOpenHelp,
                            modifier = Modifier.testTag("settings_help_row")
                        )
                        HorizontalDivider(color = extra.subtleBorder)
                        NavigationSettingsRow(
                            title = "Acerca de ${prefs.appDisplayName}",
                            subtitle = "Créditos, tecnologías, licencias y aviso de seguridad",
                            icon = Icons.Rounded.Info,
                            onClick = onOpenAbout,
                            modifier = Modifier.testTag("settings_about_row")
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Versión ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Compilación: ${BuildConfig.BUILD_DATE} · ID: ${BuildConfig.APPLICATION_ID}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showJurisdictionDialog) {
        var provInput by remember { mutableStateOf(prefs.defaultProvince) }
        var locInput by remember { mutableStateOf(prefs.defaultLocality) }
        var utilInput by remember { mutableStateOf(prefs.defaultUtility) }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showJurisdictionDialog = false },
            title = { Text("Jurisdicción predeterminada") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it }
                    ) {
                        OutlinedTextField(
                            value = provInput,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Provincia") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            ArgentinaProvinces.all.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p) },
                                    onClick = {
                                        provInput = p
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = locInput,
                        onValueChange = { locInput = it },
                        label = { Text("Localidad") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = utilInput,
                        onValueChange = { utilInput = it },
                        label = { Text("Distribuidora") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveJurisdiction(provInput, locInput, utilInput)
                        showJurisdictionDialog = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJurisdictionDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = onCancelRestore,
            title = { Text("Confirmar restauración") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Se encontró un respaldo válido (esquema v${pendingRestore.schemaVersion}) con ${pendingRestore.projects.size} proyecto(s) y ${pendingRestore.history.size} registro(s) de historial."
                    )
                    if (pendingRestore.preferences.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { restorePrefsChecked = !restorePrefsChecked }
                        ) {
                            Checkbox(
                                checked = restorePrefsChecked,
                                onCheckedChange = { restorePrefsChecked = it }
                            )
                            Text("Restaurar también preferencias (${pendingRestore.preferences.size})")
                        }
                    }
                    Text(
                        "Los proyectos con igual identificador se actualizarán con la versión del respaldo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onConfirmRestore(restorePrefsChecked) }) {
                    Text("Restaurar ahora")
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    val extra = ElectroHomeThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.subtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
        modifier = modifier
    )
}

@Composable
private fun SettingsRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.6f)
        )
    }
}

@Composable
private fun NavigationSettingsRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
    }
}
