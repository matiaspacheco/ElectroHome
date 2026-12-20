package com.example.services

import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.BuildConfig
import com.example.automation.AutomationProtocol
import com.example.core.util.DateFormatUtil
import com.example.data.local.AutomationDeviceEntity
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import com.example.domain.model.SupplyType
import com.example.engineering.ElectricalCalculator
import java.io.ByteArrayOutputStream

data class PdfReportSections(
    val includeOverview: Boolean = true,
    val includeRoomsAndPoints: Boolean = true,
    val includeCircuitsAndCalcs: Boolean = true,
    val includeBoardDiagram: Boolean = true,
    val includeMaterialsBom: Boolean = true,
    val includeAutomation: Boolean = true,
    val includeValidations: Boolean = true
) {
    fun toCsv(): String = buildList {
        if (includeOverview) add("Portada")
        if (includeRoomsAndPoints) add("Ambientes/Puntos")
        if (includeCircuitsAndCalcs) add("Circuitos/Cálculos")
        if (includeBoardDiagram) add("Tablero/Unifilar")
        if (includeMaterialsBom) add("Materiales")
        if (includeAutomation) add("Domótica")
        if (includeValidations) add("Verificaciones")
    }.joinToString(", ")
}

data class GeneratedPdfResult(
    val bytes: ByteArray,
    val pageCount: Int
)

/**
 * Real offline multi-page A4 PDF technical report generator using Android PdfDocument.
 * Always draws data from live SQLite entities and stamps the mandatory disclaimer footer.
 */
object PdfReportGenerator {
    const val MANDATORY_DISCLAIMER =
        "Documento de diseño y asistencia técnica. Requiere revisión profesional. No constituye certificación de una instalación eléctrica ni declaración automática de conformidad normativa."

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f

    fun generate(
        project: ProjectEntity,
        rooms: List<RoomEntity>,
        points: List<ElectricalPointEntity>,
        circuits: List<CircuitEntity>,
        board: BoardEntity?,
        placements: List<BoardPlacementEntity>,
        connections: List<BoardConnectionEntity>,
        devices: List<AutomationDeviceEntity>,
        rules: List<AutomationRuleEntity>,
        sections: PdfReportSections,
        versionTag: String = "Rev 1.0"
    ): GeneratedPdfResult {
        val doc = PdfDocument()
        var pageNum = 0
        var page: PdfDocument.Page? = null
        var canvas = startPage(doc, ++pageNum, project.name, versionTag).also { page = it }.canvas
        var y = 84f

        val analysis = ElectricalCalculator.analyze(
            project = project,
            rooms = rooms,
            points = points,
            circuits = circuits,
            board = board,
            placements = placements
        )

        val titlePaint = Paint().apply { color = Color.rgb(11, 37, 69); textSize = 15f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val h2Paint = Paint().apply { color = Color.rgb(0, 143, 122); textSize = 12f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val bodyPaint = Paint().apply { color = Color.rgb(24, 34, 48); textSize = 9.5f; isAntiAlias = true }
        val mutedPaint = Paint().apply { color = Color.rgb(92, 108, 128); textSize = 8.5f; isAntiAlias = true }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - 64f) {
                doc.finishPage(page!!)
                page = startPage(doc, ++pageNum, project.name, versionTag)
                canvas = page!!.canvas
                y = 70f
            }
        }

        fun sectionHeader(text: String) {
            ensureSpace(32f)
            val bg = Paint().apply { color = Color.rgb(11, 37, 69) }
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 22f), 5f, 5f, bg)
            val tp = Paint().apply { color = Color.WHITE; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            canvas.drawText(text, MARGIN + 10f, y + 14.5f, tp)
            y += 32f
        }

        fun line(text: String, paint: Paint = bodyPaint, step: Float = 13f) {
            ensureSpace(step + 2f)
            val clean = text.replace('\n', ' ').replace('\r', ' ')
            canvas.drawText(clean.take(96), MARGIN + 4f, y, paint)
            y += step
        }

        // Cover / Overview
        if (sections.includeOverview) {
            val heroBg = Paint().apply { color = Color.rgb(233, 244, 252) }
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 116f), 10f, 10f, heroBg)
            canvas.drawText("ElectroHome — Informe Técnico", MARGIN + 16f, y + 26f, titlePaint)
            canvas.drawText(project.name, MARGIN + 16f, y + 48f, h2Paint)
            canvas.drawText("Cliente: ${project.clientName.ifBlank { "Sin especificar" }}", MARGIN + 16f, y + 66f, bodyPaint)
            val loc = listOf(project.address, project.locality, project.province, project.country).filter { it.isNotBlank() }.joinToString(", ")
            canvas.drawText("Ubicación: ${loc.ifBlank { "Sin especificar" }}", MARGIN + 16f, y + 80f, bodyPaint)
            canvas.drawText(
                "Suministro: ${SupplyType.fromName(project.supplyType).label} · ${project.voltage} V / ${project.frequency} Hz · Distribuidora: ${project.utilityCompany.ifBlank { "A confirmar" }}",
                MARGIN + 16f, y + 94f, bodyPaint
            )
            canvas.drawText("Generado: ${DateFormatUtil.formatDateTime(System.currentTimeMillis())} · $versionTag · App v${BuildConfig.VERSION_NAME}", MARGIN + 16f, y + 108f, mutedPaint)
            y += 130f
            if (project.isDemo) {
                line("AVISO: ESTE PROYECTO ESTÁ ETIQUETADO COMO DEMO (DATO DE DEMOSTRACIÓN).", Paint(h2Paint).apply { color = Color.rgb(217, 119, 6) })
            }
            if (project.notes.isNotBlank()) {
                line("Observaciones: ${project.notes}", mutedPaint)
                y += 4f
            }
        }

        // Rooms & Points
        if (sections.includeRoomsAndPoints) {
            sectionHeader("Ambientes (${rooms.size}) y Puntos de Utilización (${points.size})")
            if (rooms.isEmpty()) {
                line("Sin ambientes registrados.")
            } else {
                rooms.forEach { r ->
                    line("• ${r.name} (${r.roomType}) — Superficie: ${if (r.areaM2 > 0) String.format(java.util.Locale.US, "%.2f m²", r.areaM2) else "s/d"} · h=${r.heightM}m")
                }
            }
            y += 6f
            if (points.isEmpty()) {
                line("Sin puntos de utilización registrados.")
            } else {
                val roomMap = rooms.associateBy { it.id }
                val circMap = circuits.associateBy { it.id }
                points.forEach { p ->
                    line("• ${p.quantity}× ${p.name} [${p.pointType}] · ${roomMap[p.roomId]?.name ?: "s/amb."} · ${circMap[p.circuitId]?.code ?: "s/circ."} · ${p.powerW * p.quantity} W")
                }
            }
            y += 8f
        }

        // Circuits & Calculations
        if (sections.includeCircuitsAndCalcs) {
            sectionHeader("Tabla de Circuitos y Cálculos Preliminares Trazables")
            line("Potencia total instalada: ${String.format(java.util.Locale.US, "%.1f W", analysis.totalInstalledW)} | Demanda (fs=${analysis.demandFactor}): ${String.format(java.util.Locale.US, "%.1f W", analysis.demandPowerW)}")
            line("Corriente total estimada: ${analysis.totalEstimatedCurrentA?.let { String.format(java.util.Locale.US, "%.2f A", it) } ?: "Faltan datos"}")
            y += 4f
            if (circuits.isEmpty()) {
                line("No hay circuitos registrados.")
            } else {
                analysis.circuitSummaries.forEach { cs ->
                    val c = cs.circuit
                    line("• ${c.code} ${c.name} [${c.circuitType}] | ${c.phases}F ${c.voltageV}V | P=${cs.effectivePowerW}W | I=${cs.estimatedCurrentA?.let { String.format(java.util.Locale.US, "%.2fA", it) } ?: "s/d"} | ΔV=${cs.voltageDropPercent?.let { String.format(java.util.Locale.US, "%.2f%%", it) } ?: "s/d"} | S=${if (c.sectionMm2 > 0) "${c.sectionMm2}mm²" else "s/d"}")
                }
            }
            y += 4f
            analysis.calculations.take(6).forEach { calc ->
                line("  [${calc.title}] ${calc.formula} → ${calc.result}", mutedPaint, 11.5f)
            }
            y += 8f
        }

        // Board Front Diagram + Connections
        if (sections.includeBoardDiagram) {
            sectionHeader("Plano Frontal del Tablero y Conexiones")
            if (board == null) {
                line("No se configuró un tablero para este proyecto.")
            } else {
                line("${board.name} · ${board.enclosureType} · ${board.rows}×${board.modulesPerRow} mód. DIN · ${board.ipRating} · ${board.widthMm}×${board.heightMm}×${board.depthMm} mm")
                ensureSpace(150f)
                drawBoardDiagram(canvas, board, placements, connections, MARGIN, y, PAGE_W - MARGIN * 2, 128f)
                y += 138f
                line("Conexiones explícitas registradas: ${connections.size}")
                val pMap = placements.associateBy { it.id }
                connections.forEach { conn ->
                    val circPart = if (conn.circuitCode.isNotBlank()) " [${conn.circuitCode}]" else ""
                    line("  • ${pMap[conn.fromPlacementId]?.label ?: "?"} → ${pMap[conn.toPlacementId]?.label ?: "?"}$circPart | ${conn.wireType} ${conn.sectionMm2} (${conn.terminalFrom}→${conn.terminalTo})", mutedPaint, 11.5f)
                }
            }
            y += 8f
        }

        // Materials BOM
        if (sections.includeMaterialsBom) {
            sectionHeader("Listado Consolidado de Materiales (Preliminar)")
            val groupedBoard = placements.groupBy { it.model }
            if (groupedBoard.isEmpty() && points.isEmpty()) {
                line("Sin elementos cargados en tablero ni puntos de utilización.")
            } else {
                groupedBoard.forEach { (model, list) ->
                    line("• ${list.size}× $model (${if (list.first().isGeneric) "GENÉRICO" else list.first().manufacturer})")
                }
                points.groupBy { it.name }.forEach { (name, list) ->
                    line("• ${list.sumOf { it.quantity }}× $name (punto de utilización)")
                }
            }
            y += 8f
        }

        // Automation
        if (sections.includeAutomation) {
            sectionHeader("Domótica Residencial (${devices.size} disp. · ${rules.size} reglas)")
            if (devices.isEmpty() && rules.isEmpty()) {
                line("Sin dispositivos ni automatizaciones configuradas.")
            } else {
                devices.forEach { d ->
                    val proto = AutomationProtocol.fromName(d.protocol)
                    line("• ${d.name} [${d.category}] · ${proto.label}${if (d.matterTransport.isNotBlank()) " (${d.matterTransport})" else ""} · Estado seguro: ${d.safeState}")
                }
                y += 4f
                rules.forEach { r ->
                    line("  Regla [${if (r.enabled) "Activa" else "Inactiva"}] ${r.name}: ${r.triggerType} → ${r.conditionSummary} → ${r.actionCommand}", mutedPaint, 11.5f)
                }
            }
            y += 8f
        }

        // Validations
        if (sections.includeValidations) {
            sectionHeader("Verificaciones, Advertencias y Datos No Verificados")
            analysis.rules.forEach { r ->
                line("• [${r.status.label.uppercase()}] ${r.title} — ${r.reason}")
                line("   Fuente: ${r.source} · Edición: ${r.edition}", mutedPaint, 11f)
            }
        }

        doc.finishPage(page!!)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return GeneratedPdfResult(bytes = out.toByteArray(), pageCount = pageNum)
    }

    private fun startPage(doc: PdfDocument, pageNum: Int, projectName: String, versionTag: String): PdfDocument.Page {
        val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
        val p = doc.startPage(info)
        val c = p.canvas
        val hdrPaint = Paint().apply { color = Color.rgb(11, 37, 69); strokeWidth = 1f }
        val smallPaint = Paint().apply { color = Color.rgb(92, 108, 128); textSize = 8f; isAntiAlias = true }
        val warnPaint = Paint().apply { color = Color.rgb(180, 83, 9); textSize = 7.2f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        // Top running header
        c.drawText("ElectroHome · $projectName · $versionTag", MARGIN, 28f, smallPaint)
        c.drawText("Página $pageNum", PAGE_W - MARGIN - 42f, 28f, smallPaint)
        c.drawLine(MARGIN, 36f, PAGE_W - MARGIN, 36f, hdrPaint)

        // Bottom mandatory disclaimer footer on every page (word-boundary wrap)
        c.drawLine(MARGIN, PAGE_H - 46f, PAGE_W - MARGIN, PAGE_H - 46f, hdrPaint)
        val splitIdx = MANDATORY_DISCLAIMER.lastIndexOf(' ', 108).takeIf { it > 0 } ?: 108
        c.drawText(MANDATORY_DISCLAIMER.substring(0, splitIdx).trim(), MARGIN, PAGE_H - 34f, warnPaint)
        c.drawText(MANDATORY_DISCLAIMER.substring(splitIdx).trim(), MARGIN, PAGE_H - 23f, warnPaint)
        return p
    }

    private fun drawBoardDiagram(
        canvas: android.graphics.Canvas,
        board: BoardEntity,
        placements: List<BoardPlacementEntity>,
        connections: List<BoardConnectionEntity>,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        val framePaint = Paint().apply { color = Color.rgb(220, 229, 239) }
        val innerPaint = Paint().apply { color = Color.rgb(248, 250, 253) }
        val railPaint = Paint().apply { color = Color.rgb(160, 174, 192) }
        val boxStroke = Paint().apply { color = Color.rgb(11, 37, 69); style = Paint.Style.STROKE; strokeWidth = 1f }
        val devFill = Paint().apply { color = Color.rgb(218, 237, 255) }
        val labelPaint = Paint().apply { color = Color.rgb(11, 37, 69); textSize = 7.5f; textAlign = Paint.Align.CENTER; isAntiAlias = true }
        val wirePaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 1.4f; isAntiAlias = true }

        canvas.drawRoundRect(RectF(x, y, x + width, y + height), 6f, 6f, framePaint)
        canvas.drawRoundRect(RectF(x + 8f, y + 8f, x + width - 8f, y + height - 8f), 4f, 4f, innerPaint)

        val rows = board.rows.coerceAtLeast(1)
        val innerW = width - 24f
        val innerH = height - 24f
        val rowH = innerH / rows
        val modW = innerW / board.modulesPerRow.coerceAtLeast(1)
        val rects = mutableMapOf<String, RectF>()

        for (r in 0 until rows) {
            val ry = y + 12f + r * rowH
            canvas.drawRect(x + 12f, ry + rowH * 0.4f, x + 12f + innerW, ry + rowH * 0.6f, railPaint)
            placements.filter { it.rowIndex == r }.forEach { pl ->
                val px = x + 12f + pl.startModule * modW
                val pw = (pl.moduleWidth.coerceAtLeast(1)) * modW - 1f
                val rect = RectF(px, ry + 4f, px + pw, ry + rowH - 4f)
                rects[pl.id] = rect
                canvas.drawRoundRect(rect, 3f, 3f, devFill)
                canvas.drawRoundRect(rect, 3f, 3f, boxStroke)
                canvas.drawText(pl.label, rect.centerX(), rect.centerY() + 2.5f, labelPaint)
            }
        }

        val placementsById = placements.associateBy { it.id }
        connections.forEachIndexed { idx, conn ->
            val from = placementsById[conn.fromPlacementId] ?: return@forEachIndexed
            val to = placementsById[conn.toPlacementId] ?: return@forEachIndexed
            val fRect = rects[from.id] ?: return@forEachIndexed
            val tRect = rects[to.id] ?: return@forEachIndexed
            val fAnchor = com.example.domain.model.TerminalAnchorDefaults.resolveAnchor(from, conn.fromTerminalId, conn.terminalFrom, isOrigin = true)
            val tAnchor = com.example.domain.model.TerminalAnchorDefaults.resolveAnchor(to, conn.toTerminalId, conn.terminalTo, isOrigin = false)
            val sx = fRect.left + fAnchor.normX * fRect.width()
            val sy = fRect.top + fAnchor.normY * fRect.height()
            val ex = tRect.left + tAnchor.normX * tRect.width()
            val ey = tRect.top + tAnchor.normY * tRect.height()
            val midY = if (from.rowIndex == to.rowIndex) fRect.bottom + 3f + (idx % 3) * 2f else (sy + ey) / 2f
            wirePaint.color = com.example.domain.model.WireType.fromName(conn.wireType).hexColor.toInt()
            canvas.drawLine(sx, sy, sx, midY, wirePaint)
            canvas.drawLine(sx, midY, ex, midY, wirePaint)
            canvas.drawLine(ex, midY, ex, ey, wirePaint)
        }
    }
}
