package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.model.ComponentFamily
import com.example.domain.model.TerminalAnchor
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.TerminalDirection
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectroHomeThemeExtras
import kotlin.math.min

/**
 * Shared accent color per electrical family (single source of truth for Canvas, Catalog & Previews).
 */
fun familyAccentColor(family: String): Color = when (family) {
    "TERMOMAGNETICO" -> Color(0xFF1565C0)
    "DIFERENCIAL" -> Color(0xFF008F7A)
    "PROTECTOR_TENSION" -> Color(0xFF0B2545)
    "DPS" -> Color(0xFFEF6C00)
    "CONTACTOR" -> Color(0xFF4F46E5)
    "RELE" -> Color(0xFF6366F1)
    "TEMPORIZADOR" -> Color(0xFF0284C7)
    "GUARDAMOTOR" -> Color(0xFF7C3AED)
    "FUSIBLE" -> Color(0xFFB45309)
    "MEDIDOR" -> Color(0xFF0E7490)
    "TRANSFORMADOR" -> Color(0xFF334155)
    "FUENTE" -> Color(0xFF1E293B)
    "BORNERA" -> Color(0xFF64748B)
    "SALIDA_CIRCUITO" -> Color(0xFF0F766E)
    "BARRA" -> Color(0xFFD97706)
    "CONDUCTOR" -> Color(0xFFE53935)
    "TERMINAL" -> Color(0xFF0D9488)
    "CANALETA" -> Color(0xFF475569)
    "GABINETE" -> Color(0xFF334155)
    else -> Color(0xFF0F3A68)
}

/**
 * Reusable cached paints for lightweight technical vector drawing on Canvas.
 */
class ComponentArtPaints {
    private val boldType: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    val microWhite = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 9f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldType
    }
    val screenGreen = Paint().apply {
        color = 0xFF39E0C5.toInt()
        textSize = 11f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }
    val microDark = Paint().apply {
        color = 0xFF0E1D33.toInt()
        textSize = 8.5f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldType
    }
    val symbolPath = Path()
}

private val bodyOffWhite = Color(0xFFF8FAFD)
private val housingShade = Color(0xFFE2E8F0)
private val screwOuter = Color(0xFF94A3B8)
private val screwSlot = Color(0xFF334155)
private val leverDark = Color(0xFF0F2B46)
private val leverAlt = Color(0xFF334155)
private val screenBg = Color(0xFF081426)
private val copperTone = Color(0xFFD97706)
private val copperLight = Color(0xFFFBBF24)
private val dpsOrange = Color(0xFFFB8C00)
private val okGreen = Color(0xFF16A34A)
private val warnRed = Color(0xFFDC2626)

/**
 * Draws clean, recognizable schematic vector front-view art inside [topLeft]..[size].
 * Never draws invented manufacturer logos — generic illustrative hardware only.
 */
fun DrawScope.drawTechnicalDeviceArt(
    family: String,
    topLeft: Offset,
    itemSize: Size,
    poles: Int,
    rotationDeg: Int = 0,
    isGeneric: Boolean = true,
    paints: ComponentArtPaints,
    drawDefaultTerminals: Boolean = true
) {
    val x = topLeft.x
    val y = topLeft.y
    val w = itemSize.width.coerceAtLeast(20f)
    val h = itemSize.height.coerceAtLeast(24f)
    val accent = familyAccentColor(family)
    val radius = (min(w, h) * 0.08f).coerceIn(3f, 8f)

    // Non-DIN visual components (used in Catalog & Preview cards)
    when (family) {
        "CONDUCTOR" -> {
            drawConductorIllustration(x, y, w, h, paints)
            return
        }
        "TERMINAL" -> {
            drawFerruleIllustration(x, y, w, h)
            return
        }
        "CANALETA" -> {
            drawTrunkingIllustration(x, y, w, h)
            return
        }
        "GABINETE" -> {
            drawCabinetIllustration(x, y, w, h)
            return
        }
        "ACCESORIO" -> {
            drawAccessoryIllustration(x, y, w, h, accent)
            return
        }
        "BARRA" -> {
            drawCombBusbarArt(x, y, w, h, poles.coerceAtLeast(2), accent)
            return
        }
    }

    // Standard DIN-rail modular housing
    drawRoundRect(
        color = bodyOffWhite,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius)
    )
    // Subtle lower step shadow to evoke 3D DIN profile
    drawRoundRect(
        color = housingShade.copy(alpha = 0.55f),
        topLeft = Offset(x + 1f, y + h * 0.80f),
        size = Size(w - 2f, h * 0.20f - 1f),
        cornerRadius = CornerRadius(radius * 0.6f, radius * 0.6f)
    )
    // Colored top header stripe
    val stripeH = (h * 0.14f).coerceIn(8f, 18f)
    drawRoundRect(
        color = accent,
        topLeft = Offset(x, y),
        size = Size(w, stripeH),
        cornerRadius = CornerRadius(radius, radius)
    )

    // Optional pole divider seams for multipole devices
    val effPoles = poles.coerceIn(1, 4)
    if (effPoles > 1 && family in setOf("TERMOMAGNETICO", "DIFERENCIAL", "GUARDAMOTOR", "FUSIBLE")) {
        for (i in 1 until effPoles) {
            val sx = x + w * (i.toFloat() / effPoles)
            drawLine(
                color = Color(0xFFCBD5E1),
                start = Offset(sx, y + stripeH),
                end = Offset(sx, y + h - 2f),
                strokeWidth = 1f
            )
        }
    }

    // Default recessed screw terminal wells (visual hardware detail)
    if (drawDefaultTerminals) {
        val wellCount = when (family) {
            "DPS" -> effPoles.coerceAtLeast(2)
            "GUARDAMOTOR" -> 3
            "BORNERA" -> effPoles.coerceIn(1, 4)
            else -> effPoles.coerceIn(1, 4)
        }
        val step = w / wellCount
        val r = (min(step * 0.22f, h * 0.055f)).coerceIn(3f, 6f)
        for (i in 0 until wellCount) {
            val cx = x + step * (i + 0.5f)
            drawScrewWell(cx, y + stripeH * 0.55f, r)
            if (family != "DPS" || i == wellCount / 2) {
                drawScrewWell(cx, y + h - stripeH * 0.55f, r)
            }
        }
    }

    val native = drawContext.canvas.nativeCanvas
    val bodyTop = y + h * 0.26f
    val bodyBottom = y + h * 0.78f
    val bodyH = bodyBottom - bodyTop

    when (family) {
        "TERMOMAGNETICO" -> {
            // Iconic DIN toggle lever with red/blue indicator flag
            val leverW = (w * 0.72f).coerceAtLeast(12f)
            val leverH = (bodyH * 0.34f).coerceIn(14f, 24f)
            val lx = x + (w - leverW) / 2f
            val ly = bodyTop + bodyH * 0.28f
            // Recessed bay
            drawRoundRect(
                color = Color(0xFFDCE4EE),
                topLeft = Offset(lx - 2f, ly - 5f),
                size = Size(leverW + 4f, leverH + 10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Toggle handle
            drawRoundRect(
                color = if (rotationDeg == 180) leverAlt else leverDark,
                topLeft = Offset(lx, ly),
                size = Size(leverW, leverH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Colored handle bar strip
            drawRect(
                color = accent,
                topLeft = Offset(lx + 2f, ly + 3f),
                size = Size(leverW - 4f, 4f)
            )
            // Status window (green OFF / red ON indicator)
            val winW = (w * 0.36f).coerceAtLeast(8f)
            drawRect(
                color = okGreen,
                topLeft = Offset(x + (w - winW) / 2f, ly + leverH + 6f),
                size = Size(winW, 4.5f)
            )
        }

        "DIFERENCIAL" -> {
            // Test button "T" + Fault window + wide RCD lever
            val btnW = (w * 0.34f).coerceAtLeast(12f)
            val btnH = (bodyH * 0.26f).coerceIn(11f, 18f)
            drawRoundRect(
                color = ElectricCyan,
                topLeft = Offset(x + w * 0.10f, bodyTop + 4f),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            paints.microWhite.textSize = (btnH * 0.72f).coerceIn(7f, 11f)
            native.drawText("T", x + w * 0.10f + btnW / 2f, bodyTop + 4f + btnH * 0.75f, paints.microWhite)
            // Blue residual fault window
            drawRect(
                color = Color(0xFF008F7A),
                topLeft = Offset(x + w * 0.56f, bodyTop + 7f),
                size = Size((w * 0.26f).coerceAtLeast(8f), 7f)
            )
            // Toggle handle
            val leverW = (w * 0.54f).coerceAtLeast(12f)
            val leverH = (bodyH * 0.34f).coerceIn(14f, 22f)
            drawRoundRect(
                color = if (rotationDeg == 180) leverAlt else leverDark,
                topLeft = Offset(x + w * 0.36f, bodyTop + bodyH * 0.42f),
                size = Size(leverW, leverH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRect(
                color = Color(0xFF00BFA5),
                topLeft = Offset(x + w * 0.36f + 2f, bodyTop + bodyH * 0.42f + 3f),
                size = Size(leverW - 4f, 3.5f)
            )
        }

        "PROTECTOR_TENSION" -> {
            // Digital voltage readout + status LEDs
            val scrW = (w * 0.80f).coerceAtLeast(16f)
            val scrH = (bodyH * 0.46f).coerceIn(20f, 34f)
            val scrX = x + (w - scrW) / 2f
            val scrY = bodyTop + 4f
            drawRoundRect(
                color = screenBg,
                topLeft = Offset(scrX, scrY),
                size = Size(scrW, scrH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            paints.screenGreen.textSize = (scrH * 0.42f).coerceIn(8f, 13f)
            native.drawText("220V", x + w / 2f, scrY + scrH * 0.66f, paints.screenGreen)
            // Status LEDs + mini buttons
            drawCircle(okGreen, radius = 3f, center = Offset(x + w * 0.30f, scrY + scrH + 9f))
            drawCircle(warnRed.copy(alpha = 0.7f), radius = 3f, center = Offset(x + w * 0.50f, scrY + scrH + 9f))
            drawCircle(screwOuter, radius = 3.5f, center = Offset(x + w * 0.72f, scrY + scrH + 9f))
        }

        "DPS" -> {
            // Removable orange pluggable surge cartridge blocks with status window
            val count = effPoles.coerceAtLeast(2)
            val cartGap = 4f
            val cartW = ((w - 10f - cartGap * (count - 1)) / count).coerceAtLeast(10f)
            val cartH = (bodyH * 0.76f).coerceIn(24f, 48f)
            for (i in 0 until count) {
                val cx = x + 5f + i * (cartW + cartGap)
                drawRoundRect(
                    color = dpsOrange,
                    topLeft = Offset(cx, bodyTop + 4f),
                    size = Size(cartW, cartH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Green healthy cartridge flag
                drawRect(
                    color = okGreen,
                    topLeft = Offset(cx + cartW * 0.25f, bodyTop + 10f),
                    size = Size(cartW * 0.5f, 7f)
                )
                // Lightning bolt mark
                val p = paints.symbolPath
                val bx = cx + cartW / 2f
                val by = bodyTop + cartH * 0.52f
                p.reset()
                p.moveTo(bx + 2f, by - 7f)
                p.lineTo(bx - 3f, by + 1f)
                p.lineTo(bx + 1f, by + 1f)
                p.lineTo(bx - 2f, by + 8f)
                drawPath(p, color = Color.White, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
            }
        }

        "CONTACTOR" -> {
            // Recessed coil flag + power contact markings
            val boxW = (w * 0.74f).coerceAtLeast(14f)
            val boxH = (bodyH * 0.58f).coerceIn(20f, 38f)
            val bx = x + (w - boxW) / 2f
            val by = bodyTop + (bodyH - boxH) / 2f
            drawRoundRect(
                color = Color(0xFFE0E7FF),
                topLeft = Offset(bx, by),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Contactor actuator flag
            drawRoundRect(
                color = accent,
                topLeft = Offset(x + w * 0.30f, by + boxH * 0.28f),
                size = Size(w * 0.40f, boxH * 0.32f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Contact lines
            paints.microDark.textSize = (boxH * 0.25f).coerceIn(6.5f, 9f)
            native.drawText("A1-A2", x + w / 2f, by + boxH - 4f, paints.microDark)
        }

        "RELE" -> {
            // Slim relay housing + LED + NO schematic icon
            drawCircle(
                color = Color(0xFFF59E0B),
                radius = (min(w, h) * 0.08f).coerceIn(3f, 5f),
                center = Offset(x + w / 2f, bodyTop + 10f)
            )
            val cx = x + w / 2f
            val cy = bodyTop + bodyH * 0.58f
            val p = paints.symbolPath
            p.reset()
            p.moveTo(cx, cy - 12f)
            p.lineTo(cx, cy - 4f)
            p.moveTo(cx, cy + 4f)
            p.lineTo(cx, cy + 12f)
            p.moveTo(cx - 5f, cy - 3f)
            p.lineTo(cx, cy + 4f)
            drawPath(p, color = accent, style = Stroke(width = 2f, cap = StrokeCap.Round))
        }

        "TEMPORIZADOR" -> {
            // Analog clock dial
            val rad = (min(w * 0.36f, bodyH * 0.36f)).coerceIn(8f, 20f)
            val cx = x + w / 2f
            val cy = bodyTop + bodyH * 0.50f
            drawCircle(color = Color(0xFFE0F2FE), radius = rad, center = Offset(cx, cy))
            drawCircle(color = accent, radius = rad, center = Offset(cx, cy), style = Stroke(width = 2f))
            // Clock hands
            drawLine(leverDark, Offset(cx, cy), Offset(cx, cy - rad * 0.62f), strokeWidth = 2f, cap = StrokeCap.Round)
            drawLine(accent, Offset(cx, cy), Offset(cx + rad * 0.45f, cy + rad * 0.12f), strokeWidth = 1.6f, cap = StrokeCap.Round)
        }

        "GUARDAMOTOR" -> {
            // Start/Stop pushbuttons + thermal dial knob
            val btnR = (min(w * 0.12f, 6.5f)).coerceAtLeast(3.5f)
            drawCircle(okGreen, radius = btnR, center = Offset(x + w * 0.32f, bodyTop + 12f))
            drawCircle(warnRed, radius = btnR, center = Offset(x + w * 0.68f, bodyTop + 12f))
            val dialR = (min(w * 0.28f, bodyH * 0.28f)).coerceIn(8f, 18f)
            val cx = x + w / 2f
            val cy = bodyTop + bodyH * 0.66f
            drawCircle(color = Color(0xFFEDE9FE), radius = dialR, center = Offset(cx, cy))
            drawCircle(color = accent, radius = dialR, center = Offset(cx, cy), style = Stroke(width = 2f))
            drawLine(leverDark, Offset(cx - dialR * 0.45f, cy - dialR * 0.35f), Offset(cx + dialR * 0.45f, cy + dialR * 0.35f), strokeWidth = 2.5f)
        }

        "FUSIBLE" -> {
            // Removable hinged cartridge drawer
            val dw = (w * 0.64f).coerceAtLeast(10f)
            val dh = (bodyH * 0.78f).coerceIn(20f, 44f)
            val dx = x + (w - dw) / 2f
            val dy = bodyTop + (bodyH - dh) / 2f
            drawRoundRect(
                color = Color(0xFFFEF3C7),
                topLeft = Offset(dx, dy),
                size = Size(dw, dh),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(dx, dy),
                size = Size(dw, dh),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.6f)
            )
            // Fuse link symbol
            val cx = x + w / 2f
            drawLine(accent, Offset(cx, dy + 4f), Offset(cx, dy + dh - 4f), strokeWidth = 1.5f)
            drawRect(color = accent.copy(alpha = 0.25f), topLeft = Offset(cx - 3.5f, dy + dh * 0.32f), size = Size(7f, dh * 0.36f))
        }

        "MEDIDOR" -> {
            // Backlit LCD energy screen (kWh) + red pulse LED
            val sw = (w * 0.80f).coerceAtLeast(18f)
            val sh = (bodyH * 0.42f).coerceIn(18f, 30f)
            val sx = x + (w - sw) / 2f
            val sy = bodyTop + 6f
            drawRoundRect(color = Color(0xFF0C4A6E), topLeft = Offset(sx, sy), size = Size(sw, sh), cornerRadius = CornerRadius(3f, 3f))
            paints.screenGreen.textSize = (sh * 0.42f).coerceIn(8f, 12f)
            native.drawText("kWh", x + w / 2f, sy + sh * 0.68f, paints.screenGreen)
            drawCircle(warnRed, radius = 3.2f, center = Offset(x + w * 0.30f, sy + sh + 10f))
            drawRect(color = housingShade, topLeft = Offset(x + w * 0.46f, sy + sh + 7f), size = Size(w * 0.32f, 6f))
        }

        "FUENTE", "TRANSFORMADOR" -> {
            // Ventilation slots + trim pot + DC OK LED (or coil symbol for transformer)
            if (family == "FUENTE") {
                for (i in 0..3) {
                    val sy = bodyTop + 6f + i * 7f
                    drawLine(Color(0xFF94A3B8), Offset(x + 8f, sy), Offset(x + w - 8f, sy), strokeWidth = 2f)
                }
                drawCircle(okGreen, radius = 3.5f, center = Offset(x + w * 0.30f, bodyBottom - 10f))
                drawScrewWell(x + w * 0.70f, bodyBottom - 10f, 4.5f)
            } else {
                val r = (min(w * 0.24f, bodyH * 0.24f)).coerceIn(7f, 14f)
                val cx = x + w / 2f
                val cy = bodyTop + bodyH * 0.50f
                drawCircle(color = accent, radius = r, center = Offset(cx, cy - r * 0.55f), style = Stroke(2f))
                drawCircle(color = accent, radius = r, center = Offset(cx, cy + r * 0.55f), style = Stroke(2f))
            }
        }

        "BORNERA" -> {
            // Modular terminal blocks with orange/yellow bridge bar
            val count = effPoles.coerceIn(1, 4)
            val bw = w / count
            for (i in 0 until count) {
                val bx = x + i * bw + 2f
                drawRoundRect(
                    color = if (i % 2 == 0) Color(0xFFE2E8F0) else Color(0xFFCBD5E1),
                    topLeft = Offset(bx, bodyTop),
                    size = Size((bw - 4f).coerceAtLeast(8f), bodyH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawScrewWell(bx + (bw - 4f) / 2f, bodyTop + bodyH * 0.25f, 3.2f)
                drawScrewWell(bx + (bw - 4f) / 2f, bodyTop + bodyH * 0.75f, 3.2f)
            }
            // Bridge strip
            drawRect(
                color = copperTone,
                topLeft = Offset(x + 4f, bodyTop + bodyH * 0.46f),
                size = Size((w - 8f).coerceAtLeast(6f), 4.5f)
            )
        }

        "SALIDA_CIRCUITO" -> {
            // Color-coded L / N / PE top terminal ports + conduit exit arrow toward external installation
            val portY = bodyTop + 6f
            val portR = (min(w * 0.09f, 5.5f)).coerceAtLeast(3.2f)
            val lX = x + w * 0.20f
            val nX = x + w * 0.50f
            val peX = x + w * 0.80f
            drawCircle(color = Color(0xFFE53935), radius = portR, center = Offset(lX, portY))
            drawCircle(color = Color(0xFF1E88E5), radius = portR, center = Offset(nX, portY))
            drawCircle(color = Color(0xFF2E9E45), radius = portR, center = Offset(peX, portY))
            // Conductor channel lines converging neatly into the exit port
            val exitY = bodyBottom - 6f
            val cx = x + w / 2f
            drawLine(Color(0xFFE53935).copy(alpha = 0.7f), Offset(lX, portY + portR), Offset(cx - 5f, exitY - 12f), strokeWidth = 2f)
            drawLine(Color(0xFF1E88E5).copy(alpha = 0.7f), Offset(nX, portY + portR), Offset(cx, exitY - 12f), strokeWidth = 2f)
            drawLine(Color(0xFF2E9E45).copy(alpha = 0.7f), Offset(peX, portY + portR), Offset(cx + 5f, exitY - 12f), strokeWidth = 2f)
            // Teal exit collar + downward arrow
            drawRoundRect(
                color = accent.copy(alpha = 0.16f),
                topLeft = Offset(x + w * 0.16f, exitY - 16f),
                size = Size(w * 0.68f, 16f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            val p = paints.symbolPath
            p.reset()
            p.moveTo(cx, exitY - 13f)
            p.lineTo(cx, exitY - 4f)
            p.moveTo(cx - 4.5f, exitY - 8f)
            p.lineTo(cx, exitY - 3.5f)
            p.lineTo(cx + 4.5f, exitY - 8f)
            drawPath(p, color = accent, style = Stroke(width = 2.1f, cap = StrokeCap.Round))
        }

        else -> {
            // Clean generic DIN module schematic fallback
            val leverW = (w * 0.58f).coerceAtLeast(12f)
            drawRoundRect(
                color = if (rotationDeg == 180) leverAlt else leverDark,
                topLeft = Offset(x + (w - leverW) / 2f, bodyTop + bodyH * 0.30f),
                size = Size(leverW, (bodyH * 0.36f).coerceIn(12f, 20f)),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }

    // Subtle generic badge dot (keeps visual honest without cluttering canvas)
    if (isGeneric && w >= 36f && h >= 80f) {
        drawCircle(
            color = Color(0xFF64748B).copy(alpha = 0.55f),
            radius = 2.4f,
            center = Offset(x + w - 7f, y + h - 7f)
        )
    }
}

private fun DrawScope.drawScrewWell(cx: Float, cy: Float, r: Float) {
    drawCircle(color = screwOuter, radius = r, center = Offset(cx, cy))
    drawCircle(color = Color(0xFFE2E8F0), radius = r * 0.62f, center = Offset(cx, cy))
    drawLine(
        color = screwSlot,
        start = Offset(cx - r * 0.48f, cy - r * 0.42f),
        end = Offset(cx + r * 0.48f, cy + r * 0.42f),
        strokeWidth = 1.4f
    )
}

private fun DrawScope.drawCombBusbarArt(x: Float, y: Float, w: Float, h: Float, teeth: Int, accent: Color) {
    val spineH = (h * 0.34f).coerceIn(12f, 26f)
    val spineY = y + h * 0.24f
    drawRoundRect(
        color = accent,
        topLeft = Offset(x + 2f, spineY),
        size = Size((w - 4f).coerceAtLeast(14f), spineH),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(x + 4f, spineY + 4f),
        size = Size((w - 8f).coerceAtLeast(10f), spineH * 0.38f)
    )
    val count = teeth.coerceIn(2, 6)
    val step = w / count
    for (i in 0 until count) {
        val tx = x + step * (i + 0.5f)
        drawRoundRect(
            color = copperLight,
            topLeft = Offset(tx - 3.5f, spineY + spineH - 2f),
            size = Size(7f, (h * 0.34f).coerceAtLeast(10f)),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}

private fun DrawScope.drawConductorIllustration(x: Float, y: Float, w: Float, h: Float, paints: ComponentArtPaints) {
    val p = paints.symbolPath
    p.reset()
    val midY = y + h * 0.52f
    p.moveTo(x + 6f, midY + 12f)
    p.cubicTo(x + w * 0.32f, midY - 26f, x + w * 0.68f, midY + 28f, x + w - 10f, midY - 12f)
    drawPath(p, color = Color(0xFFE53935), style = Stroke(width = 7f, cap = StrokeCap.Round))
    drawCircle(color = copperTone, radius = 5f, center = Offset(x + w - 10f, midY - 12f))
    drawCircle(color = copperTone, radius = 5f, center = Offset(x + 6f, midY + 12f))
}

private fun DrawScope.drawFerruleIllustration(x: Float, y: Float, w: Float, h: Float) {
    val cy = y + h * 0.5f
    drawRoundRect(
        color = Color(0xFF0D9488),
        topLeft = Offset(x + w * 0.14f, cy - 10f),
        size = Size(w * 0.36f, 20f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = copperLight,
        topLeft = Offset(x + w * 0.50f, cy - 5f),
        size = Size(w * 0.36f, 10f),
        cornerRadius = CornerRadius(2f, 2f)
    )
}

private fun DrawScope.drawTrunkingIllustration(x: Float, y: Float, w: Float, h: Float) {
    val ch = (h * 0.44f).coerceAtLeast(18f)
    val cy = y + (h - ch) / 2f
    drawRoundRect(color = Color(0xFF94A3B8), topLeft = Offset(x + 6f, cy), size = Size(w - 12f, ch), cornerRadius = CornerRadius(3f, 3f))
    val slots = 6
    val step = (w - 20f) / slots
    for (i in 0 until slots) {
        drawRect(color = Color(0xFFE2E8F0), topLeft = Offset(x + 12f + i * step, cy + 4f), size = Size(step * 0.45f, ch * 0.48f))
    }
}

private fun DrawScope.drawCabinetIllustration(x: Float, y: Float, w: Float, h: Float) {
    val pad = 8f
    drawRoundRect(color = Color(0xFFCBD5E1), topLeft = Offset(x + pad, y + 6f), size = Size(w - pad * 2, h - 12f), cornerRadius = CornerRadius(8f, 8f))
    drawRoundRect(color = Color(0xFFF1F5F9), topLeft = Offset(x + pad + 6f, y + 12f), size = Size(w - pad * 2 - 12f, h - 24f), cornerRadius = CornerRadius(4f, 4f))
    drawRect(color = Color(0xFF1E88E5), topLeft = Offset(x + pad + 12f, y + 16f), size = Size(w - pad * 2 - 24f, 5f))
    drawRect(color = Color(0xFF64748B), topLeft = Offset(x + pad + 12f, y + h * 0.36f), size = Size(w - pad * 2 - 24f, 7f))
    drawRect(color = Color(0xFF64748B), topLeft = Offset(x + pad + 12f, y + h * 0.62f), size = Size(w - pad * 2 - 24f, 7f))
    drawRect(color = Color(0xFF2E9E45), topLeft = Offset(x + pad + 12f, y + h - 22f), size = Size(w - pad * 2 - 24f, 5f))
}

private fun DrawScope.drawAccessoryIllustration(x: Float, y: Float, w: Float, h: Float, accent: Color) {
    val r = min(w, h) * 0.28f
    drawCircle(color = accent.copy(alpha = 0.2f), radius = r, center = Offset(x + w / 2f, y + h / 2f))
    drawCircle(color = accent, radius = r, center = Offset(x + w / 2f, y + h / 2f), style = Stroke(3f))
    drawCircle(color = accent, radius = r * 0.45f, center = Offset(x + w / 2f, y + h / 2f))
}

/**
 * Composable wrapper displaying crisp vector art for Catalog cards, Preview dialogs, and Editor cards.
 * Optionally overlays normalized terminal anchor dots for interactive understanding.
 */
@Composable
fun TechnicalComponentIllustration(
    family: String,
    poles: Int = 2,
    moduleWidth: Int = 2,
    isGeneric: Boolean = true,
    showTerminalPreview: Boolean = false,
    terminals: List<TerminalAnchor> = emptyList(),
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    val paints = remember { ComponentArtPaints() }
    val resolvedTerminals = remember(family, poles, moduleWidth, showTerminalPreview, terminals) {
        if (!showTerminalPreview) emptyList()
        else terminals.ifEmpty { TerminalAnchorDefaults.forFamily(family, poles, moduleWidth) }
    }
    val famLabel = ComponentFamily.fromName(family).label

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (extra.isDark) Color(0xFF15253A) else Color(0xFFEAF1F8))
            .border(1.dp, extra.subtleBorder, RoundedCornerShape(12.dp))
            .padding(6.dp)
            .semantics { contentDescription = "Ilustración técnica esquemática de $famLabel" }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Compute centered aspect-ratio rect preserving DIN proportions
            val aspect = when (family) {
                "CONDUCTOR", "TERMINAL", "CANALETA", "BARRA" -> 1.45f
                "GABINETE" -> 0.80f
                else -> (poles.coerceIn(1, 4) * 0.34f).coerceIn(0.40f, 1.15f)
            }
            val drawW: Float
            val drawH: Float
            if (size.width / size.height > aspect) {
                drawH = size.height * 0.90f
                drawW = drawH * aspect
            } else {
                drawW = size.width * 0.90f
                drawH = drawW / aspect
            }
            val topLeft = Offset((size.width - drawW) / 2f, (size.height - drawH) / 2f)
            val artSize = Size(drawW, drawH)

            drawTechnicalDeviceArt(
                family = family,
                topLeft = topLeft,
                itemSize = artSize,
                poles = poles,
                isGeneric = isGeneric,
                paints = paints,
                drawDefaultTerminals = !showTerminalPreview
            )

            // Preview terminal anchor dots when requested
            if (resolvedTerminals.isNotEmpty()) {
                resolvedTerminals.forEach { term ->
                    val dirColor = Color(TerminalDirection.fromName(term.direction).badgeHex)
                    val pt = Offset(topLeft.x + term.normX * artSize.width, topLeft.y + term.normY * artSize.height)
                    drawCircle(color = Color.White, radius = 6.5f, center = pt)
                    drawCircle(color = dirColor, radius = 4.5f, center = pt)
                }
            }
        }
    }
}
