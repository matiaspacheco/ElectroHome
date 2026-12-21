package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.domain.model.EarthingScheme
import com.example.domain.model.ElectricalTerminalCompatibility
import com.example.domain.model.PanelCircuitRow
import com.example.ui.theme.ElectroHomeThemeExtras
import java.util.Locale

/**
 * Vista C: Esquema unifilar dinámico generado directamente desde los mismos datos SQLite
 * (tablero, cabecera, diferencial, barras N/PE, circuitos incorporados, protecciones y canalizaciones).
 */
@Composable
fun UnifilarDiagramCanvas(
    board: BoardEntity?,
    placements: List<BoardPlacementEntity>,
    circuitRows: List<PanelCircuitRow>,
    earthingScheme: EarthingScheme,
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    val cs = MaterialTheme.colorScheme
    val generalProt = placements.firstOrNull {
        it.family == "TERMOMAGNETICO" && (it.label.contains("IG", ignoreCase = true) ||
            it.model.contains("general", ignoreCase = true) || it.zoneId == "PROTECCION_GENERAL")
    } ?: placements.firstOrNull { it.family == "TERMOMAGNETICO" }
    val diffProt = placements.firstOrNull { it.family == "DIFERENCIAL" }
    val hasNeutral = placements.any { ElectricalTerminalCompatibility.isNeutralPlacement(it) }
    val hasPe = placements.any { ElectricalTerminalCompatibility.isPePlacement(it) }
    val incorporated = circuitRows.filter { it.isIncorporated }
    val pending = circuitRows.filter { !it.isIncorporated }

    val canvasMinWidth = (incorporated.size.coerceAtLeast(3) * 165).dp
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.surfaceVariant.copy(alpha = 0.25f))
            .verticalScroll(vScroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = cs.surface,
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Esquema unifilar · ${board?.name ?: "Sin tablero"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Esquema de tierra: ${earthingScheme.label} · ${incorporated.size} circuito(s) incorporado(s) · ${pending.size} pendiente(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        if (board == null) {
            Surface(color = extra.infoBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = extra.info, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Creá un tablero para visualizar su esquema unifilar.", style = MaterialTheme.typography.bodySmall)
                }
            }
            return@Column
        }

        Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(hScroll)
        ) {
            val branchCount = incorporated.size.coerceAtLeast(1)
            val widthDp = canvasMinWidth.coerceAtLeast(520.dp)
            val heightDp = 420.dp
            val lineColor = cs.onSurface
            val accentColor = cs.primary
            val neutralColor = Color(0xFF1E88E5)
            val peColor = Color(0xFF2E9E45)
            val warnColor = Color(0xFFF59E0B)
            val okColor = Color(0xFF16A34A)
            val textColor = android.graphics.Color.parseColor(
                if (cs.onSurface.red > 0.5f) "#F1F5F9" else "#0F172A"
            )
            val subTextColor = android.graphics.Color.parseColor(
                if (cs.onSurface.red > 0.5f) "#94A3B8" else "#475569"
            )

            Box(modifier = Modifier.width(widthDp).height(heightDp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val centerX = size.width / 2f
                    val paintTitle = android.graphics.Paint().apply {
                        color = textColor
                        textSize = 26f
                        isAntiAlias = true
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    val paintSub = android.graphics.Paint().apply {
                        color = subTextColor
                        textSize = 20f
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    val paintLeft = android.graphics.Paint().apply {
                        color = subTextColor
                        textSize = 19f
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.LEFT
                    }

                    // 1. Supply box
                    val supW = 240f
                    val supH = 48f
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.14f),
                        topLeft = Offset(centerX - supW / 2f, 0f),
                        size = Size(supW, supH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(centerX - supW / 2f, 0f),
                        size = Size(supW, supH),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(2.5f)
                    )
                    drawContext.canvas.nativeCanvas.drawText("ALIMENTACIÓN / RED", centerX, 32f, paintTitle)

                    // 2. Main protection
                    val yAfterSup = 92f
                    drawLine(lineColor, Offset(centerX, supH), Offset(centerX, yAfterSup), strokeWidth = 4f)
                    val mainLabel = generalProt?.let {
                        "${it.label} · ${it.poles}P ${if (it.ratedCurrentA > 0) "${it.ratedCurrentA.toInt()}A" else ""}"
                    } ?: "Prot. General (pendiente)"
                    drawRoundRect(
                        color = (if (generalProt != null) accentColor else warnColor).copy(alpha = 0.14f),
                        topLeft = Offset(centerX - 150f, yAfterSup),
                        size = Size(300f, 52f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = if (generalProt != null) accentColor else warnColor,
                        topLeft = Offset(centerX - 150f, yAfterSup),
                        size = Size(300f, 52f),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(2.5f)
                    )
                    drawContext.canvas.nativeCanvas.drawText(mainLabel, centerX, yAfterSup + 34f, paintTitle)

                    // 3. RCD / Diferencial
                    val yAfterMain = 186f
                    drawLine(lineColor, Offset(centerX, yAfterSup + 52f), Offset(centerX, yAfterMain), strokeWidth = 4f)
                    val diffLabel = diffProt?.let {
                        "${it.label} · ${it.ratedCurrentA.toInt()}A / ${it.differentialMa}mA"
                    } ?: "Diferencial (pendiente)"
                    drawRoundRect(
                        color = (if (diffProt != null) Color(0xFF008F7A) else warnColor).copy(alpha = 0.14f),
                        topLeft = Offset(centerX - 160f, yAfterMain),
                        size = Size(320f, 52f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = if (diffProt != null) Color(0xFF008F7A) else warnColor,
                        topLeft = Offset(centerX - 160f, yAfterMain),
                        size = Size(320f, 52f),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(2.5f)
                    )
                    drawContext.canvas.nativeCanvas.drawText(diffLabel, centerX, yAfterMain + 34f, paintTitle)

                    // 4. Distribution busbars (L / N / PE strictly separated!)
                    val busY = 278f
                    val busLeft = 36f
                    val busRight = size.width - 36f
                    drawLine(lineColor, Offset(centerX, yAfterMain + 52f), Offset(centerX, busY), strokeWidth = 4f)
                    drawLine(Color(0xFFE53935), Offset(busLeft, busY), Offset(busRight, busY), strokeWidth = 6f)
                    drawLine(neutralColor, Offset(busLeft, busY + 14f), Offset(busRight, busY + 14f), strokeWidth = if (hasNeutral) 5f else 3f,
                        pathEffect = if (hasNeutral) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    drawLine(peColor, Offset(busLeft, busY + 30f), Offset(busRight, busY + 30f), strokeWidth = if (hasPe) 5f else 3f,
                        pathEffect = if (hasPe) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))

                    drawContext.canvas.nativeCanvas.drawText("L", busLeft - 20f, busY + 6f, paintLeft)
                    drawContext.canvas.nativeCanvas.drawText("N", busLeft - 20f, busY + 21f, paintLeft)
                    drawContext.canvas.nativeCanvas.drawText("PE", busLeft - 28f, busY + 37f, paintLeft)

                    if (incorporated.isEmpty()) {
                        drawContext.canvas.nativeCanvas.drawText(
                            "Incorporá circuitos desde «Circuitos del proyecto» para completar las derivaciones.",
                            centerX,
                            busY + 120f,
                            paintSub
                        )
                    } else {
                        val step = (busRight - busLeft) / branchCount
                        incorporated.forEachIndexed { idx, row ->
                            val bx = busLeft + step * idx + step / 2f
                            drawLine(Color(0xFFE53935), Offset(bx, busY), Offset(bx, busY + 68f), strokeWidth = 3.5f)
                            drawCircle(neutralColor, radius = 4f, center = Offset(bx - 12f, busY + 14f))
                            drawCircle(peColor, radius = 4f, center = Offset(bx + 12f, busY + 30f))

                            val boxW = (step - 16f).coerceIn(130f, 195f)
                            val boxH = 126f
                            val topY = busY + 68f
                            val statusCol = when {
                                row.protectionPlacement == null -> warnColor
                                row.outputConduit != null && row.neutralPlacement != null && row.pePlacement != null -> okColor
                                else -> accentColor
                            }
                            drawRoundRect(
                                color = statusCol.copy(alpha = 0.08f),
                                topLeft = Offset(bx - boxW / 2f, topY),
                                size = Size(boxW, boxH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            drawRoundRect(
                                color = statusCol,
                                topLeft = Offset(bx - boxW / 2f, topY),
                                size = Size(boxW, boxH),
                                cornerRadius = CornerRadius(10f, 10f),
                                style = Stroke(2f)
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                row.circuit.code,
                                bx,
                                topY + 26f,
                                paintTitle
                            )
                            val protText = row.protectionPlacement?.let {
                                "${it.label} ${if (it.ratedCurrentA > 0) "${it.ratedCurrentA.toInt()}A" else ""}".trim()
                            } ?: "Sin prot."
                            drawContext.canvas.nativeCanvas.drawText(protText.take(18), bx, topY + 50f, paintSub)
                            val secText = row.link?.phaseSectionMm2?.ifBlank {
                                if (row.circuit.sectionMm2 > 0) "${row.circuit.sectionMm2} mm²" else "Secc. s/d"
                            } ?: "Secc. s/d"
                            drawContext.canvas.nativeCanvas.drawText(
                                "$secText · ${String.format(Locale.US, "%.1f", row.calculatedCurrentA)}A",
                                bx,
                                topY + 72f,
                                paintSub
                            )
                            val outText = row.outputConduit?.name?.take(18) ?: "Sin canalización"
                            drawContext.canvas.nativeCanvas.drawText(outText, bx, topY + 94f, paintSub)
                            val roomText = row.roomNames.joinToString("/").ifBlank { "Sin amb." }.take(18)
                            drawContext.canvas.nativeCanvas.drawText(
                                "$roomText (${row.pointCount} pts)",
                                bx,
                                topY + 114f,
                                paintSub
                            )
                        }
                    }
                }
            }
        }

        Surface(color = extra.infoBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                "Nota técnica: N y PE se dibujan en barras separadas (línea punteada indica barra aún no agregada al tablero). " +
                    "Este esquema es asistencia de diseño y requiere revisión profesional.",
                style = MaterialTheme.typography.labelSmall,
                color = extra.info,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}
