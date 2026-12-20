package com.example.domain.model

enum class EnclosureType(val label: String) {
    EMBUTIR("Embutir"),
    SUPERFICIE("Superficie"),
    ESTANCO("Estanco / Exterior");

    companion object {
        fun fromName(value: String): EnclosureType =
            entries.firstOrNull { it.name == value } ?: EMBUTIR
    }
}

enum class WireType(
    val label: String,
    val shortLabel: String,
    val hexColor: Long,
    val dashed: Boolean = false
) {
    FASE("Fase (L)", "L", 0xFFE53935L, false),
    NEUTRO("Neutro (N)", "N", 0xFF1E88E5L, false),
    PE("Protección tierra (PE)", "PE", 0xFF2E9E45L, true),
    MANDO("Conductor de mando", "Mando", 0xFFF59E0BL, false),
    SENAL("Señal", "Señal", 0xFF8B5CF6L, true),
    COMUNICACION("Comunicación / Bus", "Bus", 0xFF00BFA5L, true),
    ALIMENTACION("Alimentación de equipo", "Alim.", 0xFF64748BL, false);

    companion object {
        fun fromName(value: String): WireType =
            entries.firstOrNull { it.name == value } ?: FASE
    }
}
