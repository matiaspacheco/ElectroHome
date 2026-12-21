package com.example.engineering

import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import kotlin.math.sqrt

enum class ValidationRuleStatus(val label: String) {
    CONFORME("Conforme"),
    NO_CONFORME("No conforme"),
    ADVERTENCIA("Advertencia"),
    NO_VERIFICADO("No verificado"),
    NO_APLICA("No aplica")
}

data class TraceableCalculation(
    val id: String,
    val title: String,
    val inputs: String,
    val formula: String,
    val units: String,
    val result: String,
    val assumptions: String,
    val limitations: String,
    val source: String,
    val isComplete: Boolean
)

data class TraceableValidationRule(
    val id: String,
    val title: String,
    val description: String,
    val status: ValidationRuleStatus,
    val source: String,
    val edition: String,
    val clause: String,
    val jurisdiction: String,
    val reason: String,
    val correctionHint: String,
    val reviewedBy: String = "Revisión profesional pendiente"
)

data class CircuitCalculationSummary(
    val circuit: CircuitEntity,
    val effectivePowerW: Double,
    val estimatedCurrentA: Double?,
    val voltageDropPercent: Double?,
    val missingData: List<String>
)

data class ElectricalAnalysisReport(
    val totalInstalledW: Double,
    val demandFactor: Double,
    val demandPowerW: Double,
    val totalEstimatedCurrentA: Double?,
    val circuitSummaries: List<CircuitCalculationSummary>,
    val calculations: List<TraceableCalculation>,
    val rules: List<TraceableValidationRule>
)

/**
 * Pure electrical calculation and traceable rule evaluator (strictly decoupled from UI).
 * NEVER invents ampacity tables, norm clauses, or automatic legal compliance claims.
 */
object ElectricalCalculator {
    private const val COPPER_CONDUCTIVITY_REF = 56.0 // m / (ohm * mm²), reference annealed copper 20°C

    fun estimateCurrentA(
        powerW: Double,
        voltageV: Int,
        phases: Int,
        powerFactor: Double
    ): Double {
        if (powerW <= 0.0 || voltageV <= 0 || powerFactor !in 0.1..1.0) return 0.0
        return if (phases == 3) {
            powerW / (sqrt(3.0) * voltageV * powerFactor)
        } else {
            powerW / (voltageV * powerFactor)
        }
    }

    fun analyze(
        project: ProjectEntity,
        rooms: List<RoomEntity>,
        points: List<ElectricalPointEntity>,
        circuits: List<CircuitEntity>,
        board: BoardEntity?,
        placements: List<BoardPlacementEntity>,
        demandFactor: Double = 0.8
    ): ElectricalAnalysisReport {
        val safeDemand = demandFactor.coerceIn(0.1, 1.0)
        val circuitSummaries = circuits.map { circuit ->
            val linkedPower = points
                .filter { it.circuitId == circuit.id }
                .sumOf { (it.powerW * it.quantity).coerceAtLeast(0.0) }
            val effectiveP = if (linkedPower > 0.0) linkedPower else circuit.powerW.coerceAtLeast(0.0)
            val missing = mutableListOf<String>()
            if (effectiveP <= 0.0) missing.add("Potencia prevista (W)")
            if (circuit.voltageV <= 0) missing.add("Tensión (V)")
            if (circuit.powerFactor <= 0.0 || circuit.powerFactor > 1.0) missing.add("Factor de potencia (0–1]")
            if (circuit.lengthM <= 0.0) missing.add("Longitud (m)")
            if (circuit.sectionMm2 <= 0.0) missing.add("Sección del conductor (mm²)")

            val currentA = if (effectiveP > 0.0 && circuit.voltageV > 0 && circuit.powerFactor in 0.1..1.0) {
                if (circuit.phases == 3) {
                    effectiveP / (sqrt(3.0) * circuit.voltageV * circuit.powerFactor)
                } else {
                    effectiveP / (circuit.voltageV * circuit.powerFactor)
                }
            } else null

            val dvPercent = if (currentA != null && circuit.lengthM > 0.0 && circuit.sectionMm2 > 0.0 && circuit.voltageV > 0) {
                val factor = if (circuit.phases == 3) sqrt(3.0) else 2.0
                val dvVolts = (factor * circuit.lengthM * currentA * circuit.powerFactor) /
                    (COPPER_CONDUCTIVITY_REF * circuit.sectionMm2)
                (dvVolts / circuit.voltageV) * 100.0
            } else null

            CircuitCalculationSummary(
                circuit = circuit,
                effectivePowerW = effectiveP,
                estimatedCurrentA = currentA,
                voltageDropPercent = dvPercent,
                missingData = missing
            )
        }

        val unassignedPointsW = points
            .filter { it.circuitId.isNullOrBlank() }
            .sumOf { (it.powerW * it.quantity).coerceAtLeast(0.0) }

        val totalInstalledW = circuitSummaries.sumOf { it.effectivePowerW } + unassignedPointsW
        val demandPowerW = totalInstalledW * safeDemand
        val projectPf = 0.9
        val totalCurrentA = if (demandPowerW > 0 && project.voltage > 0) {
            if (project.supplyType == "TRIFASICO") {
                demandPowerW / (sqrt(3.0) * project.voltage * projectPf)
            } else {
                demandPowerW / (project.voltage * projectPf)
            }
        } else null

        val calculations = buildList {
            add(
                TraceableCalculation(
                    id = "calc_total_power",
                    title = "Potencia total instalada",
                    inputs = "${circuits.size} circuito(s), ${points.size} punto(s) (${fmt(unassignedPointsW)} W sin circuito)",
                    formula = "P_total = Σ P_circuito + Σ P_puntos_sin_asignar",
                    units = "W",
                    result = if (totalInstalledW > 0) "${fmt(totalInstalledW)} W" else "Faltan cargas",
                    assumptions = "Se prioriza la suma de puntos vinculados cuando > 0 W; de lo contrario se toma la potencia declarada del circuito.",
                    limitations = "Cálculo preliminar de proyecto; verificar cargas reales en obra.",
                    source = "Física eléctrica básica / carga declarada por el usuario",
                    isComplete = totalInstalledW > 0
                )
            )
            add(
                TraceableCalculation(
                    id = "calc_demand_power",
                    title = "Potencia de demanda estimada",
                    inputs = "P_total = ${fmt(totalInstalledW)} W · Factor simultaneidad fs = ${fmt(safeDemand)}",
                    formula = "P_dem = P_total × fs",
                    units = "W",
                    result = if (demandPowerW > 0) "${fmt(demandPowerW)} W" else "Faltan datos",
                    assumptions = "Factor de simultaneidad configurable por el proyectista (no normativo automático).",
                    limitations = "Confirmar coeficientes de simultaneidad según AEA 90364 parte aplicable.",
                    source = "Criterio configurable por el proyectista",
                    isComplete = demandPowerW > 0
                )
            )
            add(
                TraceableCalculation(
                    id = "calc_total_current",
                    title = "Corriente total estimada (${project.supplyType})",
                    inputs = "P_dem = ${fmt(demandPowerW)} W · V = ${project.voltage} V · cosφ = $projectPf",
                    formula = if (project.supplyType == "TRIFASICO") "I = P_dem / (√3 × V × cosφ)" else "I = P_dem / (V × cosφ)",
                    units = "A",
                    result = totalCurrentA?.let { "${fmt(it)} A" } ?: "Faltan datos",
                    assumptions = "cosφ orientativo = 0,90; en trifásico asume carga equilibrada.",
                    limitations = "No reemplaza cálculo de corriente admisible ni verificación de desequilibrio de fases.",
                    source = "Electrotecnia general",
                    isComplete = totalCurrentA != null
                )
            )
            circuitSummaries.forEach { cs ->
                add(
                    TraceableCalculation(
                        id = "calc_dv_${cs.circuit.id}",
                        title = "Caída de tensión preliminar · ${cs.circuit.code} (${cs.circuit.name})",
                        inputs = "L=${fmt(cs.circuit.lengthM)} m · S=${fmt(cs.circuit.sectionMm2)} mm² · I=${cs.estimatedCurrentA?.let { fmt(it) } ?: "?"} A",
                        formula = if (cs.circuit.phases == 3) "ΔV% = (√3 × L × I × cosφ) / (56 × S × V) × 100" else "ΔV% = (2 × L × I × cosφ) / (56 × S × V) × 100",
                        units = "%",
                        result = cs.voltageDropPercent?.let { "${fmt(it)} %" } ?: "Faltan datos (${cs.missingData.joinToString(", ")})",
                        assumptions = "Solo componente resistiva con conductividad orientativa cobre 56 m/(Ω·mm²) a 20°C.",
                        limitations = "No incluye reactancia, temperatura de operación ni tabla normativa de caída máxima.",
                        source = "Cálculo preliminar orientativo — requiere verificación profesional",
                        isComplete = cs.voltageDropPercent != null
                    )
                )
            }
        }

        val rules = buildRules(project, rooms, points, circuits, circuitSummaries, board, placements, unassignedPointsW)

        return ElectricalAnalysisReport(
            totalInstalledW = totalInstalledW,
            demandFactor = safeDemand,
            demandPowerW = demandPowerW,
            totalEstimatedCurrentA = totalCurrentA,
            circuitSummaries = circuitSummaries,
            calculations = calculations,
            rules = rules
        )
    }

    private fun buildRules(
        project: ProjectEntity,
        rooms: List<RoomEntity>,
        points: List<ElectricalPointEntity>,
        circuits: List<CircuitEntity>,
        summaries: List<CircuitCalculationSummary>,
        board: BoardEntity?,
        placements: List<BoardPlacementEntity>,
        unassignedW: Double
    ): List<TraceableValidationRule> {
        val jurisdiction = listOf(project.locality, project.province, project.country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { "Jurisdicción no definida" }

        val boardValidation = board?.let { BoardGeometryValidator.validate(it, placements) }
        val incompleteCircuits = summaries.count { it.missingData.isNotEmpty() }

        return listOf(
            TraceableValidationRule(
                id = "RULE_JURISDICTION",
                title = "Jurisdicción y fuente normativa identificadas",
                description = "Verifica si el proyecto declara provincia, distribuidora y marco normativo de referencia.",
                status = when {
                    project.province.isBlank() || project.utilityCompany.isBlank() -> ValidationRuleStatus.ADVERTENCIA
                    project.normReference.contains("confirmar", ignoreCase = true) -> ValidationRuleStatus.NO_VERIFICADO
                    else -> ValidationRuleStatus.CONFORME
                },
                source = project.normReference.ifBlank { "Sin fuente declarada" },
                edition = "A confirmar por el profesional",
                clause = "Sin cláusula verificada",
                jurisdiction = jurisdiction,
                reason = if (project.utilityCompany.isBlank()) "Falta indicar distribuidora eléctrica local."
                else "Datos base cargados; falta confirmar edición vigente de la norma.",
                correctionHint = "Completá distribuidora y confirmá edición/cláusula aplicable en el proyecto."
            ),
            TraceableValidationRule(
                id = "RULE_BOARD_GEOMETRY",
                title = "Ocupación y límites del tablero DIN",
                description = "Control geométrico local sobre superposiciones y desbordes en el gabinete.",
                status = when {
                    board == null -> ValidationRuleStatus.NO_VERIFICADO
                    boardValidation!!.hasCriticalErrors -> ValidationRuleStatus.NO_CONFORME
                    boardValidation.occupancyPercent >= 80 -> ValidationRuleStatus.ADVERTENCIA
                    else -> ValidationRuleStatus.CONFORME
                },
                source = "Geometría interna de gabinete ElectroHome",
                edition = "v1.0 local",
                clause = "N/A (verificación física del editor)",
                jurisdiction = jurisdiction,
                reason = when {
                    board == null -> "No hay un tablero creado para este proyecto."
                    boardValidation!!.hasCriticalErrors -> boardValidation.warnings.joinToString(" ")
                    else -> "Ocupación actual: ${boardValidation.totalUsed}/${boardValidation.totalCapacity} mód. (${boardValidation.occupancyPercent}%)."
                },
                correctionHint = "Reubicá componentes superpuestos o ampliá la capacidad del gabinete."
            ),
            TraceableValidationRule(
                id = "RULE_UNASSIGNED_POINTS",
                title = "Puntos de utilización vinculados a circuitos",
                description = "Controla si todas las bocas/cargas declaradas pertenecen a un circuito.",
                status = when {
                    points.isEmpty() -> ValidationRuleStatus.NO_APLICA
                    unassignedW > 0 -> ValidationRuleStatus.ADVERTENCIA
                    else -> ValidationRuleStatus.CONFORME
                },
                source = "Consistencia de modelo local",
                edition = "v1.0 local",
                clause = "Sin cláusula verificada",
                jurisdiction = jurisdiction,
                reason = if (points.isEmpty()) "No se cargaron puntos de utilización."
                else if (unassignedW > 0) "Existen ${fmt(unassignedW)} W en puntos sin circuito asignado."
                else "Todos los puntos cargados están asociados a un circuito.",
                correctionHint = "Editá los puntos pendientes para vincularlos con su circuito correspondiente."
            ),
            TraceableValidationRule(
                id = "RULE_CIRCUIT_DATA",
                title = "Completitud de datos de circuitos",
                description = "Impide dar por válidos cálculos cuando faltan potencia, longitud o sección.",
                status = when {
                    circuits.isEmpty() -> ValidationRuleStatus.NO_VERIFICADO
                    incompleteCircuits > 0 -> ValidationRuleStatus.NO_VERIFICADO
                    else -> ValidationRuleStatus.CONFORME
                },
                source = "Control de integridad de entrada",
                edition = "v1.0 local",
                clause = "Sin cláusula verificada",
                jurisdiction = jurisdiction,
                reason = when {
                    circuits.isEmpty() -> "No hay circuitos registrados."
                    incompleteCircuits > 0 -> "$incompleteCircuits circuito(s) tienen datos esenciales faltantes."
                    else -> "Todos los circuitos tienen los datos mínimos para cálculo preliminar."
                },
                correctionHint = "Completá potencia, longitud y sección de cobre en cada circuito."
            ),
            TraceableValidationRule(
                id = "RULE_AMPACITY_PROTECTION",
                title = "Coordinación conductor–protección y selectividad",
                description = "Verificación de corrientes admisibles (Iz ≥ In ≥ Ib) según método de instalación y tablas normativas.",
                status = ValidationRuleStatus.NO_VERIFICADO,
                source = "AEA 90364 / IRAM / IEC (sin tabla embebida)",
                edition = "No cargada — no se inventan tablas",
                clause = "Requiere consulta oficial",
                jurisdiction = jurisdiction,
                reason = "Por política de seguridad no se incluyen tablas de corriente admisible inventadas ni no validadas.",
                correctionHint = "Verificá manualmente con la tabla oficial vigente de AEA 90364 y un profesional habilitado."
            )
        )
    }

    private fun fmt(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.US, "%.2f", value)
}
