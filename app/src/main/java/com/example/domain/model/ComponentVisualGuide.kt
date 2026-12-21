package com.example.domain.model

import com.example.data.local.CatalogComponentEntity

/**
 * Exact 8 visual categories requested for the beginner-friendly visual panel catalog.
 */
enum class PanelCatalogCategory(val label: String, val shortLabel: String) {
    TODAS("Todas", "Todas"),
    PROTECCIONES("Protecciones", "Protecciones"),
    MANIOBRA_CONTROL("Maniobra y control", "Maniobra"),
    DISTRIBUCION("Distribución", "Distribución"),
    MEDICION("Medición", "Medición"),
    ALIMENTACION("Alimentación", "Alimentación"),
    CONEXIONES_TERMINALES("Conexiones y terminales", "Conexiones"),
    GABINETES_ACCESORIOS("Gabinetes y accesorios", "Gabinetes"),
    DOMOTICA("Domótica y automatización", "Domótica");

    companion object {
        fun forItem(item: CatalogComponentEntity): PanelCatalogCategory {
            val lower = "${item.name} ${item.description} ${item.searchAliases}".lowercase()
            if (lower.contains("domotica") || lower.contains("domótica") || lower.contains("knx") || lower.contains("zigbee") || lower.contains("matter")) {
                if (item.family !in setOf("FUENTE", "TRANSFORMADOR")) {
                    return DOMOTICA
                }
            }
            return when (item.family) {
                "TERMOMAGNETICO", "DIFERENCIAL", "PROTECTOR_TENSION", "DPS", "GUARDAMOTOR", "FUSIBLE" -> PROTECCIONES
                "CONTACTOR", "RELE", "TEMPORIZADOR" -> MANIOBRA_CONTROL
                "BARRA" -> DISTRIBUCION
                "MEDIDOR" -> MEDICION
                "FUENTE", "TRANSFORMADOR" -> ALIMENTACION
                "BORNERA", "SALIDA_CIRCUITO", "CONDUCTOR", "TERMINAL" -> CONEXIONES_TERMINALES
                "GABINETE", "CANALETA", "ACCESORIO" -> GABINETES_ACCESORIOS
                else -> GABINETES_ACCESORIOS
            }
        }
    }
}

data class BeginnerGuideText(
    val shortDescription: String,
    val whatIsItFor: String,
    val connectionSummary: String
)

object ComponentVisualGuide {
    fun guideFor(family: String): BeginnerGuideText = when (family) {
        "TERMOMAGNETICO" -> BeginnerGuideText(
            shortDescription = "Protege el circuito frente a sobrecargas y cortocircuitos.",
            whatIsItFor = "Es un interruptor de protección que corta automáticamente la electricidad si circula más corriente de la prevista o si ocurre un cortocircuito en el circuito asociado.",
            connectionSummary = "Bornes superiores de entrada y bornes inferiores de salida según los polos del equipo."
        )
        "DIFERENCIAL" -> BeginnerGuideText(
            shortDescription = "Detecta corrientes de fuga y protege a las personas.",
            whatIsItFor = "Es un dispositivo de protección que detecta determinadas corrientes de fuga y desconecta el circuito cuando se cumplen sus condiciones de disparo.",
            connectionSummary = "Entrada de alimentación superior (L/N) y salida hacia las termomagnéticas abajo. Botón T de prueba periódica."
        )
        "PROTECTOR_TENSION" -> BeginnerGuideText(
            shortDescription = "Corta ante subidas o bajadas peligrosas de tensión.",
            whatIsItFor = "Supervisa el voltaje de la red y desconecta el suministro si supera o baja de los límites configurados, reconectando luego de una espera segura.",
            connectionSummary = "Entrada de línea arriba (L/N) y salida protegida abajo (L/N)."
        )
        "DPS" -> BeginnerGuideText(
            shortDescription = "Deriva sobretensiones transitorias hacia tierra.",
            whatIsItFor = "Ayuda a proteger los equipos frente a picos de tensión provocados por descargas atmosféricas o maniobras en la red, derivándolos al conductor de tierra (PE).",
            connectionSummary = "Alimentación superior desde fase/neutro y salida inferior directa al borne de tierra (PE)."
        )
        "CONTACTOR" -> BeginnerGuideText(
            shortDescription = "Permite encender o apagar cargas de potencia a distancia.",
            whatIsItFor = "Funciona como un interruptor controlado por una bobina eléctrica (A1/A2). Permite comandar bombas, iluminación o climatización mediante un pulsador, reloj o sistema domótico.",
            connectionSummary = "Bornes de bobina (A1/A2) para mando y contactos de potencia superiores/inferiores."
        )
        "RELE" -> BeginnerGuideText(
            shortDescription = "Interfaz de conmutación entre mando y carga.",
            whatIsItFor = "Aísla y acopla señales de baja potencia (por ejemplo de sensores o controladores) para accionar otra carga o señal eléctrica.",
            connectionSummary = "Bobina A1/A2 y contactos auxiliares común (COM) / normalmente abierto (NO)."
        )
        "TEMPORIZADOR" -> BeginnerGuideText(
            shortDescription = "Programa horarios de encendido y apagado automático.",
            whatIsItFor = "Permite automatizar el encendido y apagado de luces exteriores, bombas o riego según franjas horarias o intervalos de tiempo.",
            connectionSummary = "Alimentación superior (L/N) y contacto de salida programada abajo."
        )
        "GUARDAMOTOR" -> BeginnerGuideText(
            shortDescription = "Protege motores eléctricos frente a sobrecarga y cortocircuito.",
            whatIsItFor = "Combina protección térmica regulable (ajustada a la corriente nominal del motor) y magnética contra cortocircuitos, con comando manual de marcha/paro.",
            connectionSummary = "Tres bornes de entrada superiores (L1/L2/L3) y tres de salida hacia el motor abajo."
        )
        "FUSIBLE" -> BeginnerGuideText(
            shortDescription = "Elemento de corte por fusión para protección puntual.",
            whatIsItFor = "Interrumpe el circuito fundiendo su elemento interno cuando la corriente supera el valor nominal durante un tiempo determinado. Requiere reemplazo del cartucho tras actuar.",
            connectionSummary = "Entrada superior y salida inferior en serie con la línea protegida."
        )
        "TRANSFORMADOR" -> BeginnerGuideText(
            shortDescription = "Reduce la tensión para circuitos de baja tensión o timbre.",
            whatIsItFor = "Convierte la tensión de red (ej. 220/230 V) a una tensión alterna menor (ej. 24 VAC) para timbres, señalización o comandos de baja tensión.",
            connectionSummary = "Primario de red arriba y secundario de baja tensión abajo."
        )
        "FUENTE" -> BeginnerGuideText(
            shortDescription = "Convierte corriente alterna en continua regulada (DC).",
            whatIsItFor = "Alimenta equipos electrónicos, tiras LED, controladores, módulos KNX o pasarelas de domótica que necesitan corriente continua (como 24 VDC).",
            connectionSummary = "Entrada de red CA arriba (L/N) y salida regulada CC abajo (+ / -)."
        )
        "MEDIDOR" -> BeginnerGuideText(
            shortDescription = "Mide consumo de energía eléctrica en kWh.",
            whatIsItFor = "Registra la energía consumida por la vivienda o un sector específico y puede ofrecer salida de pulsos o comunicación para seguimiento.",
            connectionSummary = "Entrada de red arriba, salida hacia carga abajo y borne opcional de pulsos/bus."
        )
        "BARRA" -> BeginnerGuideText(
            shortDescription = "Distribuye alimentación entre módulos contiguos.",
            whatIsItFor = "Agrupa y puentea de forma ordenada y segura varias protecciones en el mismo riel DIN. Debe verificarse paso, polos, corriente máxima y orientación exacta.",
            connectionSummary = "Dientes de distribución alineados con los bornes de los equipos contiguos."
        )
        "BORNERA" -> BeginnerGuideText(
            shortDescription = "Ordena y vincula conductores dentro del tablero.",
            whatIsItFor = "Facilita la conexión limpia entre el cableado interno del tablero y los cables que salen hacia los ambientes de la vivienda.",
            connectionSummary = "Entradas internas superiores y salidas hacia la instalación inferiores."
        )
        "SALIDA_CIRCUITO" -> BeginnerGuideText(
            shortDescription = "Punto físico donde un circuito sale del tablero hacia la instalación.",
            whatIsItFor = "Representa la salida conectable de un circuito del proyecto (por ejemplo C1 - Iluminación dormitorio). Reúne bornes separados para Fase (L), Neutro (N) y Tierra (PE) y enlaza con la canalización externa.",
            connectionSummary = "Conectá L desde la térmica del circuito, N desde su barra/bornera de neutro y PE desde la barra/bornera de tierra."
        )
        "CONDUCTOR" -> BeginnerGuideText(
            shortDescription = "Cable aislado para transportar energía o señal.",
            whatIsItFor = "Une los dispositivos entre sí y con los circuitos de la vivienda. Su sección en mm² debe verificarse según corriente, método de instalación y tablas oficiales.",
            connectionSummary = "Se define por color reglamentario, material y sección en mm²."
        )
        "TERMINAL" -> BeginnerGuideText(
            shortDescription = "Terminación para cables flexibles en bornes a tornillo.",
            whatIsItFor = "Compacta los filamentos de un cable flexible para lograr un apriete firme y evitar filamentos sueltos dentro del borne.",
            connectionSummary = "Se prensa en el extremo del conductor antes de insertar en el borne."
        )
        "CANALETA" -> BeginnerGuideText(
            shortDescription = "Ordena y guía el recorrido de cables dentro del gabinete.",
            whatIsItFor = "Mantiene separados y protegidos los conductores de potencia, mando y comunicación a lo largo del tablero.",
            connectionSummary = "Montaje interior perimetral o entre filas DIN."
        )
        "GABINETE" -> BeginnerGuideText(
            shortDescription = "Envolvente que aloja y protege los dispositivos DIN.",
            whatIsItFor = "Resguarda las protecciones, bornes y conexiones frente a contactos accidentales, polvo o humedad según su grado IP.",
            connectionSummary = "Incluye rieles DIN y barras de neutro (N) y tierra (PE)."
        )
        else -> BeginnerGuideText(
            shortDescription = "Accesorio auxiliar de montaje, sujeción o rotulado.",
            whatIsItFor = "Complementa el armado prolijo y seguro del tablero eléctrico (prensaestopas, etiquetas, tapas ciegas, etc.).",
            connectionSummary = "Sin conexión eléctrica directa."
        )
    }
}
