package com.example.automation

import com.example.data.local.AutomationDeviceEntity
import com.example.data.local.AutomationRuleEntity

enum class AutomationMedium(val label: String) {
    CABLEADA("Cableada"),
    INALAMBRICA("Inalámbrica"),
    INTEROPERABLE("Interoperable (sobre IP / Thread)")
}

enum class AutomationProtocol(val label: String, val medium: AutomationMedium) {
    KNX("KNX", AutomationMedium.CABLEADA),
    RS485("RS-485", AutomationMedium.CABLEADA),
    MODBUS_RTU("Modbus RTU", AutomationMedium.CABLEADA),
    MODBUS_TCP("Modbus TCP", AutomationMedium.CABLEADA),
    ETHERNET("Ethernet IP", AutomationMedium.CABLEADA),
    DALI("DALI", AutomationMedium.CABLEADA),
    WIFI("Wi-Fi", AutomationMedium.INALAMBRICA),
    ZIGBEE("Zigbee", AutomationMedium.INALAMBRICA),
    ZWAVE("Z-Wave", AutomationMedium.INALAMBRICA),
    THREAD("Thread", AutomationMedium.INALAMBRICA),
    BLE("Bluetooth LE", AutomationMedium.INALAMBRICA),
    MATTER("Matter", AutomationMedium.INTEROPERABLE);

    companion object {
        fun fromName(value: String): AutomationProtocol =
            entries.firstOrNull { it.name == value } ?: ZIGBEE
    }
}

enum class MatterTransport(val label: String) {
    WIFI_ETHERNET("Matter sobre Wi-Fi / Ethernet"),
    THREAD("Matter sobre Thread");

    companion object {
        fun fromName(value: String): MatterTransport? =
            entries.firstOrNull { it.name == value }
    }
}

/**
 * Decoupled adapter contract prepared for Etapa 7 external integrations
 * (Home Assistant, KNX, Modbus, Zigbee, Matter, manufacturer APIs).
 * Version 1.0 models, documents, and simulates locally only — no physical device control.
 */
interface SmartHomeAdapterContract {
    val adapterId: String
    val protocol: AutomationProtocol
    val isLiveConnected: Boolean
    suspend fun testConnection(): Result<String>
}

data class SimulationContext(
    val isNight: Boolean = true,
    val motionDetected: Boolean = true,
    val waterLeakDetected: Boolean = false,
    val doorOpen: Boolean = false,
    val luminosityLux: Int = 15,
    val powerWatts: Double = 3200.0,
    val powerLimitWatts: Double = 3000.0,
    val internetAvailable: Boolean = false
)

data class SimulationStepResult(
    val ruleId: String,
    val ruleName: String,
    val triggered: Boolean,
    val conditionPassed: Boolean,
    val executedAction: String,
    val trace: String,
    val offlineSafeNote: String
)

data class CompatibilityIssue(
    val deviceName: String,
    val severity: String,
    val message: String
)

object AutomationSimulator {

    fun simulateAll(
        rules: List<AutomationRuleEntity>,
        context: SimulationContext
    ): List<SimulationStepResult> {
        return rules.filter { it.enabled }.map { rule ->
            val triggered = when (rule.triggerType.uppercase()) {
                "MOVIMIENTO", "PRESENCIA" -> context.motionDetected
                "FUGA", "INUNDACION" -> context.waterLeakDetected
                "PUERTA", "APERTURA" -> context.doorOpen
                "LUMINOSIDAD" -> context.luminosityLux < 40
                "CONSUMO" -> context.powerWatts > context.powerLimitWatts
                else -> true
            }
            val condLower = rule.conditionSummary.lowercase()
            val conditionPassed = when {
                condLower.contains("noche") -> context.isNight
                condLower.contains("día") || condLower.contains("dia") -> !context.isNight
                condLower.contains("luminosidad") -> context.luminosityLux < 40
                condLower.isBlank() -> true
                else -> true
            }
            val willRun = triggered && conditionPassed
            val timerText = if (rule.timerSeconds > 0) " (temporizador ${rule.timerSeconds}s)" else ""
            val executed = if (willRun) "${rule.actionCommand}$timerText" else "Sin acción (condiciones no cumplidas)"
            val trace = "DISPARADOR(${rule.triggerType}: ${if (triggered) "ACTIVO" else "INACTIVO"}) → " +
                "CONDICIÓN(${if (conditionPassed) "OK" else "NO"}) → " +
                "ACCIÓN($executed)" +
                if (rule.exceptionNote.isNotBlank()) " · Excepción: ${rule.exceptionNote}" else ""

            val offlineNote = if (!context.internetAvailable) {
                "Simulación sin Internet: ${rule.safeFallback}"
            } else {
                "Estado seguro previsto: ${rule.safeFallback}"
            }
            SimulationStepResult(
                ruleId = rule.id,
                ruleName = rule.name,
                triggered = triggered,
                conditionPassed = conditionPassed,
                executedAction = executed,
                trace = trace,
                offlineSafeNote = offlineNote
            )
        }
    }

    fun checkCompatibility(devices: List<AutomationDeviceEntity>): List<CompatibilityIssue> {
        val issues = mutableListOf<CompatibilityIssue>()
        devices.forEach { d ->
            if (d.protocol == AutomationProtocol.MATTER.name && d.matterTransport.isBlank()) {
                issues.add(
                    CompatibilityIssue(
                        deviceName = d.name,
                        severity = "Advertencia",
                        message = "Matter no es una radio independiente: seleccioná transporte (Wi-Fi/Ethernet o Thread)."
                    )
                )
            }
            if (!d.manualOverride) {
                issues.add(
                    CompatibilityIssue(
                        deviceName = d.name,
                        severity = "Advertencia",
                        message = "Sin control manual declarado. Las funciones críticas deben permitir operación local ante fallas."
                    )
                )
            }
            if (d.safeState.isBlank()) {
                issues.add(
                    CompatibilityIssue(
                        deviceName = d.name,
                        severity = "Advertencia",
                        message = "Falta definir el estado seguro ante pérdida de energía, red o controlador."
                    )
                )
            }
        }
        return issues
    }
}
