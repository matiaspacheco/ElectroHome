package com.example.domain.model

import com.example.data.local.BoardCircuitLinkEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.RoomEntity
import com.example.engineering.ValidationRuleStatus
import java.util.Locale

data class ValidationRuleRecord(
    val id: String,
    val title: String,
    val status: ValidationRuleStatus,
    val inputs: String,
    val method: String,
    val message: String,
    val correction: String,
    val reference: String = "AEA 90364 / IRAM (edición y cláusulas a confirmar)"
)

/**
 * 10 zonas configurables dentro del tablero eléctrico para organizar protecciones, barras,
 * borneras y salidas hacia canalizaciones externas.
 */
enum class PanelZone(
    val shortLabel: String,
    val label: String,
    val defaultRowHint: Int,
    val badgeColorHex: Long
) {
    ENTRADA_ALIM("1. Acometida", "Entrada de alimentación", 0, 0xFF475569L),
    PROTECCION_GENERAL("2. General", "Protección general", 0, 0xFF1565C0L),
    SOBRETENSIONES_DPS("3. DPS", "Protección sobretensiones (DPS)", 0, 0xFF7C3AEDL),
    DIFERENCIAL("4. Diferencial", "Protección diferencial (ID)", 0, 0xFF008F7AL),
    DIST_FASE("5. Barra L", "Distribución de fase (L)", 0, 0xFFE53935L),
    DIST_NEUTRO("6. Barra N", "Distribución de neutro (N)", 1, 0xFF1E88E5L),
    DIST_PE("7. Barra PE", "Distribución de tierra (PE)", 1, 0xFF2E9E45L),
    PROTECCIONES_CIRCUITO("8. Circuitos", "Protecciones de circuitos", 1, 0xFF0284C7L),
    BORNERAS_SALIDA("9. Borneras", "Borneras de salida", 1, 0xFF0F766EL),
    SALIDAS_CANALIZACION("10. Salidas", "Salidas hacia canalizaciones", 1, 0xFF334155L);

    companion object {
        fun fromName(value: String): PanelZone =
            entries.firstOrNull { it.name == value } ?: PROTECCIONES_CIRCUITO

        fun defaultForComponent(family: String, nameOrLabel: String): PanelZone {
            val lower = nameOrLabel.lowercase(Locale.getDefault())
            return when (family) {
                "DPS" -> SOBRETENSIONES_DPS
                "DIFERENCIAL" -> DIFERENCIAL
                "MEDIDOR" -> ENTRADA_ALIM
                "PROTECTOR_TENSION" -> PROTECCION_GENERAL
                "TERMOMAGNETICO" -> if (lower.contains("general") || lower.contains("cabecera") || lower.contains("ig ")) {
                    PROTECCION_GENERAL
                } else {
                    PROTECCIONES_CIRCUITO
                }
                "BARRA" -> when {
                    lower.contains("neutro") || lower.contains("(n)") || lower.contains("barra n") -> DIST_NEUTRO
                    lower.contains("tierra") || lower.contains(" pe") || lower.contains("(pe)") -> DIST_PE
                    else -> DIST_FASE
                }
                "BORNERA" -> when {
                    lower.contains("neutro") || lower.contains("(n)") || lower.contains("bornera n") -> DIST_NEUTRO
                    lower.contains("tierra") || lower.contains(" pe") || lower.contains("(pe)") -> DIST_PE
                    else -> BORNERAS_SALIDA
                }
                "SALIDA_CIRCUITO" -> SALIDAS_CANALIZACION
                else -> PROTECCIONES_CIRCUITO
            }
        }
    }
}

/**
 * Clasificación de canalizaciones externas al tablero (separadas de las canaletas internas).
 */
enum class ConduitType(val label: String, val shortLabel: String) {
    CANERIA("Cañería rígida / corrugada", "Cañería"),
    CONDUCTO("Conducto cerrado", "Conducto"),
    BANDEJA("Bandeja portacables", "Bandeja"),
    CANALETA_EXT("Canaleta exterior / cablecanal", "Canaleta"),
    CAJA_PASO("Caja de paso", "Caja paso"),
    CAJA_DERIVACION("Caja de derivación", "Derivación");

    companion object {
        fun fromName(value: String): ConduitType =
            entries.firstOrNull { it.name == value } ?: CANERIA
    }
}

enum class ConduitRouteSegmentKind(val label: String, val shortLabel: String) {
    TRAMO("Tramo de cañería / conducto", "Tramo"),
    CAJA_PASO("Caja de paso", "Caja paso"),
    DERIVACION("Derivación / caja derivación", "Derivación");

    companion object {
        fun fromName(value: String): ConduitRouteSegmentKind =
            entries.firstOrNull { it.name == value } ?: TRAMO
    }
}

data class ConduitRouteSegment(
    val id: String,
    val kind: ConduitRouteSegmentKind,
    val label: String,
    val lengthM: Double = 0.0
)

/**
 * Compact reflection-free serializer for conduit route segments stored in Room/SQLite.
 * Format: id|kind|escapedLabel|lengthM;...
 */
object ConduitRouteCodec {
    private fun escape(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace("|", "\\p")
        .replace(";", "\\s")

    private fun unescape(raw: String): String {
        val out = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (raw[i + 1]) {
                    '\\' -> out.append('\\')
                    'p' -> out.append('|')
                    's' -> out.append(';')
                    else -> out.append(raw[i + 1])
                }
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    fun encode(segments: List<ConduitRouteSegment>): String {
        if (segments.isEmpty()) return ""
        return segments.joinToString(";") { seg ->
            val lenStr = String.format(Locale.US, "%.2f", seg.lengthM.coerceAtLeast(0.0))
            "${escape(seg.id)}|${seg.kind.name}|${escape(seg.label.trim())}|$lenStr"
        }
    }

    fun decode(raw: String): List<ConduitRouteSegment> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            if (entry.isBlank()) return@mapNotNull null
            val parts = entry.split("|")
            if (parts.size < 4) return@mapNotNull null
            val id = unescape(parts[0]).ifBlank { return@mapNotNull null }
            val kind = ConduitRouteSegmentKind.fromName(parts[1])
            val label = unescape(parts[2]).ifBlank { kind.shortLabel }
            val len = parts[3].replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            ConduitRouteSegment(id = id, kind = kind, label = label, lengthM = len)
        }
    }
}

fun ConduitEntity.linkedPointIds(): List<String> =
    linkedPointIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()

fun ConduitEntity.withLinkedPointIds(ids: Collection<String>): ConduitEntity =
    copy(linkedPointIdsCsv = ids.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(","))

fun ConduitEntity.routeSegments(): List<ConduitRouteSegment> = ConduitRouteCodec.decode(routeSegmentsJson)

data class ConduitOccupancyResult(
    val fillPercent: Double?,
    val status: ValidationRuleStatus,
    val message: String
)

/**
 * Calcula ocupación geométrica SOLO si existen área interna útil, cantidad de conductores y área
 * exterior unitaria real. En caso contrario devuelve NO_VERIFICADO sin inventar tablas.
 */
fun calculateConduitOccupancy(conduit: ConduitEntity): ConduitOccupancyResult {
    if (conduit.conduitType == ConduitType.CAJA_PASO.name ||
        conduit.conduitType == ConduitType.CAJA_DERIVACION.name
    ) {
        return ConduitOccupancyResult(
            fillPercent = null,
            status = ValidationRuleStatus.NO_APLICA,
            message = "Elemento tipo caja: requiere verificación de volumen útil según ficha del fabricante."
        )
    }
    if (conduit.innerAreaMm2 <= 0.0 || conduit.conductorCount <= 0 || conduit.conductorOuterAreaMm2 <= 0.0) {
        return ConduitOccupancyResult(
            fillPercent = null,
            status = ValidationRuleStatus.NO_VERIFICADO,
            message = "Faltan datos reales (área interior, cantidad o diámetro/área exterior de conductores)."
        )
    }
    val occupied = conduit.conductorCount * conduit.conductorOuterAreaMm2
    val percent = (occupied / conduit.innerAreaMm2) * 100.0
    val rounded = String.format(Locale.US, "%.1f", percent)
    return when {
        percent > 100.0 -> ConduitOccupancyResult(
            fillPercent = percent,
            status = ValidationRuleStatus.NO_CONFORME,
            message = "Área de conductores ($rounded%) supera el área interna disponible de la canalización."
        )
        percent > 40.0 -> ConduitOccupancyResult(
            fillPercent = percent,
            status = ValidationRuleStatus.ADVERTENCIA,
            message = "Ocupación geométrica estimada: $rounded%. Confirmar límite máximo admisible según AEA 90364 / tipo de canalización."
        )
        else -> ConduitOccupancyResult(
            fillPercent = percent,
            status = ValidationRuleStatus.CONFORME,
            message = "Ocupación geométrica preliminar: $rounded% (requiere verificación profesional con edición vigente)."
        )
    }
}

enum class EarthingScheme(val label: String) {
    A_CONFIRMAR("A confirmar (no definido)"),
    TT("TT (Tierra de servicio e instalación independientes)"),
    TN_S("TN-S (N y PE separados desde el origen)"),
    TN_C_S("TN-C-S (separación PEN en origen)"),
    IT("IT (Neutro aislado / impedancia)");

    companion object {
        fun fromName(value: String): EarthingScheme =
            entries.firstOrNull { it.name == value } ?: A_CONFIRMAR
    }
}

enum class CompatibilitySeverity {
    OK,
    WARNING,
    BLOCKED
}

data class ElectricalCompatibilityResult(
    val severity: CompatibilitySeverity,
    val title: String,
    val reason: String
) {
    val isBlocked: Boolean get() = severity == CompatibilitySeverity.BLOCKED
}

/**
 * Validador estricto de compatibilidad eléctrica entre conductor y bornes L / N / PE.
 * Regla de seguridad fundamental: PROHÍBE la unión genérica entre Neutro (N) y Tierra (PE)
 * dentro del tablero, ya que depende del esquema de conexión a tierra, origen y normativa vigente.
 */
object ElectricalTerminalCompatibility {
    fun isNeutralPlacement(placement: BoardPlacementEntity): Boolean {
        val lower = "${placement.label} ${placement.model} ${placement.notes}".lowercase(Locale.getDefault())
        return placement.zoneId == PanelZone.DIST_NEUTRO.name ||
            ((placement.family == "BARRA" || placement.family == "BORNERA") &&
                (lower.contains("neutro") || lower.contains("barra n") || lower.contains("bornera n") || lower.contains(" (n)") || lower.endsWith(" n")))
    }

    fun isPePlacement(placement: BoardPlacementEntity): Boolean {
        val lower = "${placement.label} ${placement.model} ${placement.notes}".lowercase(Locale.getDefault())
        return placement.zoneId == PanelZone.DIST_PE.name ||
            ((placement.family == "BARRA" || placement.family == "BORNERA") &&
                (lower.contains("tierra") || lower.contains(" pe") || lower.contains("(pe)") || lower.contains("puesta a tierra") || lower.contains("barra pe") || lower.contains("bornera pe")))
    }

    private fun isLivePowerDirection(direction: String): Boolean =
        direction == TerminalDirection.ENTRADA.name || direction == TerminalDirection.SALIDA.name

    fun validateConnection(
        wireType: WireType,
        fromAnchor: TerminalAnchor,
        toAnchor: TerminalAnchor,
        fromPlacement: BoardPlacementEntity? = null,
        toPlacement: BoardPlacementEntity? = null,
        earthingScheme: EarthingScheme = EarthingScheme.A_CONFIRMAR
    ): ElectricalCompatibilityResult {
        val fromDir = fromAnchor.direction
        val toDir = toAnchor.direction

        val fromIsNeutral = fromDir == TerminalDirection.NEUTRO.name ||
            (fromPlacement != null && isNeutralPlacement(fromPlacement))
        val toIsNeutral = toDir == TerminalDirection.NEUTRO.name ||
            (toPlacement != null && isNeutralPlacement(toPlacement))
        val fromIsPe = fromDir == TerminalDirection.TIERRA.name ||
            (fromPlacement != null && isPePlacement(fromPlacement))
        val toIsPe = toDir == TerminalDirection.TIERRA.name ||
            (toPlacement != null && isPePlacement(toPlacement))

        // 1. Strict N <-> PE bonding prohibition inside the panel.
        if ((fromIsNeutral && toIsPe) || (fromIsPe && toIsNeutral)) {
            return ElectricalCompatibilityResult(
                severity = CompatibilitySeverity.BLOCKED,
                title = "Unión N ↔ PE bloqueada por seguridad",
                reason = "No se permite unir Neutro (N) con Protección a Tierra (PE) de forma genérica dentro del tablero. " +
                    "Esta vinculación depende del esquema de conexión a tierra (${earthingScheme.label}), " +
                    "del punto de origen de la instalación y de la normativa vigente (AEA 90364, a verificar por profesional)."
            )
        }

        // 2. Wire type strictly incompatible with terminal polarity.
        if (wireType == WireType.PE) {
            if (fromIsNeutral || toIsNeutral) {
                return ElectricalCompatibilityResult(
                    severity = CompatibilitySeverity.BLOCKED,
                    title = "Conductor PE incompatible con borne Neutro (N)",
                    reason = "Un conductor de protección a tierra (PE) no debe conectarse a un borne o barra de Neutro (N)."
                )
            }
            if ((isLivePowerDirection(fromDir) && !fromIsPe) || (isLivePowerDirection(toDir) && !toIsPe)) {
                return ElectricalCompatibilityResult(
                    severity = CompatibilitySeverity.BLOCKED,
                    title = "Conductor PE incompatible con borne de Fase (L)",
                    reason = "El conductor de puesta a tierra (PE) solo puede conectarse a bornes o barras de tierra (PE)."
                )
            }
        }

        if (wireType == WireType.NEUTRO) {
            if (fromIsPe || toIsPe) {
                return ElectricalCompatibilityResult(
                    severity = CompatibilitySeverity.BLOCKED,
                    title = "Conductor N incompatible con borne Tierra (PE)",
                    reason = "El conductor de Neutro (N) debe permanecer aislado del circuito de protección a tierra (PE) dentro del tablero."
                )
            }
        }

        if (wireType == WireType.FASE) {
            if (fromIsPe || toIsPe) {
                return ElectricalCompatibilityResult(
                    severity = CompatibilitySeverity.BLOCKED,
                    title = "Conductor Fase (L) incompatible con borne PE",
                    reason = "Conectar una Fase (L) a tierra (PE) representa una falla peligrosa (riesgo de choque eléctrico y cortocircuito)."
                )
            }
            if (fromIsNeutral || toIsNeutral) {
                return ElectricalCompatibilityResult(
                    severity = CompatibilitySeverity.BLOCKED,
                    title = "Conductor Fase (L) incompatible con borne Neutro (N)",
                    reason = "Un conductor marcado como Fase (L) no debe conectarse a un borne o barra de Neutro (N). Cambiá el tipo de conductor o el borne elegido."
                )
            }
        }

        // 3. Polarity mismatch between L and N terminals regardless of wire label.
        if ((fromIsNeutral && !toIsNeutral && isLivePowerDirection(toDir) && !isNeutralPlacement(toPlacement ?: return okResult())) ||
            (toIsNeutral && !fromIsNeutral && isLivePowerDirection(fromDir) && !isNeutralPlacement(fromPlacement ?: return okResult()))
        ) {
            return ElectricalCompatibilityResult(
                severity = CompatibilitySeverity.WARNING,
                title = "Revisar polaridad entre bornes",
                reason = "Uno de los bornes está etiquetado como Neutro (N) y el otro como Entrada/Salida genérica. Verificá que el borne de destino corresponda efectivamente al neutro."
            )
        }

        // 4. Signal/communication mixing warning with power terminals.
        if ((wireType == WireType.COMUNICACION || wireType == WireType.SENAL) &&
            (isLivePowerDirection(fromDir) || isLivePowerDirection(toDir))
        ) {
            return ElectricalCompatibilityResult(
                severity = CompatibilitySeverity.WARNING,
                title = "Separación potencia / señal",
                reason = "Estàs vinculando un conductor de señal/comunicación con un borne de potencia. Verificá aislamiento y separación física."
            )
        }

        return okResult()
    }

    private fun okResult() = ElectricalCompatibilityResult(
        severity = CompatibilitySeverity.OK,
        title = "Compatible",
        reason = "Sin incompatibilidades evidentes de polaridad entre los bornes seleccionados."
    )
}

/**
 * Vista integrada de cada circuito real del proyecto dentro del editor de tableros.
 * Referencia SIEMPRE el circuito original por `circuit.id` (sin duplicar registros).
 */
data class PanelCircuitRow(
    val circuit: CircuitEntity,
    val roomNames: List<String>,
    val pointCount: Int,
    val linkedPointsPowerW: Double,
    val calculatedCurrentA: Double,
    val link: BoardCircuitLinkEntity?,
    val protectionPlacement: BoardPlacementEntity?,
    val neutralPlacement: BoardPlacementEntity?,
    val pePlacement: BoardPlacementEntity?,
    val outputConduit: ConduitEntity?,
    val connectionCount: Int,
    val reviewStatus: ValidationRuleStatus,
    val statusNote: String,
    val outputPlacement: BoardPlacementEntity? = null,
    val linkedPoints: List<ElectricalPointEntity> = emptyList(),
    val hasLConnection: Boolean = false,
    val hasNConnection: Boolean = false,
    val hasPeConnection: Boolean = false
) {
    val isIncorporated: Boolean get() = link != null
    val hasPhysicalOutput: Boolean get() = outputPlacement != null
}

/**
 * Auditoría integral del tablero, bornes N/PE, conexiones y coherencia con circuitos del proyecto.
 */
object PanelIntegrationValidator {
    fun evaluateBoardIntegration(
        board: BoardEntity?,
        placements: List<BoardPlacementEntity>,
        connections: List<BoardConnectionEntity>,
        circuits: List<CircuitEntity>,
        links: List<BoardCircuitLinkEntity>,
        conduits: List<ConduitEntity>,
        rooms: List<RoomEntity>,
        points: List<ElectricalPointEntity>,
        earthingScheme: EarthingScheme = EarthingScheme.A_CONFIRMAR
    ): List<ValidationRuleRecord> {
        val rules = mutableListOf<ValidationRuleRecord>()
        val placementById = placements.associateBy { it.id }

        if (board == null) {
            return listOf(
                ValidationRuleRecord(
                    id = "INT-00",
                    title = "Tablero sin configurar",
                    status = ValidationRuleStatus.NO_VERIFICADO,
                    inputs = "Sin tablero activo",
                    method = "Verificación de existencia",
                    message = "Creá o seleccioná un tablero para validar protecciones, bornes N/PE y circuitos vinculados.",
                    correction = "Crear tablero en el editor."
                )
            )
        }

        // INT-01: N/PE separation & terminal compatibility across all saved connections.
        val blockedConnections = mutableListOf<String>()
        val warningConnections = mutableListOf<String>()
        connections.forEach { conn ->
            val fromP = placementById[conn.fromPlacementId] ?: return@forEach
            val toP = placementById[conn.toPlacementId] ?: return@forEach
            val fromA = TerminalAnchorDefaults.resolveAnchor(fromP, conn.fromTerminalId, conn.terminalFrom, true)
            val toA = TerminalAnchorDefaults.resolveAnchor(toP, conn.toTerminalId, conn.terminalTo, false)
            val result = ElectricalTerminalCompatibility.validateConnection(
                wireType = WireType.fromName(conn.wireType),
                fromAnchor = fromA,
                toAnchor = toA,
                fromPlacement = fromP,
                toPlacement = toP,
                earthingScheme = earthingScheme
            )
            when (result.severity) {
                CompatibilitySeverity.BLOCKED -> blockedConnections.add("${fromP.label} → ${toP.label}: ${result.title}")
                CompatibilitySeverity.WARNING -> warningConnections.add("${fromP.label} → ${toP.label}: ${result.title}")
                CompatibilitySeverity.OK -> Unit
            }
        }
        rules.add(
            ValidationRuleRecord(
                id = "INT-01",
                title = "Separación L / N / PE y compatibilidad de bornes",
                status = when {
                    connections.isEmpty() -> ValidationRuleStatus.NO_VERIFICADO
                    blockedConnections.isNotEmpty() -> ValidationRuleStatus.NO_CONFORME
                    warningConnections.isNotEmpty() -> ValidationRuleStatus.ADVERTENCIA
                    else -> ValidationRuleStatus.CONFORME
                },
                inputs = "${connections.size} conexiones registradas · Esquema: ${earthingScheme.label}",
                method = "Validación de polaridad L/N/PE y bloqueo de unión genérica N↔PE",
                message = when {
                    connections.isEmpty() -> "No hay conexiones internas registradas para verificar polaridad."
                    blockedConnections.isNotEmpty() -> blockedConnections.joinToString(" | ")
                    warningConnections.isNotEmpty() -> warningConnections.joinToString(" | ")
                    else -> "Todas las conexiones respetan la separación entre Fase (L), Neutro (N) y Tierra (PE)."
                },
                correction = if (blockedConnections.isNotEmpty()) {
                    "Corregir o eliminar las conexiones incompatibles. No unir N y PE dentro del tablero sin confirmar esquema y normativa."
                } else {
                    "Confirmar esquema de conexión a tierra con profesional habilitado."
                },
                reference = "AEA 90364 (edición y cláusulas a confirmar por profesional)"
            )
        )

        // INT-02: Presence of N and PE bars / borneras.
        val hasNeutralBar = placements.any { ElectricalTerminalCompatibility.isNeutralPlacement(it) }
        val hasPeBar = placements.any { ElectricalTerminalCompatibility.isPePlacement(it) }
        rules.add(
            ValidationRuleRecord(
                id = "INT-02",
                title = "Barras / borneras de Neutro (N) y Tierra (PE)",
                status = when {
                    hasNeutralBar && hasPeBar -> ValidationRuleStatus.CONFORME
                    hasNeutralBar || hasPeBar -> ValidationRuleStatus.ADVERTENCIA
                    else -> ValidationRuleStatus.NO_VERIFICADO
                },
                inputs = "Barra/Bornera N: ${if (hasNeutralBar) "Presente" else "Ausente"} · Barra/Bornera PE: ${if (hasPeBar) "Presente" else "Ausente"}",
                method = "Inspección de componentes asignados al tablero",
                message = when {
                    hasNeutralBar && hasPeBar -> "El tablero cuenta con barras/borneras identificadas para Neutro (N) y Tierra (PE) separadas."
                    hasNeutralBar -> "Falta incorporar una barra o bornera de puesta a tierra (PE)."
                    hasPeBar -> "Falta incorporar una barra o bornera de neutro (N)."
                    else -> "No se incorporaron barras ni borneras N/PE al tablero."
                },
                correction = "Agregar bornera o barra de Neutro (N) y de Tierra (PE) desde el catálogo visual."
            )
        )

        // INT-03: Coherencia circuitos del proyecto <-> tablero (sin duplicación).
        val linkByCircuitId = links.associateBy { it.circuitId }
        val unlinkedCircuits = circuits.filter { it.id !in linkByCircuitId }
        val linkedWithoutProtection = links.filter { l -> l.protectionPlacementId.isNullOrBlank() || placementById[l.protectionPlacementId] == null }
        val linkedWithoutNeutralOrPe = links.filter { l ->
            l.neutralPlacementId.isNullOrBlank() || l.pePlacementId.isNullOrBlank()
        }
        val linkedWithoutOutput = links.filter { l ->
            l.outputPlacementId.isNullOrBlank() || placementById[l.outputPlacementId] == null
        }
        rules.add(
            ValidationRuleRecord(
                id = "INT-03",
                title = "Coherencia circuitos del proyecto ↔ tablero",
                status = when {
                    circuits.isEmpty() -> ValidationRuleStatus.NO_VERIFICADO
                    linkedWithoutProtection.isNotEmpty() -> ValidationRuleStatus.NO_CONFORME
                    unlinkedCircuits.isNotEmpty() || linkedWithoutNeutralOrPe.isNotEmpty() || linkedWithoutOutput.isNotEmpty() -> ValidationRuleStatus.ADVERTENCIA
                    else -> ValidationRuleStatus.CONFORME
                },
                inputs = "${circuits.size} circuitos · ${links.size} incorporados · ${unlinkedCircuits.size} pendientes",
                method = "Verificación por ID único (board_id, circuit_id) y salida gráfica",
                message = buildString {
                    if (circuits.isEmpty()) {
                        append("El proyecto no tiene circuitos cargados todavía.")
                    } else {
                        append("${links.size} de ${circuits.size} circuitos vinculados al tablero.")
                        if (linkedWithoutOutput.isNotEmpty()) {
                            append(" ${linkedWithoutOutput.size} sin componente gráfico de salida.")
                        }
                        if (linkedWithoutProtection.isNotEmpty()) {
                            append(" ${linkedWithoutProtection.size} sin protección asignada.")
                        }
                        if (linkedWithoutNeutralOrPe.isNotEmpty()) {
                            append(" ${linkedWithoutNeutralOrPe.size} sin bornera N o PE asociada.")
                        }
                        if (unlinkedCircuits.isNotEmpty()) {
                            append(" Pendientes de incorporar: ${unlinkedCircuits.joinToString { it.code }}.")
                        }
                    }
                },
                correction = "Incorporar los circuitos faltantes desde «Circuitos disponibles» y conectar protección, N, PE y canalización."
            )
        )

        // INT-04: Conductores sin sección definida.
        val missingSections = connections.count { it.sectionMm2.isBlank() }
        rules.add(
            ValidationRuleRecord(
                id = "INT-04",
                title = "Secciones de conductores internos",
                status = when {
                    connections.isEmpty() -> ValidationRuleStatus.NO_VERIFICADO
                    missingSections > 0 -> ValidationRuleStatus.ADVERTENCIA
                    else -> ValidationRuleStatus.CONFORME
                },
                inputs = "${connections.size - missingSections}/${connections.size} conexiones con sección declarada",
                method = "Control de datos declarados",
                message = if (missingSections > 0) {
                    "$missingSections conexiones no tienen sección en mm² definida. Confirmar según corriente de diseño y método de instalación."
                } else if (connections.isEmpty()) {
                    "Sin conexiones internas registradas."
                } else {
                    "Todas las conexiones declaran sección (su validez normativa requiere verificación profesional con tablas oficiales)."
                },
                correction = "Editar la conexión y seleccionar una sección en mm²."
            )
        )

        // INT-05: Canalizaciones y salidas externas.
        val nonConformeConduits = conduits.count { calculateConduitOccupancy(it).status == ValidationRuleStatus.NO_CONFORME }
        val unverifiedConduits = conduits.count { calculateConduitOccupancy(it).status == ValidationRuleStatus.NO_VERIFICADO }
        val missingConduitLink = links.count { it.outputConduitId.isNullOrBlank() }
        rules.add(
            ValidationRuleRecord(
                id = "INT-05",
                title = "Canalizaciones y salidas hacia ambientes",
                status = when {
                    conduits.isEmpty() && links.isEmpty() -> ValidationRuleStatus.NO_VERIFICADO
                    nonConformeConduits > 0 -> ValidationRuleStatus.NO_CONFORME
                    unverifiedConduits > 0 || missingConduitLink > 0 -> ValidationRuleStatus.NO_VERIFICADO
                    else -> ValidationRuleStatus.CONFORME
                },
                inputs = "${conduits.size} canalizaciones · ${rooms.size} ambientes · ${points.size} puntos",
                method = "Verificación de vínculo tablero → canalización y ocupación geométrica cuando hay datos",
                message = when {
                    conduits.isEmpty() -> "No hay canalizaciones externas registradas para vincular las salidas del tablero con los ambientes."
                    nonConformeConduits > 0 -> "$nonConformeConduits canalización(es) exceden el área interna declarada."
                    else -> "$unverifiedConduits canalización(es) sin datos geométricos completos; $missingConduitLink circuito(s) sin salida vinculada."
                },
                correction = "Registrar cañerías/conductos en Instalación → Canalizaciones y asociarlos en cada salida del tablero."
            )
        )

        return rules
    }
}
