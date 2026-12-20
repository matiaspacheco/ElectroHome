package com.example.domain.model

import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import java.util.Locale
import kotlin.math.sqrt

/**
 * Extensible preset conductor cross-section option (metric mm²).
 */
data class ConductorSectionOption(
    val valueMm2: Double,
    val label: String,
    val typicalUseHint: String
) {
    val normalizedValue: String get() = label
}

enum class SectionRecommendationLevel {
    VERIFICAR,
    ORIENTATIVA,
    ADVERTENCIA
}

data class SectionRecommendation(
    val sectionLabel: String,
    val level: SectionRecommendationLevel,
    val shortBadge: String?,
    val explanation: String,
    val missingData: List<String> = emptyList()
)

data class ConductorEvaluationContext(
    val designCurrentA: Double? = null,
    val circuitType: String? = null,
    val installMethod: String? = null,
    val conductorMaterial: String? = null,
    val ambientTempNote: String? = null,
    val lengthM: Double? = null,
    val voltageV: Int? = null,
    val phases: Int = 1,
    val powerFactor: Double = 0.9,
    val protectionRatingA: Double? = null,
    val hasOfficialAmpacityTable: Boolean = false,
    val hasShortCircuitVerification: Boolean = false
) {
    companion object {
        fun fromProjectData(
            circuit: CircuitEntity?,
            fromPlacement: BoardPlacementEntity?,
            toPlacement: BoardPlacementEntity?
        ): ConductorEvaluationContext {
            val effCurrent = circuit?.let { c ->
                if (c.powerW > 0 && c.voltageV > 0 && c.powerFactor in 0.1..1.0) {
                    if (c.phases == 3) c.powerW / (sqrt(3.0) * c.voltageV * c.powerFactor)
                    else c.powerW / (c.voltageV * c.powerFactor)
                } else null
            }
            val protectionA = listOfNotNull(
                fromPlacement?.ratedCurrentA?.takeIf { it > 0.0 },
                toPlacement?.ratedCurrentA?.takeIf { it > 0.0 }
            ).minOrNull()
            return ConductorEvaluationContext(
                designCurrentA = effCurrent,
                circuitType = circuit?.circuitType?.takeIf { it.isNotBlank() },
                installMethod = circuit?.installMethod?.takeIf { it.isNotBlank() },
                conductorMaterial = circuit?.conductorType?.takeIf { it.isNotBlank() },
                ambientTempNote = null, // Not stored yet; flagged honestly as missing
                lengthM = circuit?.lengthM?.takeIf { it > 0.0 },
                voltageV = circuit?.voltageV?.takeIf { it > 0 },
                phases = circuit?.phases ?: 1,
                powerFactor = circuit?.powerFactor?.takeIf { it in 0.1..1.0 } ?: 0.9,
                protectionRatingA = protectionA,
                hasOfficialAmpacityTable = false, // Strictly never invent tables
                hasShortCircuitVerification = false
            )
        }
    }
}

object ConductorSections {
    /**
     * Standard metric conductor cross-sections in mm². Add entries here to extend globally.
     */
    val PRESET_OPTIONS: List<ConductorSectionOption> = listOf(
        ConductorSectionOption(0.75, "0,75 mm²", "Señales, control o baja corriente según ficha del equipo."),
        ConductorSectionOption(1.0, "1,0 mm²", "Mando auxiliar, señalización o circuitos de muy baja carga."),
        ConductorSectionOption(1.5, "1,5 mm²", "Usado habitualmente en circuitos de iluminación (confirmar tabla)."),
        ConductorSectionOption(2.5, "2,5 mm²", "Usado habitualmente en tomacorrientes generales (confirmar tabla)."),
        ConductorSectionOption(4.0, "4 mm²", "Habitual en alimentadores intermedios o cargas dedicadas."),
        ConductorSectionOption(6.0, "6 mm²", "Habitual en acometidas internas o circuitos de mayor potencia."),
        ConductorSectionOption(10.0, "10 mm²", "Alimentación principal o subtableros residenciales."),
        ConductorSectionOption(16.0, "16 mm²", "Alimentadores principales de mayor demanda o puesta a tierra."),
        ConductorSectionOption(25.0, "25 mm²", "Líneas seccionales de alta demanda."),
        ConductorSectionOption(35.0, "35 mm²", "Alimentadores principales trifásicos o industriales livianos."),
        ConductorSectionOption(50.0, "50 mm²", "Distribución de potencia media."),
        ConductorSectionOption(70.0, "70 mm²", "Distribución principal de alta corriente."),
        ConductorSectionOption(95.0, "95 mm²", "Barras y líneas de acometida de elevada capacidad."),
        ConductorSectionOption(120.0, "120 mm²", "Líneas principales de gran potencia.")
    )

    const val PENDING_VERIFICATION_MSG = "Selección pendiente de verificación técnica"
    private const val COPPER_CONDUCTIVITY_REF = 56.0

    fun formatSectionMm2(value: Double): String {
        val text = if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
        return "${text.replace('.', ',')} mm²"
    }

    fun parseSectionMm2(raw: String): Double? {
        val cleaned = raw
            .lowercase(Locale.ROOT)
            .replace("mm²", "")
            .replace("mm2", "")
            .replace(",", ".")
            .trim()
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return parsed.takeIf { it.isFinite() && it > 0.0 && it <= 1000.0 }
    }

    /**
     * Evaluates a given conductor section strictly based on the provided project/circuit context.
     * Never declares a section universally recommended or safe by mm² alone.
     * Never invents ampacity tables.
     */
    fun evaluate(sectionLabel: String, ctx: ConductorEvaluationContext): SectionRecommendation {
        val parsedMm2 = parseSectionMm2(sectionLabel)
        val missing = buildList {
            if (ctx.designCurrentA == null) add("corriente de diseño")
            if (ctx.circuitType.isNullOrBlank()) add("tipo de circuito")
            if (ctx.installMethod.isNullOrBlank()) add("método de instalación")
            if (ctx.conductorMaterial.isNullOrBlank()) add("material del conductor")
            if (ctx.ambientTempNote.isNullOrBlank()) add("temperatura ambiente / agrupamiento")
            if (ctx.lengthM == null) add("longitud del recorrido")
            if (ctx.protectionRatingA == null) add("protección asociada")
            if (!ctx.hasOfficialAmpacityTable) add("tabla oficial de corriente admisible (AEA 90364)")
            if (!ctx.hasShortCircuitVerification) add("verificación de cortocircuito")
        }

        if (parsedMm2 == null) {
            return SectionRecommendation(
                sectionLabel = sectionLabel,
                level = SectionRecommendationLevel.ADVERTENCIA,
                shortBadge = "Valor no numérico",
                explanation = "No se pudo interpretar una sección en mm² válida. $PENDING_VERIFICATION_MSG.",
                missingData = missing
            )
        }

        val presetHint = PRESET_OPTIONS.firstOrNull { kotlin.math.abs(it.valueMm2 - parsedMm2) < 0.01 }?.typicalUseHint

        // Preliminary resistive voltage drop ONLY when real length, current and voltage exist
        val dvPercent = if (ctx.designCurrentA != null && ctx.lengthM != null && ctx.voltageV != null && ctx.voltageV > 0) {
            val factor = if (ctx.phases == 3) sqrt(3.0) else 2.0
            val dvVolts = (factor * ctx.lengthM * ctx.designCurrentA * ctx.powerFactor) /
                (COPPER_CONDUCTIVITY_REF * parsedMm2)
            (dvVolts / ctx.voltageV) * 100.0
        } else null

        if (dvPercent != null && dvPercent > 5.0) {
            return SectionRecommendation(
                sectionLabel = sectionLabel,
                level = SectionRecommendationLevel.ADVERTENCIA,
                shortBadge = "ΔV alta (${String.format(Locale.US, "%.1f", dvPercent)}%)",
                explanation = "Caída de tensión preliminar estimada: ${String.format(Locale.US, "%.2f", dvPercent)}% (solo resistiva a 20°C cobre). Puede resultar excesiva según el tipo de circuito. Falta confirmar: ${missing.take(3).joinToString(", ")}.",
                missingData = missing
            )
        }

        if (ctx.designCurrentA == null && ctx.protectionRatingA == null) {
            val note = presetHint?.let { "$it " }.orEmpty()
            return SectionRecommendation(
                sectionLabel = sectionLabel,
                level = SectionRecommendationLevel.VERIFICAR,
                shortBadge = null,
                explanation = "$PENDING_VERIFICATION_MSG. ${note}Faltan datos del circuito (${missing.take(4).joinToString(", ")}).",
                missingData = missing
            )
        }

        // Flag obviously thin control conductors when linked to a higher-rated power protection (without claiming exact ampacity)
        if (parsedMm2 < 1.5 && ctx.protectionRatingA != null && ctx.protectionRatingA >= 16.0) {
            return SectionRecommendation(
                sectionLabel = sectionLabel,
                level = SectionRecommendationLevel.ADVERTENCIA,
                shortBadge = "Revisar sección",
                explanation = "Posible subdimensionamiento frente a una protección de ${ctx.protectionRatingA.toInt()} A. Confirmá la capacidad admisible real (Iz ≥ In ≥ Ib) con tabla oficial AEA 90364 y verificá si corresponde a circuito de mando.",
                missingData = missing
            )
        }

        if (dvPercent != null && dvPercent <= 3.0 && ctx.circuitType != null) {
            return SectionRecommendation(
                sectionLabel = sectionLabel,
                level = SectionRecommendationLevel.ORIENTATIVA,
                shortBadge = "ΔV ≈ ${String.format(Locale.US, "%.1f", dvPercent)}%",
                explanation = "Referencia preliminar para ${ctx.circuitType}: ΔV resistiva ≈ ${String.format(Locale.US, "%.2f", dvPercent)}%. No implica conformidad normativa automática; falta verificar con tabla de corriente admisible, temperatura y cortocircuito.",
                missingData = missing
            )
        }

        val hintPart = presetHint?.let { "$it " }.orEmpty()
        return SectionRecommendation(
            sectionLabel = sectionLabel,
            level = SectionRecommendationLevel.VERIFICAR,
            shortBadge = null,
            explanation = "$PENDING_VERIFICATION_MSG. ${hintPart}Verificá Iz ≥ In ≥ Ib según método de instalación, temperatura y tabla oficial AEA 90364.",
            missingData = missing
        )
    }

    /**
     * Checks whether a preset option matches the current circuit's declared section (used ONLY as
     * a contextual hint when the user has already configured a circuit with real data).
     */
    fun contextualHintForOption(option: ConductorSectionOption, ctx: ConductorEvaluationContext, linkedCircuit: CircuitEntity?): String? {
        if (linkedCircuit != null && linkedCircuit.sectionMm2 > 0.0 && kotlin.math.abs(linkedCircuit.sectionMm2 - option.valueMm2) < 0.01) {
            return "Del circuito ${linkedCircuit.code}"
        }
        val eval = evaluate(option.label, ctx)
        return when (eval.level) {
            SectionRecommendationLevel.ORIENTATIVA -> eval.shortBadge
            SectionRecommendationLevel.ADVERTENCIA -> eval.shortBadge
            SectionRecommendationLevel.VERIFICAR -> null
        }
    }
}
