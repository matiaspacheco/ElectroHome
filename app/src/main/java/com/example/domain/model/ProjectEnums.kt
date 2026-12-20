package com.example.domain.model

enum class SupplyType(val label: String, val defaultVoltage: Int, val defaultFrequency: Int) {
    MONOFASICO("Monofásico", 220, 50),
    TRIFASICO("Trifásico", 380, 50);

    companion object {
        fun fromName(value: String): SupplyType =
            entries.firstOrNull { it.name == value } ?: MONOFASICO
    }
}

enum class ProjectStatus(val label: String) {
    BORRADOR("Borrador"),
    EN_CURSO("En curso"),
    EN_REVISION("En revisión"),
    ARCHIVADO("Archivado");

    companion object {
        fun fromName(value: String): ProjectStatus =
            entries.firstOrNull { it.name == value } ?: BORRADOR
    }
}

enum class DwellingType(val label: String) {
    CASA("Casa"),
    DEPARTAMENTO("Departamento"),
    DUPLEX("Dúplex"),
    LOCAL_MIXTO("Local / Mixto"),
    OTRO("Otro");

    companion object {
        fun fromName(value: String): DwellingType =
            entries.firstOrNull { it.name == value } ?: CASA
    }
}

enum class ExperienceMode(val label: String, val description: String) {
    GUIADO(
        "Modo Guiado",
        "Explicaciones sencillas, ayudas contextuales y pasos sugeridos para principiantes."
    ),
    TECNICO(
        "Modo Técnico",
        "Parámetros completos, datos eléctricos avanzados y referencias de jurisdicción."
    );

    companion object {
        fun fromName(value: String): ExperienceMode =
            entries.firstOrNull { it.name == value } ?: GUIADO
    }
}

enum class MeasurementUnitSystem(val label: String) {
    METRICO("Sistema Métrico (mm², m, W, A, V)");

    companion object {
        fun fromName(value: String): MeasurementUnitSystem = METRICO
    }
}

object ArgentinaProvinces {
    val all: List<String> = listOf(
        "Buenos Aires",
        "CABA",
        "Catamarca",
        "Chaco",
        "Chubut",
        "Córdoba",
        "Corrientes",
        "Entre Ríos",
        "Formosa",
        "Jujuy",
        "La Pampa",
        "La Rioja",
        "Mendoza",
        "Misiones",
        "Neuquén",
        "Río Negro",
        "Salta",
        "San Juan",
        "San Luis",
        "Santa Cruz",
        "Santa Fe",
        "Santiago del Estero",
        "Tierra del Fuego",
        "Tucumán"
    )
}
