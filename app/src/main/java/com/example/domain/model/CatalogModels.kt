package com.example.domain.model

enum class ComponentFamily(
    val label: String,
    val shortLabel: String,
    val dinEligibleByDefault: Boolean = true
) {
    TERMOMAGNETICO("Interruptor termomagnético", "Termomagnética", true),
    DIFERENCIAL("Interruptor diferencial", "Diferencial", true),
    PROTECTOR_TENSION("Protector de tensión", "Prot. tensión", true),
    DPS("DPS tipo 1 / 2 / 3", "DPS", true),
    CONTACTOR("Contactor", "Contactor", true),
    RELE("Relé", "Relé", true),
    TEMPORIZADOR("Temporizador", "Temporizador", true),
    GUARDAMOTOR("Guardamotor", "Guardamotor", true),
    TRANSFORMADOR("Transformador", "Transformador", true),
    FUENTE("Fuente de alimentación", "Fuente", true),
    BARRA("Barra / Peine de conexión", "Barra / Peine", true),
    BORNERA("Bornera / Repartidor", "Bornera", true),
    SALIDA_CIRCUITO("Salida de circuito", "Salida cto.", true),
    FUSIBLE("Portafusible / Fusible DIN", "Fusible", true),
    MEDIDOR("Medidor de energía DIN", "Medidor", true),
    CONDUCTOR("Conductor / Cable", "Conductor", false),
    TERMINAL("Puntera / Terminal", "Terminal", false),
    CANALETA("Canaleta / Riel DIN", "Canaleta / Riel", false),
    GABINETE("Gabinete / Envolvente", "Gabinete", false),
    ACCESORIO("Prensaestopa / Accesorio", "Accesorio", false);

    companion object {
        fun fromName(value: String): ComponentFamily =
            entries.firstOrNull { it.name == value } ?: ACCESORIO
    }
}

enum class MountingType(val label: String) {
    RIEL_DIN("Riel DIN 35mm"),
    EMPOTRAR("Empotrar"),
    SUPERFICIE("Superficie"),
    CABLEADO("Cableado / Libre");

    companion object {
        fun fromName(value: String): MountingType =
            entries.firstOrNull { it.name == value } ?: RIEL_DIN
    }
}
