package com.example.data.local

import com.example.domain.model.ComponentFamily
import com.example.domain.model.MountingType

/**
 * Clearly marked generic baseline catalog covering all required component families.
 * Zero invented brand/model specifications — every entry explicitly carries isGeneric = true.
 */
object GenericCatalogSeed {
    fun buildDefaultItems(): List<CatalogComponentEntity> = listOf(
        // Termomagnéticos
        genericDin(
            id = "gen_tm_1p_10c",
            family = ComponentFamily.TERMOMAGNETICO,
            name = "Termomagnética 1P 10A Curva C",
            description = "Interruptor termomagnético monopolar genérico para referencia de iluminación.",
            poles = 1, currentA = 10.0, voltageV = 230, curve = "C", breakingKa = 6.0,
            dinModules = 1, widthMm = 18.0, section = "1.5 - 10 mm²",
            aliases = "pia,termica,disyuntor termico,mcb,10a"
        ),
        genericDin(
            id = "gen_tm_2p_16c",
            family = ComponentFamily.TERMOMAGNETICO,
            name = "Termomagnética 2P 16A Curva C",
            description = "Interruptor termomagnético bipolar genérico para referencia de circuitos TUG.",
            poles = 2, currentA = 16.0, voltageV = 230, curve = "C", breakingKa = 6.0,
            dinModules = 2, widthMm = 36.0, section = "1.5 - 16 mm²",
            aliases = "pia,termica,bipolar,mcb,16a"
        ),
        genericDin(
            id = "gen_tm_2p_25c",
            family = ComponentFamily.TERMOMAGNETICO,
            name = "Termomagnética 2P 25A Curva C",
            description = "Interruptor termomagnético bipolar genérico de cabecera o circuito especial.",
            poles = 2, currentA = 25.0, voltageV = 230, curve = "C", breakingKa = 6.0,
            dinModules = 2, widthMm = 36.0, section = "2.5 - 25 mm²",
            aliases = "pia,termica,bipolar,mcb,25a"
        ),
        genericDin(
            id = "gen_tm_4p_32c",
            family = ComponentFamily.TERMOMAGNETICO,
            name = "Termomagnética 4P 32A Curva C",
            description = "Interruptor termomagnético tetrapolar genérico para tableros trifásicos.",
            poles = 4, currentA = 32.0, voltageV = 400, curve = "C", breakingKa = 6.0,
            dinModules = 4, widthMm = 72.0, section = "4 - 25 mm²",
            aliases = "pia,termica,tetrapolar,trifasica,32a"
        ),
        // Diferenciales
        genericDin(
            id = "gen_id_2p_40_30",
            family = ComponentFamily.DIFERENCIAL,
            name = "Diferencial 2P 40A 30mA",
            description = "Interruptor diferencial bipolar genérico para protección contra fugas.",
            poles = 2, currentA = 40.0, voltageV = 230, diffMa = 30,
            dinModules = 2, widthMm = 36.0, section = "2.5 - 25 mm²",
            aliases = "disyuntor,rcd,rccb,salvavidas,30ma"
        ),
        genericDin(
            id = "gen_id_4p_40_30",
            family = ComponentFamily.DIFERENCIAL,
            name = "Diferencial 4P 40A 30mA",
            description = "Interruptor diferencial tetrapolar genérico para suministro trifásico.",
            poles = 4, currentA = 40.0, voltageV = 400, diffMa = 30,
            dinModules = 4, widthMm = 72.0, section = "4 - 25 mm²",
            aliases = "disyuntor,tetrapolar,rcd,30ma"
        ),
        // Protector de tensión
        genericDin(
            id = "gen_pt_2p_40",
            family = ComponentFamily.PROTECTOR_TENSION,
            name = "Protector de Tensión 2P 40A",
            description = "Rele protector contra alta/baja tensión con reconexión configurable (referencia).",
            poles = 2, currentA = 40.0, voltageV = 230,
            dinModules = 2, widthMm = 36.0, section = "2.5 - 16 mm²",
            aliases = "rele tension,alta baja tension,supervisor tension"
        ),
        // DPS
        genericDin(
            id = "gen_dps_t2_2p",
            family = ComponentFamily.DPS,
            name = "DPS Tipo 2 · 2P (Descargador)",
            description = "Dispositivo de protección contra sobretensiones transitorias tipo 2 (genérico).",
            poles = 2, currentA = 0.0, voltageV = 275,
            dinModules = 2, widthMm = 36.0, section = "4 - 16 mm²",
            aliases = "descargador,supresor,rayo,sobretension,spd"
        ),
        genericDin(
            id = "gen_dps_t12_4p",
            family = ComponentFamily.DPS,
            name = "DPS Tipo 1+2 · 4P (Trifásico)",
            description = "Descargador de sobretensiones combinado genérico para entrada trifásica.",
            poles = 4, currentA = 0.0, voltageV = 440,
            dinModules = 4, widthMm = 72.0, section = "6 - 25 mm²",
            aliases = "descargador,spd,tipo 1,tipo 2,trifasico"
        ),
        // Contactor, Relé, Temporizador, Guardamotor
        genericDin(
            id = "gen_cont_2p_25",
            family = ComponentFamily.CONTACTOR,
            name = "Contactor Modular 2P 25A",
            description = "Contactor de maniobra modular genérico para cargas o automatización.",
            poles = 2, currentA = 25.0, voltageV = 230,
            dinModules = 2, widthMm = 36.0, section = "1.5 - 10 mm²",
            aliases = "contactor,bobina,maniobra"
        ),
        genericDin(
            id = "gen_rele_1p_16",
            family = ComponentFamily.RELE,
            name = "Relé Modular 1P 16A",
            description = "Relé de interfaz genérico para riel DIN 35mm.",
            poles = 1, currentA = 16.0, voltageV = 230,
            dinModules = 1, widthMm = 18.0, section = "0.75 - 2.5 mm²",
            aliases = "rele,telerruptor,interfaz"
        ),
        genericDin(
            id = "gen_temp_din_1m",
            family = ComponentFamily.TEMPORIZADOR,
            name = "Temporizador Horario DIN 1M",
            description = "Interruptor horario modular genérico (programación diaria/semanal).",
            poles = 1, currentA = 16.0, voltageV = 230,
            dinModules = 1, widthMm = 18.0, section = "1 - 2.5 mm²",
            aliases = "timer,reloj,horario,temporizador"
        ),
        genericDin(
            id = "gen_gm_3p_10",
            family = ComponentFamily.GUARDAMOTOR,
            name = "Guardamotor 3P (rango genérico)",
            description = "Protección magnetotérmica regulable genérica para motores / bombas.",
            poles = 3, currentA = 10.0, voltageV = 400,
            dinModules = 3, widthMm = 45.0, section = "1.5 - 6 mm²",
            aliases = "guardamotor,bomba,motor"
        ),
        // Transformador y Fuente
        genericDin(
            id = "gen_trafo_24v",
            family = ComponentFamily.TRANSFORMADOR,
            name = "Transformador DIN 230/24VAC",
            description = "Transformador modular de comando/timbre genérico.",
            poles = 2, currentA = 1.5, voltageV = 24,
            dinModules = 2, widthMm = 36.0, section = "0.75 - 2.5 mm²",
            aliases = "trafo,timbre,24vac"
        ),
        genericDin(
            id = "gen_psu_24v_dc",
            family = ComponentFamily.FUENTE,
            name = "Fuente Conmutada DIN 24VDC",
            description = "Fuente de alimentación genérica para controladores o domótica.",
            poles = 2, currentA = 2.5, voltageV = 24,
            dinModules = 3, widthMm = 54.0, section = "0.75 - 2.5 mm²",
            aliases = "fuente,power supply,24vdc,knx,domotica"
        ),
        // Barras / Peines
        genericDin(
            id = "gen_peine_2p_12m",
            family = ComponentFamily.BARRA,
            name = "Peine de Conexión 2P (12 mód.)",
            description = "Peine distribuidor genérico. Verificar paso, polos, corriente y orientación antes de usar.",
            poles = 2, currentA = 63.0, voltageV = 230,
            dinModules = 1, widthMm = 18.0, section = "Equivalente 10-16 mm²",
            aliases = "peine,barra,puente,busbar"
        ),
        // Borneras / Repartidores (includes configurable alias "botineras")
        genericDin(
            id = "gen_born_din_4",
            family = ComponentFamily.BORNERA,
            name = "Bornera de Paso DIN 4mm²",
            description = "Bloque terminal modular genérico para ordenamiento de conductores y salidas.",
            poles = 1, currentA = 32.0, voltageV = 400,
            dinModules = 1, widthMm = 6.2, section = "0.5 - 4 mm²",
            aliases = "bornera,botinera,botineras,bloque terminal,repartidor,bornes"
        ),
        genericDin(
            id = "gen_rep_din_4p",
            family = ComponentFamily.BORNERA,
            name = "Repartidor Modular 4P",
            description = "Bornera repartidora multipolar genérica para distribución en tablero.",
            poles = 4, currentA = 100.0, voltageV = 400,
            dinModules = 4, widthMm = 72.0, section = "2.5 - 25 mm²",
            aliases = "repartidor,bornera,botinera,botineras,distribuidor"
        ),
        // Fusible y Medidor
        genericDin(
            id = "gen_fus_1p_16",
            family = ComponentFamily.FUSIBLE,
            name = "Portafusible DIN 1P (10×38)",
            description = "Base portafusible modular genérica para cartucho cilíndrico 10×38 mm (sin especificar marca).",
            poles = 1, currentA = 16.0, voltageV = 400,
            dinModules = 1, widthMm = 18.0, section = "1 - 10 mm²",
            aliases = "fusible,portafusible,cartucho,10x38"
        ),
        genericDin(
            id = "gen_med_din_2m",
            family = ComponentFamily.MEDIDOR,
            name = "Medidor de Energía DIN 1F",
            description = "Medidor modular genérico de energía activa (kWh) monofásico con visor LCD y pulso.",
            poles = 2, currentA = 45.0, voltageV = 230,
            dinModules = 2, widthMm = 36.0, section = "2.5 - 16 mm²",
            aliases = "medidor,consumo,kwh,vatimetro,contador"
        ),
        // Conductores, Terminales, Canaletas, Gabinetes, Accesorios (Non-DIN)
        CatalogComponentEntity(
            id = "gen_cond_25",
            family = ComponentFamily.CONDUCTOR.name,
            name = "Conductor Unipolar 2.5 mm²",
            description = "Conductor flexible unipolar aislado genérico. Capacidad de corriente a verificar según tabla normativa vigente.",
            admissibleSectionMm2 = "2.5 mm²",
            voltageV = 450,
            dinModules = 0,
            mountingType = MountingType.CABLEADO.name,
            searchAliases = "cable,conductor,unipolar,tug,2.5",
            isGeneric = true,
            isCustom = false
        ),
        CatalogComponentEntity(
            id = "gen_term_tif",
            family = ComponentFamily.TERMINAL.name,
            name = "Puntera Hueca / Terminal TIF",
            description = "Terminal preaislado genérico para cable flexible en bornes DIN.",
            admissibleSectionMm2 = "1.5 - 6 mm²",
            dinModules = 0,
            mountingType = MountingType.CABLEADO.name,
            searchAliases = "puntera,terminal,ferrule,tif,ojetillo",
            isGeneric = true,
            isCustom = false
        ),
        CatalogComponentEntity(
            id = "gen_canaleta_ran",
            family = ComponentFamily.CANALETA.name,
            name = "Canaleta Ranurada 40×60 mm",
            description = "Canaleta plástica ranurada genérica para cableado ordenado en tableros.",
            widthMm = 40.0, heightMm = 60.0,
            dinModules = 0,
            mountingType = MountingType.SUPERFICIE.name,
            searchAliases = "canaleta,riel din,cableducto",
            isGeneric = true,
            isCustom = false
        ),
        CatalogComponentEntity(
            id = "gen_gab_24m",
            family = ComponentFamily.GABINETE.name,
            name = "Gabinete DIN 24 Módulos (2×12)",
            description = "Envolvente modular genérica para 2 filas de 12 módulos DIN. Confirmar dimensiones exactas con fabricante.",
            widthMm = 340.0, heightMm = 460.0, depthMm = 110.0,
            dinModules = 0,
            mountingType = MountingType.EMPOTRAR.name,
            searchAliases = "gabinete,caja,tablero,envolvente,24 modulos",
            isGeneric = true,
            isCustom = false
        ),
        CatalogComponentEntity(
            id = "gen_acc_prensa",
            family = ComponentFamily.ACCESORIO.name,
            name = "Prensaestopa / Identificador",
            description = "Accesorios genéricos de acometida, sujeción y rotulado de circuitos.",
            dinModules = 0,
            mountingType = MountingType.SUPERFICIE.name,
            searchAliases = "prensaestopa,identificador,etiqueta,tapa ciega,accesorio",
            isGeneric = true,
            isCustom = false
        ),
        // Ampliación Catálogo Maestro (v1.2.0): Interruptor general, DPS T1/T3, Barras y Borneras L/N/PE, Puente, Riel DIN
        genericDin(
            id = "gen_ig_2p_40",
            family = ComponentFamily.TERMOMAGNETICO,
            name = "Interruptor General 2P 40A",
            description = "Interruptor general de cabecera genérico para tablero seccional o principal (a confirmar con proyecto).",
            poles = 2, currentA = 40.0, voltageV = 230, curve = "C", breakingKa = 6.0,
            dinModules = 2, widthMm = 36.0, section = "4 - 25 mm²",
            aliases = "interruptor general,ig,cabecera,corte general"
        ),
        genericDin(
            id = "gen_dps_t1_4p",
            family = ComponentFamily.DPS,
            name = "DPS Tipo 1 · 4P (Descarga directa)",
            description = "Descargador tipo 1 genérico para acometida principal. Verificar parámetros Iimp y Up con fabricante.",
            poles = 4, currentA = 0.0, voltageV = 440,
            dinModules = 4, widthMm = 72.0, section = "6 - 25 mm²",
            aliases = "dps tipo 1,spd tipo 1,descarga directa,rayo"
        ),
        genericDin(
            id = "gen_dps_t3_2p",
            family = ComponentFamily.DPS,
            name = "DPS Tipo 3 · 2P (Protección fina)",
            description = "Descargador tipo 3 genérico para equipos sensibles. Confirmar coordinación con DPS T1/T2.",
            poles = 2, currentA = 0.0, voltageV = 275,
            dinModules = 1, widthMm = 18.0, section = "1.5 - 4 mm²",
            aliases = "dps tipo 3,spd tipo 3,proteccion fina,sensible"
        ),
        genericDin(
            id = "gen_barra_fase_l",
            family = ComponentFamily.BARRA,
            name = "Barra de Distribución de Fase (L)",
            description = "Barra distribuidora genérica para fases (L). Mantener estrictamente aislada de Neutro (N) y Tierra (PE).",
            poles = 1, currentA = 80.0, voltageV = 400,
            dinModules = 4, widthMm = 72.0, section = "4 - 16 mm²",
            aliases = "barra fase,distribuidor fase,barra l,peine fase"
        ),
        genericDin(
            id = "gen_barra_neutro_n",
            family = ComponentFamily.BARRA,
            name = "Barra de Neutro (N) · 8 bornes",
            description = "Barra exclusiva de Neutro (N) genérica aislada del chasis. NO unir genéricamente con PE dentro del tablero.",
            poles = 1, currentA = 80.0, voltageV = 230,
            dinModules = 4, widthMm = 72.0, section = "1.5 - 16 mm²",
            aliases = "barra neutro,neutro,barra n,azul,n"
        ),
        genericDin(
            id = "gen_barra_pe",
            family = ComponentFamily.BARRA,
            name = "Barra de Puesta a Tierra (PE) · 8 bornes",
            description = "Barra exclusiva de puesta a tierra (PE) verde/amarillo genérica. Separada del Neutro (N) dentro del tablero.",
            poles = 1, currentA = 80.0, voltageV = 0,
            dinModules = 4, widthMm = 72.0, section = "1.5 - 16 mm²",
            aliases = "barra tierra,puesta a tierra,barra pe,pe,verde amarillo"
        ),
        genericDin(
            id = "gen_born_dist_2p",
            family = ComponentFamily.BORNERA,
            name = "Bornera de Distribución Modular",
            description = "Bornera de distribución genérica para derivación ordenada de salidas dentro del tablero.",
            poles = 2, currentA = 41.0, voltageV = 400,
            dinModules = 2, widthMm = 36.0, section = "1.5 - 10 mm²",
            aliases = "bornera distribucion,repartidor,derivacion,bornes"
        ),
        genericDin(
            id = "gen_born_neutro_n",
            family = ComponentFamily.BORNERA,
            name = "Bornera de Neutro (N) · Configurable",
            description = "Bloque de borneras exclusivas para Neutro (N) de circuitos de salida. Mantener aislada de PE.",
            poles = 4, currentA = 32.0, voltageV = 230,
            dinModules = 3, widthMm = 54.0, section = "0.75 - 10 mm²",
            aliases = "bornera neutro,bornera n,neutro salida,azul"
        ),
        genericDin(
            id = "gen_born_pe",
            family = ComponentFamily.BORNERA,
            name = "Bornera de Protección (PE) · Configurable",
            description = "Bloque de borneras exclusivas para conductor de protección a tierra (PE) hacia los circuitos.",
            poles = 4, currentA = 32.0, voltageV = 0,
            dinModules = 3, widthMm = 54.0, section = "0.75 - 10 mm²",
            aliases = "bornera tierra,bornera pe,proteccion tierra,pe"
        ),
        genericDin(
            id = "gen_salida_circuito",
            family = ComponentFamily.SALIDA_CIRCUITO,
            name = "Salida de Circuito (L / N / PE)",
            description = "Elemento físico conectable que marca la salida de un circuito desde el tablero hacia su canalización externa. Mantiene bornes L, N y PE separados.",
            poles = 3, currentA = 32.0, voltageV = 230,
            dinModules = 2, widthMm = 36.0, section = "0.75 - 10 mm²",
            aliases = "salida de circuito,salida circuito,salida,borne salida,canalizacion"
        ),
        genericDin(
            id = "gen_puente_elec",
            family = ComponentFamily.BARRA,
            name = "Puente Eléctrico Aislado",
            description = "Puente conductor aislado genérico para vincular bornes contiguos del mismo potencial.",
            poles = 1, currentA = 40.0, voltageV = 400,
            dinModules = 1, widthMm = 18.0, section = "2.5 - 10 mm²",
            aliases = "puente electrico,puente,jumper,peine"
        ),
        CatalogComponentEntity(
            id = "gen_riel_din_35",
            family = ComponentFamily.CANALETA.name,
            name = "Riel DIN 35 mm (Soporte modular)",
            description = "Perfil metálico normalizado DIN 35×7,5 mm genérico para montaje de protecciones y borneras.",
            widthMm = 35.0, heightMm = 7.5,
            dinModules = 0,
            mountingType = MountingType.RIEL_DIN.name,
            searchAliases = "riel din,riel 35mm,soporte din,omega",
            isGeneric = true,
            isCustom = false
        )
    )

    private fun genericDin(
        id: String,
        family: ComponentFamily,
        name: String,
        description: String,
        poles: Int,
        currentA: Double,
        voltageV: Int,
        curve: String = "",
        diffMa: Int = 0,
        breakingKa: Double = 0.0,
        dinModules: Int,
        widthMm: Double,
        section: String,
        aliases: String
    ): CatalogComponentEntity = CatalogComponentEntity(
        id = id,
        family = family.name,
        name = name,
        manufacturer = "Genérico (sin marca)",
        model = "Referencia genérica",
        description = description,
        declaredStandard = "A confirmar según fabricante / IRAM / IEC",
        poles = poles,
        ratedCurrentA = currentA,
        voltageV = voltageV,
        curveType = curve,
        differentialMa = diffMa,
        breakingCapacityKa = breakingKa,
        admissibleSectionMm2 = section,
        widthMm = widthMm,
        heightMm = 85.0,
        depthMm = 70.0,
        dinModules = dinModules,
        mountingType = MountingType.RIEL_DIN.name,
        compatibilities = "Confirmar compatibilidad real antes de ejecutar la obra.",
        sourceInfo = "Dato genérico de referencia — no corresponde a marca/modelo real",
        searchAliases = aliases,
        isGeneric = true,
        isCustom = false
    )
}
