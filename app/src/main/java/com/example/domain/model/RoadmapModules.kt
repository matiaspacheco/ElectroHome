package com.example.domain.model

data class RoadmapModule(
    val id: String,
    val title: String,
    val subtitle: String,
    val stageLabel: String,
    val summary: String,
    val plannedFeatures: List<String>,
    val safetyNote: String,
    val isAvailableInCurrentStage: Boolean = false
)

object RoadmapModules {
    const val ID_ELECTRICAL = "electrical"
    const val ID_PANEL = "panel"
    const val ID_AUTOMATION = "automation"
    const val ID_DOCS = "docs"
    const val ID_CATALOG = "catalog"

    val all: List<RoadmapModule> = listOf(
        RoadmapModule(
            id = ID_ELECTRICAL,
            title = "Instalación Eléctrica",
            subtitle = "Cargas, circuitos y protecciones",
            stageLabel = "Etapa 4",
            summary = "Organización de ambientes residenciales, puntos de utilización, circuitos, cargas, conductores y cálculos preliminares con trazabilidad completa.",
            plannedFeatures = listOf(
                "Ambientes: dormitorios, cocina, baño, living, comedor, lavadero, garaje, patio, exterior y personalizados.",
                "Puntos de utilización vinculados a ambiente y circuito (iluminación, TUG, TUE, aires, bombas, sensores).",
                "Circuitos monofásicos y trifásicos con potencia prevista, corriente estimada, factor de potencia y longitud.",
                "Cálculos trazables: entradas, fórmula, unidades, resultado, supuestos y datos faltantes.",
                "Verificaciones AEA 90364 / IRAM / distribuidora con estados: Conforme, No conforme, Advertencia, No verificado, No aplica."
            ),
            safetyNote = "Ningún cálculo preliminar se presentará como definitivo si faltan datos o fuente normativa confirmada."
        ),
        RoadmapModule(
            id = ID_PANEL,
            title = "Tablero Eléctrico",
            subtitle = "Diseño y configuración",
            stageLabel = "Etapa 3",
            summary = "Editor gráfico interactivo de gabinetes, rieles DIN, módulos y conexiones eléctricas diferenciadas.",
            plannedFeatures = listOf(
                "Configuración de gabinete: fabricante, modelo, dimensiones, filas, módulos por fila y grado IP.",
                "Colocación interactiva con arrastrar/soltar, mover, girar, duplicar, alinear, zoom y deshacer/rehacer.",
                "Detección de límites del gabinete y superposiciones incompatibles.",
                "Conexiones diferenciadas visualmente: Fase, Neutro, PE, mando, señales y comunicación.",
                "Validación explícita: la cercanía visual nunca implica una conexión eléctrica válida."
            ),
            safetyNote = "Las dimensiones de marca/modelo se cargarán únicamente desde fichas confirmadas o componentes genéricos identificados."
        ),
        RoadmapModule(
            id = ID_CATALOG,
            title = "Catálogo Eléctrico",
            subtitle = "Fichas y componentes locales",
            stageLabel = "Etapa 2",
            summary = "Biblioteca local ampliable y editable con búsqueda, filtros y creación de componentes personalizados.",
            plannedFeatures = listOf(
                "Termomagnéticos, diferenciales, protectores de tensión, DPS tipo 1/2/3, contactores, relés y temporizadores.",
                "Guardamotores, fuentes, barras, peines, borneras, repartidores, conductores, punteras y gabinetes.",
                "Términos de búsqueda configurables (incluyendo 'botineras' como alias configurable).",
                "Fichas con polos, corriente nominal, curva, sensibilidad, poder de corte, módulos y fuente técnica."
            ),
            safetyNote = "Los componentes genéricos estarán identificados como genéricos; no se inventarán datos de marcas."
        ),
        RoadmapModule(
            id = ID_AUTOMATION,
            title = "Domótica",
            subtitle = "Cableada e inalámbrica",
            stageLabel = "Etapa 5",
            summary = "Diseño, topología, compatibilidad y simulación local de automatización residencial cableada e inalámbrica.",
            plannedFeatures = listOf(
                "Cableada: KNX, RS-485, Modbus RTU/TCP, Ethernet, DALI y entradas/salidas digitales y analógicas.",
                "Inalámbrica: Wi-Fi, Zigbee, Z-Wave, Thread, Bluetooth LE y Matter (sobre Wi-Fi/Ethernet o Thread).",
                "Catálogo de sensores, actuadores DIN, relés, dimmers, iluminación RGB/RGBW, persianas, válvulas y gateways.",
                "Editor visual: DISPARADOR → CONDICIONES → ACCIONES → TEMPORIZADORES Y EXCEPCIONES.",
                "Simulación local de reglas con énfasis en estado seguro y operación manual ante fallas."
            ),
            safetyNote = "La primera versión modela, documenta y simula; no controla dispositivos físicos reales ni presume compatibilidades."
        ),
        RoadmapModule(
            id = ID_DOCS,
            title = "Documentación",
            subtitle = "Planos, cálculos y PDF",
            stageLabel = "Etapa 6",
            summary = "Generador multipágina de informes técnicos PDF a partir de los datos reales almacenados en SQLite.",
            plannedFeatures = listOf(
                "Portada, datos del proyecto, cliente, ubicación, ambientes, puntos y tabla de circuitos.",
                "Vista frontal del tablero, esquema unifilar, listado de materiales y topología domótica.",
                "Cálculos, verificaciones, advertencias, datos no verificados y fecha/versión del documento.",
                "Vista previa, selección de secciones, guardado local, exportación y compartir."
            ),
            safetyNote = "Incluirá siempre la leyenda obligatoria: documento de diseño y asistencia técnica que requiere revisión profesional."
        )
    )

    fun findById(id: String): RoadmapModule =
        all.firstOrNull { it.id == id } ?: all.first()
}
