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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.data.repository.AppPreferences
import com.example.domain.model.ArgentinaProvinces
import com.example.domain.model.DwellingType
import com.example.domain.model.ExperienceMode
import com.example.domain.model.ProjectStatus
import com.example.domain.model.SupplyType
import com.example.ui.components.GuidedTipCard
import com.example.ui.components.InfoNoteRow
import com.example.ui.theme.ElectroHomeThemeExtras
import kotlinx.coroutines.delay
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectEditorScreen(
    existingProject: ProjectEntity?,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onSave: (project: ProjectEntity, silent: Boolean, onSaved: (ProjectEntity) -> Unit) -> Unit
) {
    val isNew = existingProject == null
    val stableId = remember(existingProject?.id) { existingProject?.id ?: UUID.randomUUID().toString() }
    val createdAt = remember(existingProject?.id) { existingProject?.createdAt ?: System.currentTimeMillis() }

    var name by remember(existingProject?.id) { mutableStateOf(existingProject?.name ?: "") }
    var clientName by remember(existingProject?.id) { mutableStateOf(existingProject?.clientName ?: "") }
    var address by remember(existingProject?.id) { mutableStateOf(existingProject?.address ?: "") }
    var locality by remember(existingProject?.id) {
        mutableStateOf(existingProject?.locality ?: preferences.defaultLocality)
    }
    var province by remember(existingProject?.id) {
        mutableStateOf(existingProject?.province ?: preferences.defaultProvince)
    }
    var country by remember(existingProject?.id) {
        mutableStateOf(existingProject?.country ?: "Argentina")
    }
    var dwellingType by remember(existingProject?.id) {
        mutableStateOf(DwellingType.fromName(existingProject?.dwellingType ?: DwellingType.CASA.name))
    }
    var floorsText by remember(existingProject?.id) {
        mutableStateOf((existingProject?.floors ?: 1).toString())
    }
    var supplyType by remember(existingProject?.id) {
        mutableStateOf(SupplyType.fromName(existingProject?.supplyType ?: SupplyType.MONOFASICO.name))
    }
    var voltageText by remember(existingProject?.id) {
        mutableStateOf((existingProject?.voltage ?: SupplyType.MONOFASICO.defaultVoltage).toString())
    }
    var frequencyText by remember(existingProject?.id) {
        mutableStateOf((existingProject?.frequency ?: 50).toString())
    }
    var utilityCompany by remember(existingProject?.id) {
        mutableStateOf(existingProject?.utilityCompany ?: preferences.defaultUtility)
    }
    var competentAuthority by remember(existingProject?.id) {
        mutableStateOf(existingProject?.competentAuthority ?: "")
    }
    var normReference by remember(existingProject?.id) {
        mutableStateOf(existingProject?.normReference ?: "AEA 90364 (edición a confirmar)")
    }
    var status by remember(existingProject?.id) {
        mutableStateOf(ProjectStatus.fromName(existingProject?.status ?: ProjectStatus.BORRADOR.name))
    }
    var notes by remember(existingProject?.id) { mutableStateOf(existingProject?.notes ?: "") }
    var isDemo by remember(existingProject?.id) { mutableStateOf(existingProject?.isDemo ?: false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var electricalError by remember { mutableStateOf<String?>(null) }
    var provinceExpanded by remember { mutableStateOf(false) }
    var dwellingExpanded by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }
    var autoSavedTick by remember { mutableIntStateOf(0) }
    var autoSaveEnabled by remember { mutableStateOf(!isNew) }
    var initialHydrated by remember { mutableStateOf(false) }

    val extra = ElectroHomeThemeExtras.colors

    fun buildEntity(): ProjectEntity? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            nameError = "Ingresá un nombre para el proyecto"
            return null
        }
        val voltageVal = voltageText.toIntOrNull()
        val freqVal = frequencyText.toIntOrNull()
        val floorsVal = floorsText.toIntOrNull()
        if (voltageVal == null || voltageVal !in 12..1000) {
            electricalError = "La tensión debe estar entre 12 V y 1000 V"
            return null
        }
        if (freqVal == null || freqVal !in 45..65) {
            electricalError = "La frecuencia debe estar entre 45 Hz y 65 Hz"
            return null
        }
        if (floorsVal == null || floorsVal !in 1..20) {
            electricalError = "La cantidad de plantas debe estar entre 1 y 20"
            return null
        }
        nameError = null
        electricalError = null
        return ProjectEntity(
            id = stableId,
            name = trimmedName,
            clientName = clientName,
            address = address,
            locality = locality,
            province = province,
            country = country,
            dwellingType = dwellingType.name,
            floors = floorsVal,
            supplyType = supplyType.name,
            voltage = voltageVal,
            frequency = freqVal,
            utilityCompany = utilityCompany,
            competentAuthority = competentAuthority,
            normReference = normReference,
            status = status.name,
            notes = notes,
            isDemo = isDemo,
            createdAt = createdAt,
            updatedAt = System.currentTimeMillis()
        )
    }

    // Debounced auto-save for existing projects to prevent losing work
    LaunchedEffect(
        name, clientName, address, locality, province, country,
        dwellingType, floorsText, supplyType, voltageText, frequencyText,
        utilityCompany, competentAuthority, normReference, status, notes
    ) {
        if (!initialHydrated) {
            initialHydrated = true
            return@LaunchedEffect
        }
        if (!autoSaveEnabled) return@LaunchedEffect
        delay(1200)
        val valid = buildEntity() ?: return@LaunchedEffect
        onSave(valid, true) {
            autoSavedTick++
        }
    }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isNew) "Nuevo Proyecto" else "Editar Proyecto",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (autoSavedTick > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = extra.success,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Autoguardado en SQLite",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.success
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_button_desc)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val entity = buildEntity() ?: return@IconButton
                            onSave(entity, false) { onBack() }
                        },
                        modifier = Modifier.testTag("editor_save_icon")
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.save)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (preferences.experienceMode == ExperienceMode.GUIADO) {
                    item {
                        GuidedTipCard(
                            title = "Cargá los datos base de la obra",
                            body = "El porcentaje de avance se calcula automáticamente según los campos que completes. La provincia y la distribuidora preparan el proyecto para las verificaciones normativas de la Etapa 4."
                        )
                    }
                }

                // Section 1: Identificación
                item {
                    EditorSectionCard(title = "Identificación del proyecto") {
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                if (nameError != null) nameError = null
                            },
                            label = { Text("Nombre del proyecto *") },
                            placeholder = { Text("Ej: Casa Familia Pérez") },
                            isError = nameError != null,
                            supportingText = nameError?.let { { Text(it) } },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_name_input")
                        )
                        OutlinedTextField(
                            value = clientName,
                            onValueChange = { clientName = it },
                            label = { Text("Cliente o titular") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_client_input")
                        )
                        ExposedDropdownMenuBox(
                            expanded = statusExpanded,
                            onExpandedChange = { statusExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = status.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Estado del proyecto") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = statusExpanded,
                                onDismissRequest = { statusExpanded = false }
                            ) {
                                ProjectStatus.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            status = option
                                            statusExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Ubicación y jurisdicción
                item {
                    EditorSectionCard(title = "Ubicación y jurisdicción") {
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Dirección (opcional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = locality,
                                onValueChange = { locality = it },
                                label = { Text("Localidad") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_locality_input")
                            )
                            OutlinedTextField(
                                value = country,
                                onValueChange = { country = it },
                                label = { Text("País") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        ExposedDropdownMenuBox(
                            expanded = provinceExpanded,
                            onExpandedChange = { provinceExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = province,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Provincia") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = provinceExpanded,
                                onDismissRequest = { provinceExpanded = false }
                            ) {
                                ArgentinaProvinces.all.forEach { prov ->
                                    DropdownMenuItem(
                                        text = { Text(prov) },
                                        onClick = {
                                            province = prov
                                            provinceExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        InfoNoteRow("San Juan es configurable como cualquier otra provincia; no se codifican exigencias sin fuente vigente.")
                    }
                }

                // Section 3: Inmueble y suministro eléctrico
                item {
                    EditorSectionCard(title = "Vivienda y suministro eléctrico") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ExposedDropdownMenuBox(
                                expanded = dwellingExpanded,
                                onExpandedChange = { dwellingExpanded = it },
                                modifier = Modifier.weight(1.3f)
                            ) {
                                OutlinedTextField(
                                    value = dwellingType.label,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Tipo de vivienda") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dwellingExpanded) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = dwellingExpanded,
                                    onDismissRequest = { dwellingExpanded = false }
                                ) {
                                    DwellingType.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.label) },
                                            onClick = {
                                                dwellingType = option
                                                dwellingExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = floorsText,
                                onValueChange = { floorsText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Plantas") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.7f)
                            )
                        }

                        Text(
                            text = "Tipo de suministro",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SupplyType.entries.forEach { option ->
                                FilterChip(
                                    selected = supplyType == option,
                                    onClick = {
                                        supplyType = option
                                        voltageText = option.defaultVoltage.toString()
                                        frequencyText = option.defaultFrequency.toString()
                                    },
                                    label = { Text("${option.label} (${option.defaultVoltage}V)") },
                                    modifier = Modifier.testTag("supply_chip_${option.name.lowercase()}")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = voltageText,
                                onValueChange = {
                                    voltageText = it.filter { ch -> ch.isDigit() }
                                    electricalError = null
                                },
                                label = { Text("Tensión (V)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = frequencyText,
                                onValueChange = {
                                    frequencyText = it.filter { ch -> ch.isDigit() }
                                    electricalError = null
                                },
                                label = { Text("Frecuencia (Hz)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (electricalError != null) {
                            Text(
                                text = electricalError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Section 4: Normativa y distribuidora
                item {
                    EditorSectionCard(title = "Distribuidora y marco normativo") {
                        OutlinedTextField(
                            value = utilityCompany,
                            onValueChange = { utilityCompany = it },
                            label = { Text("Distribuidora eléctrica") },
                            placeholder = { Text("Ej: Energía San Juan / EDESUR / EPEC") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (preferences.experienceMode == ExperienceMode.TECNICO) {
                            OutlinedTextField(
                                value = competentAuthority,
                                onValueChange = { competentAuthority = it },
                                label = { Text("Autoridad competente") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = normReference,
                            onValueChange = { normReference = it },
                            label = { Text("Normativa de referencia (editable)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Observaciones generales") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Save Button
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val entity = buildEntity() ?: return@Button
                            onSave(entity, false) { saved ->
                                autoSaveEnabled = true
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("editor_save_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isNew) "Crear y guardar en SQLite" else "Guardar cambios",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val extra = ElectroHomeThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, extra.subtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
