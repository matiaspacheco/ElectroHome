package com.example.domain.model

import com.example.data.local.BoardPlacementEntity
import java.util.Locale

enum class TerminalDirection(val label: String, val badgeHex: Long) {
    ENTRADA("Entrada", 0xFF1565C0L),
    SALIDA("Salida", 0xFF008F7AL),
    NEUTRO("Neutro", 0xFF1E88E5L),
    TIERRA("Tierra (PE)", 0xFF2E9E45L),
    CONTROL("Control / Bobina", 0xFFF59E0BL),
    COMUNICACION("Bus / Señal", 0xFF8B5CF6L);

    companion object {
        fun fromName(value: String): TerminalDirection =
            entries.firstOrNull { it.name == value } ?: ENTRADA
    }
}

/**
 * Independent connection anchor point defined in normalized coordinates relative to its
 * parent component rectangle:
 * - normX = 0.0 -> left edge, 1.0 -> right edge
 * - normY = 0.0 -> top edge, 1.0 -> bottom edge
 */
data class TerminalAnchor(
    val id: String,
    val name: String,
    val direction: String = TerminalDirection.ENTRADA.name,
    val normX: Float,
    val normY: Float
) {
    fun clamped(newX: Float, newY: Float): TerminalAnchor = copy(
        normX = newX.coerceIn(MIN_NORM, MAX_NORM),
        normY = newY.coerceIn(MIN_NORM, MAX_NORM)
    )

    companion object {
        const val MIN_NORM = 0.04f
        const val MAX_NORM = 0.96f
    }
}

/**
 * Compact, reflection-free serializer for independent terminal anchors stored in Room/SQLite.
 * Format: id|escapedName|direction|normX|normY;...
 */
object TerminalAnchorCodec {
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

    fun encode(anchors: List<TerminalAnchor>): String {
        if (anchors.isEmpty()) return ""
        return anchors.joinToString(";") { a ->
            val xStr = String.format(Locale.US, "%.4f", a.normX.coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM))
            val yStr = String.format(Locale.US, "%.4f", a.normY.coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM))
            "${escape(a.id)}|${escape(a.name)}|${escape(a.direction)}|$xStr|$yStr"
        }
    }

    fun decode(raw: String): List<TerminalAnchor> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            if (entry.isBlank()) return@mapNotNull null
            val parts = entry.split("|")
            if (parts.size < 5) return@mapNotNull null
            val x = parts[3].toFloatOrNull() ?: return@mapNotNull null
            val y = parts[4].toFloatOrNull() ?: return@mapNotNull null
            TerminalAnchor(
                id = unescape(parts[0]).ifBlank { return@mapNotNull null },
                name = unescape(parts[1]).ifBlank { "Borne" },
                direction = unescape(parts[2]).ifBlank { TerminalDirection.ENTRADA.name },
                normX = x.coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM),
                normY = y.coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM)
            )
        }
    }
}

object TerminalAnchorDefaults {
    private const val TOP_Y = 0.08f
    private const val BOTTOM_Y = 0.92f

    fun forFamily(family: String, poles: Int, moduleWidth: Int): List<TerminalAnchor> {
        val effPoles = poles.coerceIn(1, 4)
        return when (family) {
            "TERMOMAGNETICO", "FUSIBLE" -> buildSymmetricInOut(effPoles, includeNeutralLabel = effPoles == 2)
            "DIFERENCIAL" -> buildSymmetricInOut(effPoles.coerceAtLeast(2), includeNeutralLabel = true)
            "PROTECTOR_TENSION" -> listOf(
                TerminalAnchor("in_l", "Entrada L", TerminalDirection.ENTRADA.name, 0.28f, TOP_Y),
                TerminalAnchor("in_n", "Entrada N", TerminalDirection.NEUTRO.name, 0.72f, TOP_Y),
                TerminalAnchor("out_l", "Salida L", TerminalDirection.SALIDA.name, 0.28f, BOTTOM_Y),
                TerminalAnchor("out_n", "Salida N", TerminalDirection.NEUTRO.name, 0.72f, BOTTOM_Y)
            )
            "DPS" -> {
                val count = effPoles.coerceAtLeast(2)
                buildList {
                    for (i in 0 until count) {
                        val x = (i + 0.5f) / count
                        val label = when {
                            count == 2 && i == 0 -> "L"
                            count == 2 && i == 1 -> "N"
                            i == count - 1 -> "N"
                            else -> "L${i + 1}"
                        }
                        add(TerminalAnchor("in_$i", "Entrada $label", if (label == "N") TerminalDirection.NEUTRO.name else TerminalDirection.ENTRADA.name, x, TOP_Y))
                    }
                    add(TerminalAnchor("pe_out", "Tierra PE", TerminalDirection.TIERRA.name, 0.5f, BOTTOM_Y))
                }
            }
            "CONTACTOR" -> buildList {
                add(TerminalAnchor("a1", "Bobina A1", TerminalDirection.CONTROL.name, 0.16f, 0.14f))
                add(TerminalAnchor("a2", "Bobina A2", TerminalDirection.CONTROL.name, 0.84f, 0.86f))
                val powerPoles = effPoles.coerceIn(1, 3)
                for (i in 0 until powerPoles) {
                    val x = 0.28f + (if (powerPoles == 1) 0.22f else (i.toFloat() / (powerPoles - 1)) * 0.44f)
                    add(TerminalAnchor("in_${i + 1}", "Ent. ${i * 2 + 1}", TerminalDirection.ENTRADA.name, x, TOP_Y))
                    add(TerminalAnchor("out_${i + 1}", "Sal. ${i * 2 + 2}", TerminalDirection.SALIDA.name, x, BOTTOM_Y))
                }
            }
            "RELE" -> listOf(
                TerminalAnchor("a1", "A1 (+/L)", TerminalDirection.CONTROL.name, 0.5f, TOP_Y),
                TerminalAnchor("com", "COM (11)", TerminalDirection.ENTRADA.name, 0.28f, 0.78f),
                TerminalAnchor("no", "NO (14)", TerminalDirection.SALIDA.name, 0.72f, 0.78f),
                TerminalAnchor("a2", "A2 (-/N)", TerminalDirection.CONTROL.name, 0.5f, BOTTOM_Y)
            )
            "TEMPORIZADOR" -> listOf(
                TerminalAnchor("in_l", "Alim. L", TerminalDirection.ENTRADA.name, 0.28f, TOP_Y),
                TerminalAnchor("in_n", "Alim. N", TerminalDirection.NEUTRO.name, 0.72f, TOP_Y),
                TerminalAnchor("sw_in", "Contacto C", TerminalDirection.CONTROL.name, 0.28f, BOTTOM_Y),
                TerminalAnchor("sw_out", "Salida NO", TerminalDirection.SALIDA.name, 0.72f, BOTTOM_Y)
            )
            "GUARDAMOTOR" -> buildSymmetricInOut(3, includeNeutralLabel = false)
            "TRANSFORMADOR", "FUENTE" -> listOf(
                TerminalAnchor("pri_l", "Entrada L", TerminalDirection.ENTRADA.name, 0.28f, TOP_Y),
                TerminalAnchor("pri_n", "Entrada N", TerminalDirection.NEUTRO.name, 0.72f, TOP_Y),
                TerminalAnchor("sec_pos", "Salida +", TerminalDirection.SALIDA.name, 0.28f, BOTTOM_Y),
                TerminalAnchor("sec_neg", "Salida -", TerminalDirection.NEUTRO.name, 0.72f, BOTTOM_Y)
            )
            "MEDIDOR" -> listOf(
                TerminalAnchor("in_l", "Red L", TerminalDirection.ENTRADA.name, 0.22f, TOP_Y),
                TerminalAnchor("in_n", "Red N", TerminalDirection.NEUTRO.name, 0.78f, TOP_Y),
                TerminalAnchor("out_l", "Carga L", TerminalDirection.SALIDA.name, 0.22f, BOTTOM_Y),
                TerminalAnchor("out_n", "Carga N", TerminalDirection.NEUTRO.name, 0.78f, BOTTOM_Y),
                TerminalAnchor("bus", "Pulso / Bus", TerminalDirection.COMUNICACION.name, 0.50f, BOTTOM_Y)
            )
            "BARRA" -> {
                val teeth = moduleWidth.coerceIn(2, 6)
                List(teeth) { idx ->
                    val x = (idx + 0.5f) / teeth
                    TerminalAnchor("pin_${idx + 1}", "Diente ${idx + 1}", TerminalDirection.SALIDA.name, x, 0.72f)
                }
            }
            "BORNERA" -> {
                val count = effPoles.coerceIn(1, 4)
                buildList {
                    for (i in 0 until count) {
                        val x = (i + 0.5f) / count
                        add(TerminalAnchor("top_${i + 1}", "Borne Sup. ${i + 1}", TerminalDirection.ENTRADA.name, x, 0.14f))
                        add(TerminalAnchor("bot_${i + 1}", "Borne Inf. ${i + 1}", TerminalDirection.SALIDA.name, x, 0.86f))
                    }
                }
            }
            "SALIDA_CIRCUITO" -> listOf(
                TerminalAnchor("in_l", "L (Fase)", TerminalDirection.ENTRADA.name, 0.20f, 0.14f),
                TerminalAnchor("in_n", "N (Neutro)", TerminalDirection.NEUTRO.name, 0.50f, 0.14f),
                TerminalAnchor("in_pe", "PE (Tierra)", TerminalDirection.TIERRA.name, 0.80f, 0.14f)
            )
            else -> listOf(
                TerminalAnchor("in_1", "Entrada", TerminalDirection.ENTRADA.name, 0.5f, TOP_Y),
                TerminalAnchor("out_1", "Salida", TerminalDirection.SALIDA.name, 0.5f, BOTTOM_Y)
            )
        }
    }

    private fun buildSymmetricInOut(poles: Int, includeNeutralLabel: Boolean): List<TerminalAnchor> {
        val list = mutableListOf<TerminalAnchor>()
        for (i in 0 until poles) {
            val x = (i + 0.5f) / poles
            val label = when {
                poles == 1 -> "L"
                includeNeutralLabel && i == poles - 1 -> "N"
                poles == 2 && i == 0 -> "L"
                else -> "L${i + 1}"
            }
            val inDir = if (label == "N") TerminalDirection.NEUTRO.name else TerminalDirection.ENTRADA.name
            val outDir = if (label == "N") TerminalDirection.NEUTRO.name else TerminalDirection.SALIDA.name
            list.add(TerminalAnchor("in_${i + 1}", "Entrada $label", inDir, x, TOP_Y))
            list.add(TerminalAnchor("out_${i + 1}", "Salida $label", outDir, x, BOTTOM_Y))
        }
        return list
    }

    fun forBarOrTerminalBlock(
        family: String,
        label: String,
        poles: Int,
        moduleWidth: Int,
        terminalCapacity: Int
    ): List<TerminalAnchor> {
        val lower = label.lowercase(Locale.getDefault())
        val isNeutral = lower.contains("neutro") || lower.contains("barra n") || lower.contains("bornera n") || lower.contains(" (n)") || lower.endsWith(" n")
        val isPe = lower.contains("tierra") || lower.contains(" pe") || lower.contains("(pe)") || lower.contains("puesta a tierra") || lower.contains("barra pe") || lower.contains("bornera pe")
        val dir = when {
            isPe -> TerminalDirection.TIERRA.name
            isNeutral -> TerminalDirection.NEUTRO.name
            else -> null
        }
        val prefix = when {
            isPe -> "PE"
            isNeutral -> "N"
            else -> null
        }
        if (dir != null && prefix != null) {
            val count = if (terminalCapacity > 0) terminalCapacity.coerceIn(2, 16) else (if (family == "BARRA") moduleWidth.coerceIn(3, 8) else poles.coerceIn(2, 8))
            return List(count) { idx ->
                val x = (idx + 0.5f) / count
                val y = if (family == "BARRA") 0.52f else if (idx % 2 == 0) 0.22f else 0.78f
                TerminalAnchor("${prefix.lowercase(Locale.getDefault())}_${idx + 1}", "$prefix${idx + 1}", dir, x, y)
            }
        }
        return forFamily(family, poles, moduleWidth)
    }

    fun resolveForPlacement(placement: BoardPlacementEntity): List<TerminalAnchor> {
        val decoded = TerminalAnchorCodec.decode(placement.terminalsJson)
        if (decoded.isNotEmpty()) return decoded
        if (placement.family == "BARRA" || placement.family == "BORNERA") {
            return forBarOrTerminalBlock(
                family = placement.family,
                label = placement.label,
                poles = placement.poles,
                moduleWidth = placement.moduleWidth,
                terminalCapacity = placement.terminalCapacity
            )
        }
        return forFamily(placement.family, placement.poles, placement.moduleWidth)
    }

    /**
     * Resolves a logical terminal anchor on a placement. Keeps legacy connections working when
     * terminalId is empty by falling back to terminal name or direction.
     */
    fun resolveAnchor(
        placement: BoardPlacementEntity,
        terminalId: String,
        fallbackLabel: String,
        isOrigin: Boolean
    ): TerminalAnchor {
        val anchors = resolveForPlacement(placement)
        if (terminalId.isNotBlank()) {
            anchors.firstOrNull { it.id == terminalId }?.let { return it }
        }
        if (fallbackLabel.isNotBlank()) {
            anchors.firstOrNull { it.name.equals(fallbackLabel, ignoreCase = true) }?.let { return it }
            anchors.firstOrNull { it.name.contains(fallbackLabel, ignoreCase = true) }?.let { return it }
        }
        return if (isOrigin) {
            anchors.firstOrNull { it.direction == TerminalDirection.SALIDA.name }
                ?: anchors.last()
        } else {
            anchors.firstOrNull { it.direction == TerminalDirection.ENTRADA.name }
                ?: anchors.first()
        }
    }

    /**
     * Strictly updates ONLY the targeted terminal anchor coordinates, leaving all other points
     * and the parent placement bounds completely untouched.
     */
    fun updateSingleTerminal(
        anchors: List<TerminalAnchor>,
        targetId: String,
        newNormX: Float,
        newNormY: Float
    ): List<TerminalAnchor> = anchors.map { anchor ->
        if (anchor.id == targetId) anchor.clamped(newNormX, newNormY) else anchor
    }

    /**
     * Resets ONLY one terminal back to its family default position (or keeps it if custom id).
     */
    fun resetSingleTerminal(
        placement: BoardPlacementEntity,
        targetId: String
    ): List<TerminalAnchor> {
        val defaults = forFamily(placement.family, placement.poles, placement.moduleWidth)
        val defaultTarget = defaults.firstOrNull { it.id == targetId } ?: return resolveForPlacement(placement)
        return resolveForPlacement(placement).map { anchor ->
            if (anchor.id == targetId) defaultTarget else anchor
        }
    }
}
