package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.automation.AutomationProtocol
import com.example.automation.AutomationSimulator
import com.example.automation.MatterTransport
import com.example.automation.SimulationContext
import com.example.data.local.AutomationDeviceEntity
import com.example.data.local.AutomationRuleEntity
import com.example.ui.components.GuidedTipCard
import com.example.ui.components.SafetyDisclaimerBanner
import com.example.ui.theme.AutomationTurquoise
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.viewmodel.WorkspaceUiState
import java.util.UUID

private val deviceCategories = listOf("SENSOR", "ACTUADOR", "ILUMINACION", "CLIMA_MOTOR", "CONTROLADOR", "GATEWAY", "ENERGIA", "SEGURIDAD")
private val triggerTypes = listOf("MOVIMIENTO", "PRESENCIA", "FUGA", "PUERTA", "LUMINOSIDAD", "CONSUMO", "HORARIO")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationScreen(
    state: WorkspaceUiState,
    isGuidedMode: Boolean,
    onBack: () -> Unit,
    onCreateProject: () -> Unit,
    onSaveDevice: (AutomationDeviceEntity) -> Unit,
    onDeleteDevice: (String) -> Unit,
    onSaveRule: (AutomationRuleEntity) -> Unit,
    onToggleRule: (AutomationRuleEntity) -> Unit,
    onDuplicateRule: (AutomationRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    BackHandler { onBack() }
    val extra = ElectroHomeThemeExtras.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDevice by remember { mutableStateOf(false) }
    var showAddRule by remember { mutableStateOf(false) }

    // Local simulator toggles
    var simNight by remember { mutableStateOf(true) }
    var simMotion by remember { mutableStateOf(true) }
    var simLeak by remember { mutableStateOf(false) }
    var simDoor by remember { mutableStateOf(false) }
    var simInternet by remember { mutableStateOf(false) }

    val activeProject = state.activeProject
    val simResults = remember(state.automationRules, simNight, simMotion, simLeak, simDoor, simInternet) {
        AutomationSimulator.simulateAll(
            state.automationRules,
            SimulationContext(
                isNight = simNight,
                motionDetected = simMotion,
                waterLeakDetected = simLeak,
                doorOpen = simDoor,
                internetAvailable = simInternet
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Domótica")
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
            if (activeProject != null && selectedTab in 0..1) {
                FloatingActionButton(
                    onClick = { if (selectedTab == 0) showAddDevice = true else showAddRule = true },
                    containerColor = AutomationTurquoise,
                    contentColor = Color(0xFF042620),
                    modifier = Modifier.testTag("automation_fab_add")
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
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = extra.automationAccent, modifier = Modifier.size(56.dp))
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
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Dispositivos", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Reglas (${state.automationRules.size})", maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Simulador", maxLines = 1) })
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
                            title = "Diseño y simulación local (v1.0)",
                            body = "Modelá sensores, actuadores y reglas con protocolos cableados (KNX, RS-485, Modbus, Ethernet, DALI) o inalámbricos (Wi-Fi, Zigbee, Z-Wave, Thread, BLE, Matter). No controla equipos físicos reales."
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (state.compatibilityIssues.isNotEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = extra.warningBg,
                                    border = BorderStroke(1.dp, extra.warning.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = extra.warning, modifier = Modifier.size(18.dp))
                                            Text("Avisos de compatibilidad y seguridad (${state.compatibilityIssues.size})", style = MaterialTheme.typography.labelLarge, color = extra.warning)
                                        }
                                        state.compatibilityIssues.forEach { issue ->
                                            Text("• ${issue.deviceName}: ${issue.message}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }

                        // Topology separation summary card (Potencia vs Señales vs Comunicación)
                        item {
                            val wiredCount = state.automationDevices.count { AutomationProtocol.fromName(it.protocol).medium.name == "CABLEADA" }
                            val wirelessCount = state.automationDevices.count { AutomationProtocol.fromName(it.protocol).medium.name == "INALAMBRICA" }
                            val matterCount = state.automationDevices.count { it.protocol == AutomationProtocol.MATTER.name }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = extra.automationBg
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Topología separada (Potencia · Señal · Comunicaciones)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = extra.automationAccent)
                                    Text(
                                        "Cableados: $wiredCount · Inalámbricos: $wirelessCount · Matter (sobre IP/Thread): $matterCount",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (state.automationDevices.isEmpty()) {
                            item {
                                Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                                    Text(
                                        "Todavía no cargaste dispositivos domóticos. Tocá + para agregar sensores, actuadores DIN, relés, persianas, válvulas o gateways.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        } else {
                            items(state.automationDevices, key = { it.id }) { dev ->
                                val proto = AutomationProtocol.fromName(dev.protocol)
                                val icon = when (dev.category) {
                                    "SENSOR" -> Icons.Rounded.Sensors
                                    "GATEWAY", "CONTROLADOR" -> Icons.Rounded.Router
                                    else -> Icons.Rounded.SettingsInputComponent
                                }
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
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(extra.automationBg, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = null, tint = extra.automationAccent, modifier = Modifier.size(22.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(dev.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            val transport = if (dev.protocol == AutomationProtocol.MATTER.name && dev.matterTransport.isNotBlank()) {
                                                " (${MatterTransport.fromName(dev.matterTransport)?.label ?: dev.matterTransport})"
                                            } else ""
                                            Text(
                                                "${dev.category} · ${proto.label}$transport · ${proto.medium.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "Estado seguro: ${dev.safeState.ifBlank { "No definido" }} · Manual: ${if (dev.manualOverride) "Sí" else "NO"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteDevice(dev.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar dispositivo", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (state.automationRules.isEmpty()) {
                            item {
                                Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                                    Text(
                                        "No hay automatizaciones creadas. Ejemplo: si es de noche y hay movimiento, encender luz del pasillo al 70%.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        } else {
                            items(state.automationRules, key = { it.id }) { rule ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(rule.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Switch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule) })
                                        }
                                        Text(
                                            "DISPARADOR: ${rule.triggerType} → COND.: ${rule.conditionSummary} → ACCIÓN: ${rule.actionCommand}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            "Falla/Offline: ${rule.safeFallback}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { onDuplicateRule(rule) }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Duplicar")
                                            }
                                            TextButton(onClick = { onDeleteRule(rule.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, extra.subtleBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = extra.automationAccent)
                                        Text("Condiciones de simulación local", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    SimToggleRow("Es de noche", simNight) { simNight = it }
                                    SimToggleRow("Movimiento detectado", simMotion) { simMotion = it }
                                    SimToggleRow("Fuga de agua detectada", simLeak) { simLeak = it }
                                    SimToggleRow("Puerta abierta", simDoor) { simDoor = it }
                                    SimToggleRow("Internet disponible", simInternet) { simInternet = it }
                                }
                            }
                        }

                        if (simResults.isEmpty()) {
                            item {
                                Text(
                                    "Activá o creá al menos una regla para ver su traza de simulación local.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(simResults, key = { it.ruleId }) { res ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (res.triggered && res.conditionPassed) extra.successBg else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.subtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(res.ruleName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(res.trace, style = MaterialTheme.typography.bodySmall)
                                        Text(res.offlineSafeNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                item { SafetyDisclaimerBanner(text = "La primera versión modela, documenta y simula domótica localmente. No controla dispositivos físicos reales ni presume compatibilidad por marca o protocolo.") }
            }
        }
    }

    if (showAddDevice && activeProject != null) {
        AddAutomationDeviceDialog(
            projectId = activeProject.id,
            onDismiss = { showAddDevice = false },
            onSave = {
                onSaveDevice(it)
                showAddDevice = false
            }
        )
    }

    if (showAddRule && activeProject != null) {
        AddAutomationRuleDialog(
            projectId = activeProject.id,
            onDismiss = { showAddRule = false },
            onSave = {
                onSaveRule(it)
                showAddRule = false
            }
        )
    }
}

@Composable
private fun SimToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAutomationDeviceDialog(
    projectId: String,
    onDismiss: () -> Unit,
    onSave: (AutomationDeviceEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("SENSOR") }
    var protocol by remember { mutableStateOf(AutomationProtocol.ZIGBEE) }
    var matterTransport by remember { mutableStateOf(MatterTransport.WIFI_ETHERNET) }
    var powerSupply by remember { mutableStateOf("220VAC / 24VDC") }
    var safeState by remember { mutableStateOf("Apagado / estado seguro local") }
    var manualOverride by remember { mutableStateOf(true) }
    var catExp by remember { mutableStateOf(false) }
    var protoExp by remember { mutableStateOf(false) }
    var matterExp by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo dispositivo domótico") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre *") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = catExp, onExpandedChange = { catExp = it }) {
                    OutlinedTextField(value = category, onValueChange = {}, readOnly = true, label = { Text("Categoría") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExp) }, modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = catExp, onDismissRequest = { catExp = false }) {
                        deviceCategories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { category = c; catExp = false }) }
                    }
                }
                ExposedDropdownMenuBox(expanded = protoExp, onExpandedChange = { protoExp = it }) {
                    OutlinedTextField(value = "${protocol.label} (${protocol.medium.label})", onValueChange = {}, readOnly = true, label = { Text("Protocolo") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(protoExp) }, modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = protoExp, onDismissRequest = { protoExp = false }) {
                        AutomationProtocol.entries.forEach { p -> DropdownMenuItem(text = { Text("${p.label} — ${p.medium.label}") }, onClick = { protocol = p; protoExp = false }) }
                    }
                }
                if (protocol == AutomationProtocol.MATTER) {
                    ExposedDropdownMenuBox(expanded = matterExp, onExpandedChange = { matterExp = it }) {
                        OutlinedTextField(value = matterTransport.label, onValueChange = {}, readOnly = true, label = { Text("Transporte Matter") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(matterExp) }, modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable))
                        ExposedDropdownMenu(expanded = matterExp, onDismissRequest = { matterExp = false }) {
                            MatterTransport.entries.forEach { t -> DropdownMenuItem(text = { Text(t.label) }, onClick = { matterTransport = t; matterExp = false }) }
                        }
                    }
                }
                OutlinedTextField(value = powerSupply, onValueChange = { powerSupply = it }, label = { Text("Alimentación") }, singleLine = true)
                OutlinedTextField(value = safeState, onValueChange = { safeState = it }, label = { Text("Estado seguro ante falla") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = manualOverride, onCheckedChange = { manualOverride = it })
                    Text("Permite control manual local", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AutomationDeviceEntity(
                            id = UUID.randomUUID().toString(),
                            projectId = projectId,
                            name = name,
                            category = category,
                            deviceType = category,
                            protocol = protocol.name,
                            matterTransport = if (protocol == AutomationProtocol.MATTER) matterTransport.name else "",
                            powerSupply = powerSupply,
                            safeState = safeState,
                            manualOverride = manualOverride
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
private fun AddAutomationRuleDialog(
    projectId: String,
    onDismiss: () -> Unit,
    onSave: (AutomationRuleEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var triggerType by remember { mutableStateOf("MOVIMIENTO") }
    var condition by remember { mutableStateOf("Si es de noche") }
    var action by remember { mutableStateOf("Encender luz al 70%") }
    var timerSec by remember { mutableStateOf("0") }
    var trigExp by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva automatización") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre de la regla *") }, placeholder = { Text("Ej: Luz nocturna pasillo") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = trigExp, onExpandedChange = { trigExp = it }) {
                    OutlinedTextField(value = triggerType, onValueChange = {}, readOnly = true, label = { Text("DISPARADOR") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(trigExp) }, modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable))
                    ExposedDropdownMenu(expanded = trigExp, onDismissRequest = { trigExp = false }) {
                        triggerTypes.forEach { t -> DropdownMenuItem(text = { Text(t) }, onClick = { triggerType = t; trigExp = false }) }
                    }
                }
                OutlinedTextField(value = condition, onValueChange = { condition = it }, label = { Text("CONDICIONES") }, singleLine = true)
                OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("ACCIÓN") }, singleLine = true)
                OutlinedTextField(value = timerSec, onValueChange = { timerSec = it.filter(Char::isDigit) }, label = { Text("Temporizador (seg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AutomationRuleEntity(
                            id = UUID.randomUUID().toString(),
                            projectId = projectId,
                            name = name,
                            triggerType = triggerType,
                            conditionSummary = condition,
                            actionCommand = action,
                            timerSeconds = timerSec.toIntOrNull() ?: 0
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
