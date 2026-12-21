package com.example.ui.screens

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.RoomEntity
import com.example.domain.model.ConduitType
import com.example.domain.model.PanelCircuitRow
import com.example.domain.model.TerminalAnchor
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.TerminalDirection
import com.example.domain.model.WireType
import com.example.domain.model.linkedPointIds
import com.example.domain.model.routeSegments
import com.example.engineering.BoardValidationSummary
import com.example.ui.components.ComponentArtPaints
import com.example.ui.components.drawTechnicalDeviceArt
import com.example.ui.theme.AutomationTurquoise
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectroHomeThemeExtras
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val BASE_MODULE_W = 48f
private const val BASE_ROW_H = 156f
private const val BASE_ROW_GAP = 46f
private const val BASE_BODY_H = 128f
private const val PAD_X = 50f
private const val PAD_TOP = 76f
private const val PAD_BOTTOM = 72f

private data class WireGeometry(
    val connection: BoardConnectionEntity,
    val startPt: Offset,
    val endPt: Offset,
    val midY: Float,
    val badgeCenter: Offset,
    val badgeText: String,
    val wireType: WireType
)

private data class ExternalConduitNode(
    val exitPlacement: BoardPlacementEntity,
    val circuitRow: PanelCircuitRow?,
    val conduit: ConduitEntity?,
    val exitTop: Offset,
    val cardRect: RectF,
    val title: String,
    val subtitle: String,
    val meta: String
)

private data class CanvasGeometry(
    val cabinetLeft: Float,
    val cabinetTop: Float,
    val cabinetWidth: Float,
    val cabinetHeight: Float,
    val railLeft: Float,
    val moduleWidthPx: Float,
    val rowHeightPx: Float,
    val rowGapPx: Float,
    val firstRowTop: Float,
    val bodyHeightPx: Float
) {
    fun rowTop(rowIndex: Int): Float = firstRowTop + rowIndex * (rowHeightPx + rowGapPx)

    fun placementRect(
        p: BoardPlacementEntity,
        rowOverride: Int = p.rowIndex,
        startOverride: Int = p.startModule
    ): Pair<Offset, Size> {
        val x = railLeft + startOverride * moduleWidthPx
        val y = rowTop(rowOverride)
        val w = (p.moduleWidth.coerceAtLeast(1)) * moduleWidthPx
        return Offset(x, y) to Size(w, bodyHeightPx)
    }

    fun deviceInnerRect(
        p: BoardPlacementEntity,
        rowOverride: Int = p.rowIndex,
        startOverride: Int = p.startModule
    ): Pair<Offset, Size> {
        val (pos, size) = placementRect(p, rowOverride, startOverride)
        val inset = 2f
        return Offset(pos.x + inset, pos.y + inset) to Size(
            (size.width - inset * 2f).coerceAtLeast(24f),
            size.height - inset * 2f
        )
    }

    fun anchorWorldPoint(
        p: BoardPlacementEntity,
        anchor: TerminalAnchor,
        rowOverride: Int = p.rowIndex,
        startOverride: Int = p.startModule,
        overrideX: Float? = null,
        overrideY: Float? = null
    ): Offset {
        val (pos, size) = deviceInnerRect(p, rowOverride, startOverride)
        val nx = (overrideX ?: anchor.normX).coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM)
        val ny = (overrideY ?: anchor.normY).coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM)
        return Offset(pos.x + nx * size.width, pos.y + ny * size.height)
    }

    fun hitTestPlacement(placements: List<BoardPlacementEntity>, point: Offset): BoardPlacementEntity? {
        return placements.asReversed().firstOrNull { p ->
            val (pos, size) = placementRect(p)
            point.x in pos.x..(pos.x + size.width) && point.y in pos.y..(pos.y + size.height)
        }
    }
}

private class PanelCanvasPaints(isDark: Boolean) {
    private val boldTypeface: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    val artPaints = ComponentArtPaints()

    val rowLabelPaint = Paint().apply {
        color = if (isDark) 0xFF9FB4CE.toInt() else 0xFF51637D.toInt()
        textSize = 15f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val moduleNumberPaint = Paint().apply {
        color = if (isDark) 0xFF9FB4CE.toInt() else 0xFF51637D.toInt()
        textSize = 12f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val busbarLabelPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 11f
        isAntiAlias = true
        typeface = boldTypeface
    }

    val titlePaint = Paint().apply {
        color = 0xFF0E1D33.toInt()
        textSize = 12.5f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val titleSmallPaint = Paint().apply {
        color = 0xFF0E1D33.toInt()
        textSize = 10.5f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val subPaint = Paint().apply {
        color = 0xFF334155.toInt()
        textSize = 10.2f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val subSmallPaint = Paint().apply {
        color = 0xFF334155.toInt()
        textSize = 8.8f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    val wireBadgeTextPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 9.5f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val wireBadgeBgPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    val wireBadgeStrokePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = android.graphics.Color.WHITE
    }

    val anchorLabelPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 9.5f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val anchorLabelBgPaint = Paint().apply {
        color = 0xEE0B2545.toInt()
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    val wireDashEffect = PathEffect.dashPathEffect(floatArrayOf(11f, 7f), 0f)
    val connectDashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
    val previewDashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    val reusablePath = Path()
    val reusableRectF = RectF()
}

private val cabinetShadowColor = Color.Black.copy(alpha = 0.14f)
private val railHighlightColor = Color.White.copy(alpha = 0.25f)
private val neutralBusbarColor = Color(0xFF1E88E5)
private val peBusbarColor = Color(0xFF2E9E45)
private val screwBrassColor = Color(0xFFFFD54F)
private val errorBorderColor = Color(0xFFDC2626)
private val defaultBorderColor = Color(0xFFCBD5E1)
private val previewSlotFill = ElectricCyan.copy(alpha = 0.18f)

/**
 * High-performance two-layer interactive electrical panel canvas:
 * - Base layer: Enclosure cabinet, N/PE busbars, DIN rails, grid ticks, and modular vector devices.
 * - Overlay layer: Active drag ghost, orthogonal wires with midpoint section/circuit badges, and
 *   independent draggable terminal anchor handles.
 *
 * Moving a single terminal anchor ONLY invalidates the lightweight overlay layer with zero SQLite
 * writes during the drag gesture, preserving smooth 60fps interactivity on complex boards.
 */
@Composable
fun PanelCanvas(
    board: BoardEntity,
    placements: List<BoardPlacementEntity>,
    connections: List<BoardConnectionEntity>,
    validation: BoardValidationSummary?,
    selectedIds: Set<String>,
    selectedConnectionId: String?,
    selectedTerminalId: String?,
    connectSourceId: String?,
    moveModeActive: Boolean,
    terminalEditMode: Boolean,
    showConnectionPoints: Boolean,
    scale: Float,
    panOffset: Offset,
    onPanChange: (Offset) -> Unit,
    onPlacementTap: (BoardPlacementEntity) -> Unit,
    onConnectionTap: (BoardConnectionEntity) -> Unit,
    onTerminalTap: (placementId: String, terminal: TerminalAnchor) -> Unit,
    onEmptyTap: () -> Unit,
    onPlacementDragMove: (placementId: String, targetRow: Int, targetStartModule: Int) -> Unit,
    onTerminalDragCommit: (placementId: String, terminalId: String, newNormX: Float, newNormY: Float) -> Unit,
    circuitRows: List<PanelCircuitRow> = emptyList(),
    conduits: List<ConduitEntity> = emptyList(),
    rooms: List<RoomEntity> = emptyList(),
    highlightedCircuitId: String? = null,
    onExternalConduitTap: (exitPlacement: BoardPlacementEntity, existingConduit: ConduitEntity?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    val canvasBg = if (extra.isDark) Color(0xFF0A1424) else Color(0xFFE7EEF6)
    val cabinetOuter = if (extra.isDark) Color(0xFF2B3E57) else Color(0xFFDCE3EC)
    val cabinetInner = if (extra.isDark) Color(0xFF132236) else Color(0xFFF6F8FC)
    val railColor = if (extra.isDark) Color(0xFF5D708A) else Color(0xFFB5C0CF)
    val gridColor = if (extra.isDark) Color(0xFF29405E) else Color(0xFFD6E0EC)

    val paints = remember(extra.isDark) { PanelCanvasPaints(extra.isDark) }
    val geom = remember(board.rows, board.modulesPerRow) {
        computeCenteredGeometry(
            board, BASE_MODULE_W, BASE_ROW_H, BASE_ROW_GAP, BASE_BODY_H, PAD_X, PAD_TOP, PAD_BOTTOM
        )
    }
    val placementsById = remember(placements) { placements.associateBy { it.id } }
    val anchorsByPlacementId = remember(placements) {
        placements.associate { it.id to TerminalAnchorDefaults.resolveForPlacement(it) }
    }
    val circuitRowByOutputId = remember(circuitRows) {
        circuitRows.mapNotNull { row -> row.outputPlacement?.id?.let { it to row } }.toMap()
    }
    val roomById = remember(rooms) { rooms.associateBy { it.id } }
    val externalNodes = remember(placements, circuitRows, conduits, rooms, geom) {
        buildExternalConduitNodes(
            placements = placements,
            circuitRows = circuitRows,
            conduits = conduits,
            roomById = roomById,
            geom = geom
        )
    }

    // Draw-phase local preview state for device drag (zero SQLite writes mid-drag)
    var draggingPlacementId by remember { mutableStateOf<String?>(null) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    var dragAnchorRow by remember { mutableIntStateOf(0) }
    var dragAnchorMod by remember { mutableIntStateOf(0) }
    var dragTargetRow by remember { mutableIntStateOf(0) }
    var dragTargetMod by remember { mutableIntStateOf(0) }

    // Draw-phase local preview state for independent terminal anchor drag (zero SQLite writes mid-drag)
    var draggingTermPlacementId by remember { mutableStateOf<String?>(null) }
    var draggingTermId by remember { mutableStateOf<String?>(null) }
    var draggingTermNormX by remember { mutableFloatStateOf(0.5f) }
    var draggingTermNormY by remember { mutableFloatStateOf(0.5f) }

    // Stable references inside pointerInput keyed solely on board.id
    val latestBoard by rememberUpdatedState(board)
    val latestPlacements by rememberUpdatedState(placements)
    val latestConnections by rememberUpdatedState(connections)
    val latestPlacementsById by rememberUpdatedState(placementsById)
    val latestAnchorsByPlacementId by rememberUpdatedState(anchorsByPlacementId)
    val latestSelectedIds by rememberUpdatedState(selectedIds)
    val latestGeom by rememberUpdatedState(geom)
    val latestScale by rememberUpdatedState(scale)
    val latestPan by rememberUpdatedState(panOffset)
    val latestMoveMode by rememberUpdatedState(moveModeActive)
    val latestTerminalEditMode by rememberUpdatedState(terminalEditMode)
    val latestShowPoints by rememberUpdatedState(showConnectionPoints)
    val latestOnPanChange by rememberUpdatedState(onPanChange)
    val latestOnPlacementTap by rememberUpdatedState(onPlacementTap)
    val latestOnConnectionTap by rememberUpdatedState(onConnectionTap)
    val latestOnTerminalTap by rememberUpdatedState(onTerminalTap)
    val latestOnEmptyTap by rememberUpdatedState(onEmptyTap)
    val latestOnDragCommit by rememberUpdatedState(onPlacementDragMove)
    val latestOnTermCommit by rememberUpdatedState(onTerminalDragCommit)
    val latestExternalNodes by rememberUpdatedState(externalNodes)
    val latestOnConduitTap by rememberUpdatedState(onExternalConduitTap)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(canvasBg)
            .pointerInput(board.id) {
                detectTapGestures { tapOffset ->
                    val curScale = latestScale
                    val curPan = latestPan
                    val worldPt = Offset(
                        x = (tapOffset.x - size.width / 2f - curPan.x) / curScale,
                        y = (tapOffset.y - size.height / 2f - curPan.y) / curScale
                    )
                    val curGeom = latestGeom
                    val curSelected = latestSelectedIds

                    // 1. Generous terminal anchor hit-test when editing anchors
                    if (latestTerminalEditMode && curSelected.size == 1 && latestShowPoints) {
                        val selId = curSelected.first()
                        val selPlacement = latestPlacementsById[selId]
                        if (selPlacement != null) {
                            val anchors = latestAnchorsByPlacementId[selId].orEmpty()
                            val hitRadius = (26f / curScale).coerceIn(18f, 34f)
                            val hitTerm = anchors.minByOrNull { a ->
                                val pt = curGeom.anchorWorldPoint(selPlacement, a)
                                hypot(worldPt.x - pt.x, worldPt.y - pt.y)
                            }?.takeIf { a ->
                                val pt = curGeom.anchorWorldPoint(selPlacement, a)
                                hypot(worldPt.x - pt.x, worldPt.y - pt.y) <= hitRadius
                            }
                            if (hitTerm != null) {
                                latestOnTerminalTap(selId, hitTerm)
                                return@detectTapGestures
                            }
                        }
                    }

                    // 2. Wire / midpoint badge hit-test (edit section & properties directly)
                    val wires = buildWireGeometries(
                        connections = latestConnections,
                        placementsById = latestPlacementsById,
                        geom = curGeom,
                        dragPlacementId = null,
                        dragRow = 0,
                        dragMod = 0,
                        dragTermPlacementId = null,
                        dragTermId = null,
                        dragTermNormX = 0f,
                        dragTermNormY = 0f
                    )
                    val wireHitDist = (18f / curScale).coerceIn(12f, 26f)
                    val hitWire = hitTestWire(wires, worldPt, wireHitDist)
                    if (hitWire != null && !latestTerminalEditMode) {
                        latestOnConnectionTap(hitWire.connection)
                        return@detectTapGestures
                    }

                    // 3. External «CANALIZACIÓN DE SALIDA» node hit-test (below cabinet)
                    val hitConduitNode = latestExternalNodes.firstOrNull { node ->
                        worldPt.x in node.cardRect.left..node.cardRect.right &&
                            worldPt.y in node.cardRect.top..node.cardRect.bottom
                    }
                    if (hitConduitNode != null && !latestTerminalEditMode) {
                        latestOnConduitTap(hitConduitNode.exitPlacement, hitConduitNode.conduit)
                        return@detectTapGestures
                    }

                    // 4. Component body hit-test
                    val hitPlacement = curGeom.hitTestPlacement(latestPlacements, worldPt)
                    if (hitPlacement != null) {
                        latestOnPlacementTap(hitPlacement)
                    } else {
                        latestOnEmptyTap()
                    }
                }
            }
            .pointerInput(board.id) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val curScale = latestScale
                        val curPan = latestPan
                        val worldPt = Offset(
                            x = (startOffset.x - size.width / 2f - curPan.x) / curScale,
                            y = (startOffset.y - size.height / 2f - curPan.y) / curScale
                        )
                        val curGeom = latestGeom
                        val curSelected = latestSelectedIds

                        // Priority 1: Dragging an independent terminal anchor point
                        if (latestTerminalEditMode && curSelected.size == 1 && latestShowPoints) {
                            val selId = curSelected.first()
                            val selPlacement = latestPlacementsById[selId]
                            if (selPlacement != null) {
                                val anchors = latestAnchorsByPlacementId[selId].orEmpty()
                                val hitRadius = (28f / curScale).coerceIn(20f, 38f)
                                val hitTerm = anchors.minByOrNull { a ->
                                    val pt = curGeom.anchorWorldPoint(selPlacement, a)
                                    hypot(worldPt.x - pt.x, worldPt.y - pt.y)
                                }?.takeIf { a ->
                                    val pt = curGeom.anchorWorldPoint(selPlacement, a)
                                    hypot(worldPt.x - pt.x, worldPt.y - pt.y) <= hitRadius
                                }
                                if (hitTerm != null) {
                                    draggingTermPlacementId = selId
                                    draggingTermId = hitTerm.id
                                    draggingTermNormX = hitTerm.normX
                                    draggingTermNormY = hitTerm.normY
                                    draggingPlacementId = null
                                    latestOnTerminalTap(selId, hitTerm)
                                    return@detectDragGestures
                                }
                            }
                        }

                        // Priority 2: Dragging a component on the DIN rail
                        draggingTermPlacementId = null
                        draggingTermId = null
                        val hit = curGeom.hitTestPlacement(latestPlacements, worldPt)
                        if (hit != null && latestMoveMode && !latestTerminalEditMode) {
                            draggingPlacementId = hit.id
                            dragAnchorRow = hit.rowIndex
                            dragAnchorMod = hit.startModule
                            dragTargetRow = hit.rowIndex
                            dragTargetMod = hit.startModule
                            dragAccumX = 0f
                            dragAccumY = 0f
                            latestOnPlacementTap(hit)
                        } else {
                            draggingPlacementId = null
                        }
                    },
                    onDragEnd = {
                        val termPlaceId = draggingTermPlacementId
                        val termId = draggingTermId
                        if (termPlaceId != null && termId != null) {
                            latestOnTermCommit(termPlaceId, termId, draggingTermNormX, draggingTermNormY)
                        }
                        draggingTermPlacementId = null
                        draggingTermId = null

                        val activeDragId = draggingPlacementId
                        if (activeDragId != null && (dragTargetRow != dragAnchorRow || dragTargetMod != dragAnchorMod)) {
                            latestOnDragCommit(activeDragId, dragTargetRow, dragTargetMod)
                        }
                        draggingPlacementId = null
                    },
                    onDragCancel = {
                        draggingTermPlacementId = null
                        draggingTermId = null
                        draggingPlacementId = null
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val curScale = latestScale

                        // Independent anchor drag (relative normalized coordinates inside device box!)
                        val termPlaceId = draggingTermPlacementId
                        val termId = draggingTermId
                        if (termPlaceId != null && termId != null) {
                            val placement = latestPlacementsById[termPlaceId]
                            if (placement != null) {
                                val (_, innerSize) = latestGeom.deviceInnerRect(placement)
                                val dxNorm = (dragAmount.x / curScale) / innerSize.width.coerceAtLeast(1f)
                                val dyNorm = (dragAmount.y / curScale) / innerSize.height.coerceAtLeast(1f)
                                draggingTermNormX = (draggingTermNormX + dxNorm).coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM)
                                draggingTermNormY = (draggingTermNormY + dyNorm).coerceIn(TerminalAnchor.MIN_NORM, TerminalAnchor.MAX_NORM)
                            }
                            return@detectDragGestures
                        }

                        val activeDragId = draggingPlacementId
                        if (activeDragId != null && latestMoveMode && !latestTerminalEditMode) {
                            val curBoard = latestBoard
                            dragAccumX += dragAmount.x / curScale
                            dragAccumY += dragAmount.y / curScale
                            val modShift = (dragAccumX / BASE_MODULE_W).roundToInt()
                            val rowShift = (dragAccumY / (BASE_ROW_H + BASE_ROW_GAP)).roundToInt()
                            dragTargetRow = (dragAnchorRow + rowShift).coerceIn(0, (curBoard.rows - 1).coerceAtLeast(0))
                            dragTargetMod = (dragAnchorMod + modShift).coerceIn(0, (curBoard.modulesPerRow - 1).coerceAtLeast(0))
                        } else {
                            latestOnPanChange(latestPan + dragAmount)
                        }
                    }
                )
            }
    ) {
        // LAYER 1: Static / structural board layer (cabinet, busbars, DIN rails, modular device bodies)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f + panOffset.x
            val cy = size.height / 2f + panOffset.y

            drawContext.canvas.save()
            drawContext.canvas.translate(cx, cy)
            drawContext.canvas.scale(scale, scale)

            // Enclosure cabinet
            drawRoundRect(
                color = cabinetShadowColor,
                topLeft = Offset(geom.cabinetLeft + 6f, geom.cabinetTop + 8f),
                size = Size(geom.cabinetWidth, geom.cabinetHeight),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawRoundRect(
                color = cabinetOuter,
                topLeft = Offset(geom.cabinetLeft, geom.cabinetTop),
                size = Size(geom.cabinetWidth, geom.cabinetHeight),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                color = cabinetInner,
                topLeft = Offset(geom.cabinetLeft + 18f, geom.cabinetTop + 20f),
                size = Size(geom.cabinetWidth - 36f, geom.cabinetHeight - 40f),
                cornerRadius = CornerRadius(14f, 14f)
            )

            // Busbars N & PE
            val railW = board.modulesPerRow * geom.moduleWidthPx
            drawBusbar(geom.railLeft, geom.cabinetTop + 32f, railW, neutralBusbarColor, board.modulesPerRow.coerceAtLeast(6), "N", paints.busbarLabelPaint)
            drawBusbar(geom.railLeft, geom.cabinetTop + geom.cabinetHeight - 46f, railW, peBusbarColor, board.modulesPerRow.coerceAtLeast(6), "PE", paints.busbarLabelPaint)

            val nativeCanvas = drawContext.canvas.nativeCanvas
            for (r in 0 until board.rows) {
                val rTop = geom.rowTop(r)
                val railY = rTop + geom.bodyHeightPx / 2f - 16f
                drawRoundRect(
                    color = railColor,
                    topLeft = Offset(geom.railLeft - 8f, railY),
                    size = Size(railW + 16f, 32f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRect(
                    color = railHighlightColor,
                    topLeft = Offset(geom.railLeft - 6f, railY + 9f),
                    size = Size(railW + 12f, 14f)
                )
                nativeCanvas.drawText("F${r + 1}", geom.cabinetLeft + 32f, railY + 21f, paints.rowLabelPaint)
                for (m in 0..board.modulesPerRow) {
                    val x = geom.railLeft + m * geom.moduleWidthPx
                    drawLine(gridColor, Offset(x, rTop), Offset(x, rTop + geom.bodyHeightPx), strokeWidth = 1.2f)
                    if (m < board.modulesPerRow) {
                        nativeCanvas.drawText("${m + 1}", x + geom.moduleWidthPx / 2f, rTop - 6f, paints.moduleNumberPaint)
                    }
                }
            }

            // Draw modular vector devices
            val overlapIds = validation?.overlappingIds ?: emptySet()
            val oobIds = validation?.outOfBoundsIds ?: emptySet()
            for (i in placements.indices) {
                val p = placements[i]
                if (p.id == draggingPlacementId) continue // drawn in overlay layer during active drag
                val (innerPos, innerSize) = geom.deviceInnerRect(p)
                val rowForOutput = circuitRowByOutputId[p.id]
                val isHighlightedCto = highlightedCircuitId != null &&
                    (p.circuitId == highlightedCircuitId || rowForOutput?.protectionPlacement?.id == p.id)
                drawDinDeviceCard(
                    placement = p,
                    innerPos = innerPos,
                    innerSize = innerSize,
                    isSelected = p.id in selectedIds || isHighlightedCto,
                    isConnectSource = p.id == connectSourceId,
                    hasError = p.id in overlapIds || p.id in oobIds,
                    paints = paints,
                    outputRow = rowForOutput
                )
            }

            // Draw external «CANALIZACIÓN DE SALIDA» zone BELOW cabinet (clearly outside enclosure)
            if (externalNodes.isNotEmpty()) {
                val dividerY = geom.cabinetTop + geom.cabinetHeight + 18f
                drawLine(
                    color = Color(0xFF0F766E).copy(alpha = 0.45f),
                    start = Offset(geom.cabinetLeft, dividerY),
                    end = Offset(geom.cabinetLeft + geom.cabinetWidth, dividerY),
                    strokeWidth = 1.6f,
                    pathEffect = paints.previewDashEffect
                )
                paints.subSmallPaint.textAlign = Paint.Align.LEFT
                paints.subSmallPaint.color = if (extra.isDark) 0xFF5EEAD4.toInt() else 0xFF0F766E.toInt()
                nativeCanvas.drawText(
                    "EXTERIOR DEL GABINETE — CANALIZACIONES DE SALIDA",
                    geom.cabinetLeft + 4f,
                    dividerY - 5f,
                    paints.subSmallPaint
                )
                paints.subSmallPaint.textAlign = Paint.Align.CENTER
                paints.subSmallPaint.color = 0xFF334155.toInt()

                for (i in externalNodes.indices) {
                    val node = externalNodes[i]
                    val isLinked = node.conduit != null
                    val nodeColor = if (isLinked) Color(0xFF0F766E) else Color(0xFF64748B)
                    val isHl = highlightedCircuitId != null && node.circuitRow?.circuit?.id == highlightedCircuitId
                    val cardTop = node.cardRect.top
                    val cardCenterX = (node.cardRect.left + node.cardRect.right) / 2f
                    val turnY = dividerY + 14f

                    // Conduit exit stub path from cabinet bottom down to external node
                    paints.reusablePath.reset()
                    paints.reusablePath.moveTo(node.exitTop.x, node.exitTop.y)
                    paints.reusablePath.lineTo(node.exitTop.x, turnY)
                    paints.reusablePath.lineTo(cardCenterX, turnY)
                    paints.reusablePath.lineTo(cardCenterX, cardTop)
                    drawPath(
                        path = paints.reusablePath,
                        color = if (isHl) ElectricCyan else nodeColor,
                        style = Stroke(
                            width = if (isLinked) 4.2f else 2.2f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = if (isLinked) null else paints.previewDashEffect
                        )
                    )
                    // Outer cabinet gland ring (prensaestopa)
                    drawCircle(Color.White, radius = 5f, center = Offset(node.exitTop.x, geom.cabinetTop + geom.cabinetHeight))
                    drawCircle(nodeColor, radius = 3.2f, center = Offset(node.exitTop.x, geom.cabinetTop + geom.cabinetHeight))

                    // External conduit card
                    drawRoundRect(
                        color = if (extra.isDark) Color(0xFF102A3A) else Color.White,
                        topLeft = Offset(node.cardRect.left, node.cardRect.top),
                        size = Size(node.cardRect.width(), node.cardRect.height()),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = if (isHl) ElectricCyan else nodeColor,
                        topLeft = Offset(node.cardRect.left, node.cardRect.top),
                        size = Size(node.cardRect.width(), node.cardRect.height()),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = if (isHl) 3f else 1.8f, pathEffect = if (isLinked) null else paints.previewDashEffect)
                    )
                    // Accent left bar
                    drawRoundRect(
                        color = nodeColor,
                        topLeft = Offset(node.cardRect.left, node.cardRect.top),
                        size = Size(7f, node.cardRect.height()),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    paints.titleSmallPaint.textAlign = Paint.Align.LEFT
                    paints.titleSmallPaint.color = if (extra.isDark) 0xFFE2E8F0.toInt() else 0xFF0E1D33.toInt()
                    nativeCanvas.drawText(node.title, node.cardRect.left + 13f, node.cardRect.top + 19f, paints.titleSmallPaint)
                    paints.subSmallPaint.textAlign = Paint.Align.LEFT
                    paints.subSmallPaint.color = if (extra.isDark) 0xFF94A3B8.toInt() else 0xFF334155.toInt()
                    nativeCanvas.drawText(node.subtitle, node.cardRect.left + 13f, node.cardRect.top + 34f, paints.subSmallPaint)
                    paints.subSmallPaint.color = if (isLinked) 0xFF0F766E.toInt() else 0xFFD97706.toInt()
                    nativeCanvas.drawText(node.meta, node.cardRect.left + 13f, node.cardRect.top + 48f, paints.subSmallPaint)
                    // Restore centered defaults
                    paints.titleSmallPaint.textAlign = Paint.Align.CENTER
                    paints.titleSmallPaint.color = 0xFF0E1D33.toInt()
                    paints.subSmallPaint.textAlign = Paint.Align.CENTER
                    paints.subSmallPaint.color = 0xFF334155.toInt()
                }
            }

            drawContext.canvas.restore()
        }

        // LAYER 2: Lightweight dynamic overlay (drag ghost, wires, badges, independent anchor handles)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f + panOffset.x
            val cy = size.height / 2f + panOffset.y

            drawContext.canvas.save()
            drawContext.canvas.translate(cx, cy)
            drawContext.canvas.scale(scale, scale)

            // Active dragged device ghost + body
            val activeDragId = draggingPlacementId
            if (activeDragId != null) {
                val dragged = placementsById[activeDragId]
                if (dragged != null) {
                    val (ghostPos, ghostSize) = geom.placementRect(dragged, dragTargetRow, dragTargetMod)
                    drawRoundRect(previewSlotFill, ghostPos, ghostSize, CornerRadius(6f, 6f))
                    drawRoundRect(
                        ElectricCyan, ghostPos, ghostSize, CornerRadius(6f, 6f),
                        style = Stroke(width = 3f, pathEffect = paints.previewDashEffect)
                    )
                    val (innerPos, innerSize) = geom.deviceInnerRect(dragged, dragTargetRow, dragTargetMod)
                    drawDinDeviceCard(
                        placement = dragged,
                        innerPos = innerPos,
                        innerSize = innerSize,
                        isSelected = true,
                        isConnectSource = false,
                        hasError = false,
                        paints = paints
                    )
                }
            }

            // Orthogonal wires routed between exact resolved normalized terminal anchors
            val wires = buildWireGeometries(
                connections = connections,
                placementsById = placementsById,
                geom = geom,
                dragPlacementId = activeDragId,
                dragRow = dragTargetRow,
                dragMod = dragTargetMod,
                dragTermPlacementId = draggingTermPlacementId,
                dragTermId = draggingTermId,
                dragTermNormX = draggingTermNormX,
                dragTermNormY = draggingTermNormY
            )
            val path = paints.reusablePath
            val nativeCanvas = drawContext.canvas.nativeCanvas
            for (i in wires.indices) {
                val wg = wires[i]
                val isSelectedWire = wg.connection.id == selectedConnectionId
                val isHlWire = highlightedCircuitId != null &&
                    (wg.connection.circuitId == highlightedCircuitId ||
                        circuitRowByOutputId[wg.connection.toPlacementId]?.circuit?.id == highlightedCircuitId ||
                        circuitRowByOutputId[wg.connection.fromPlacementId]?.circuit?.id == highlightedCircuitId)
                val wireColor = Color(wg.wireType.hexColor)

                path.reset()
                path.moveTo(wg.startPt.x, wg.startPt.y)
                path.lineTo(wg.startPt.x, wg.midY)
                path.lineTo(wg.endPt.x, wg.midY)
                path.lineTo(wg.endPt.x, wg.endPt.y)

                if (isSelectedWire || isHlWire) {
                    drawPath(
                        path = path,
                        color = ElectricCyan.copy(alpha = if (isSelectedWire) 0.55f else 0.40f),
                        style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                drawPath(
                    path = path,
                    color = wireColor,
                    style = Stroke(
                        width = if (isSelectedWire || isHlWire) 5.5f else 4f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (wg.wireType.dashed) paints.wireDashEffect else null
                    )
                )
                drawCircle(Color.White, radius = 5.5f, center = wg.startPt)
                drawCircle(wireColor, radius = 4f, center = wg.startPt)
                drawCircle(Color.White, radius = 5.5f, center = wg.endPt)
                drawCircle(wireColor, radius = 4f, center = wg.endPt)

                // Midpoint pill badge displaying section + optional circuit ID
                if (wg.badgeText.isNotBlank()) {
                    val textW = paints.wireBadgeTextPaint.measureText(wg.badgeText)
                    val bw = (textW + 12f).coerceAtLeast(30f)
                    val bh = 16f
                    paints.reusableRectF.set(
                        wg.badgeCenter.x - bw / 2f,
                        wg.badgeCenter.y - bh / 2f,
                        wg.badgeCenter.x + bw / 2f,
                        wg.badgeCenter.y + bh / 2f
                    )
                    paints.wireBadgeBgPaint.color = wg.wireType.hexColor.toInt()
                    nativeCanvas.drawRoundRect(paints.reusableRectF, 8f, 8f, paints.wireBadgeBgPaint)
                    if (isSelectedWire) {
                        nativeCanvas.drawRoundRect(paints.reusableRectF, 8f, 8f, paints.wireBadgeStrokePaint)
                    }
                    nativeCanvas.drawText(
                        wg.badgeText,
                        wg.badgeCenter.x,
                        wg.badgeCenter.y + 3.4f,
                        paints.wireBadgeTextPaint
                    )
                }
            }

            // Connection anchor points (visible when toggled ON)
            if (showConnectionPoints) {
                for (i in placements.indices) {
                    val p = placements[i]
                    val isSelectedDevice = p.id in selectedIds
                    val isEditingThisDevice = terminalEditMode && isSelectedDevice && selectedIds.size == 1
                    val isDraggedDevice = p.id == activeDragId
                    val anchors = anchorsByPlacementId[p.id].orEmpty()

                    for (j in anchors.indices) {
                        val anchor = anchors[j]
                        val isDraggingThisAnchor = p.id == draggingTermPlacementId && anchor.id == draggingTermId
                        val isSelectedAnchor = isEditingThisDevice && (anchor.id == selectedTerminalId || isDraggingThisAnchor)
                        val pt = geom.anchorWorldPoint(
                            p = p,
                            anchor = anchor,
                            rowOverride = if (isDraggedDevice) dragTargetRow else p.rowIndex,
                            startOverride = if (isDraggedDevice) dragTargetMod else p.startModule,
                            overrideX = if (isDraggingThisAnchor) draggingTermNormX else null,
                            overrideY = if (isDraggingThisAnchor) draggingTermNormY else null
                        )
                        val dirColor = Color(TerminalDirection.fromName(anchor.direction).badgeHex)

                        if (isEditingThisDevice) {
                            // High-visibility draggable anchor handle with soft ring
                            drawCircle(
                                color = if (isSelectedAnchor) ElectricCyan.copy(alpha = 0.35f) else dirColor.copy(alpha = 0.22f),
                                radius = if (isSelectedAnchor) 15f else 11.5f,
                                center = pt
                            )
                            drawCircle(Color.White, radius = if (isSelectedAnchor) 8.5f else 7f, center = pt)
                            drawCircle(dirColor, radius = if (isSelectedAnchor) 6f else 4.8f, center = pt)

                            if (isSelectedAnchor) {
                                val label = "${anchor.name} (${(if (isDraggingThisAnchor) draggingTermNormX else anchor.normX).formatCoord()}, ${(if (isDraggingThisAnchor) draggingTermNormY else anchor.normY).formatCoord()})"
                                val lw = paints.anchorLabelPaint.measureText(label) + 14f
                                val lh = 18f
                                val ly = if (anchor.normY < 0.35f) pt.y - 26f else pt.y + 24f
                                paints.reusableRectF.set(pt.x - lw / 2f, ly - lh / 2f, pt.x + lw / 2f, ly + lh / 2f)
                                nativeCanvas.drawRoundRect(paints.reusableRectF, 6f, 6f, paints.anchorLabelBgPaint)
                                nativeCanvas.drawText(label, pt.x, ly + 3.5f, paints.anchorLabelPaint)
                            }
                        } else {
                            // Compact non-intrusive terminal dot indicator
                            drawCircle(Color.White.copy(alpha = 0.9f), radius = 4.2f, center = pt)
                            drawCircle(dirColor, radius = 2.8f, center = pt)
                        }
                    }
                }
            }

            drawContext.canvas.restore()
        }
    }
}

private fun Float.formatCoord(): String = String.format(java.util.Locale.US, "%.2f", this)

private fun buildWireGeometries(
    connections: List<BoardConnectionEntity>,
    placementsById: Map<String, BoardPlacementEntity>,
    geom: CanvasGeometry,
    dragPlacementId: String?,
    dragRow: Int,
    dragMod: Int,
    dragTermPlacementId: String?,
    dragTermId: String?,
    dragTermNormX: Float,
    dragTermNormY: Float
): List<WireGeometry> {
    if (connections.isEmpty()) return emptyList()
    return buildList(connections.size) {
        for (idx in connections.indices) {
            val conn = connections[idx]
            val from = placementsById[conn.fromPlacementId] ?: continue
            val to = placementsById[conn.toPlacementId] ?: continue
            val fromAnchor = TerminalAnchorDefaults.resolveAnchor(from, conn.fromTerminalId, conn.terminalFrom, isOrigin = true)
            val toAnchor = TerminalAnchorDefaults.resolveAnchor(to, conn.toTerminalId, conn.terminalTo, isOrigin = false)

            val startPt = geom.anchorWorldPoint(
                p = from,
                anchor = fromAnchor,
                rowOverride = if (from.id == dragPlacementId) dragRow else from.rowIndex,
                startOverride = if (from.id == dragPlacementId) dragMod else from.startModule,
                overrideX = if (from.id == dragTermPlacementId && fromAnchor.id == dragTermId) dragTermNormX else null,
                overrideY = if (from.id == dragTermPlacementId && fromAnchor.id == dragTermId) dragTermNormY else null
            )
            val endPt = geom.anchorWorldPoint(
                p = to,
                anchor = toAnchor,
                rowOverride = if (to.id == dragPlacementId) dragRow else to.rowIndex,
                startOverride = if (to.id == dragPlacementId) dragMod else to.startModule,
                overrideX = if (to.id == dragTermPlacementId && toAnchor.id == dragTermId) dragTermNormX else null,
                overrideY = if (to.id == dragTermPlacementId && toAnchor.id == dragTermId) dragTermNormY else null
            )

            // Route wires neatly into horizontal channels between DIN rails to reduce crossings
            val channelShift = ((idx % 4) - 1.5f) * 9f
            val midY = if (from.rowIndex == to.rowIndex) {
                geom.rowTop(from.rowIndex) + geom.bodyHeightPx + 18f + (idx % 4) * 7f
            } else {
                ((startPt.y + endPt.y) / 2f) + channelShift
            }

            val badge = buildString {
                if (conn.circuitCode.isNotBlank()) append("${conn.circuitCode} · ")
                if (conn.sectionMm2.isNotBlank()) append(conn.sectionMm2)
            }.trim().trimEnd('·').trim()

            add(
                WireGeometry(
                    connection = conn,
                    startPt = startPt,
                    endPt = endPt,
                    midY = midY,
                    badgeCenter = Offset((startPt.x + endPt.x) / 2f, midY),
                    badgeText = badge,
                    wireType = WireType.fromName(conn.wireType)
                )
            )
        }
    }
}

private fun hitTestWire(wires: List<WireGeometry>, point: Offset, tolerance: Float): WireGeometry? {
    for (i in wires.indices.reversed()) {
        val w = wires[i]
        // Hit test midpoint badge pill first
        if (w.badgeText.isNotBlank()) {
            if (abs(point.x - w.badgeCenter.x) <= 34f && abs(point.y - w.badgeCenter.y) <= (tolerance.coerceAtLeast(14f))) {
                return w
            }
        }
        // Hit test 3 orthogonal segments: (start -> start.x, midY -> end.x, midY -> end)
        if (distanceToSegment(point, w.startPt, Offset(w.startPt.x, w.midY)) <= tolerance ||
            distanceToSegment(point, Offset(w.startPt.x, w.midY), Offset(w.endPt.x, w.midY)) <= tolerance ||
            distanceToSegment(point, Offset(w.endPt.x, w.midY), w.endPt) <= tolerance
        ) {
            return w
        }
    }
    return null
}

private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
}

private fun computeCenteredGeometry(
    board: BoardEntity,
    moduleW: Float,
    rowH: Float,
    rowGap: Float,
    bodyH: Float,
    padX: Float,
    padTop: Float,
    padBottom: Float
): CanvasGeometry {
    val railW = board.modulesPerRow * moduleW
    val cabW = railW + padX * 2f
    val cabH = padTop + board.rows * rowH + (board.rows - 1).coerceAtLeast(0) * rowGap + padBottom
    val left = -cabW / 2f
    val top = -cabH / 2f
    return CanvasGeometry(
        cabinetLeft = left,
        cabinetTop = top,
        cabinetWidth = cabW,
        cabinetHeight = cabH,
        railLeft = left + padX,
        moduleWidthPx = moduleW,
        rowHeightPx = rowH,
        rowGapPx = rowGap,
        firstRowTop = top + padTop,
        bodyHeightPx = bodyH
    )
}

private fun DrawScope.drawBusbar(
    left: Float,
    top: Float,
    width: Float,
    color: Color,
    holes: Int,
    label: String,
    labelPaint: Paint
) {
    drawRoundRect(
        color = color.copy(alpha = 0.88f),
        topLeft = Offset(left, top),
        size = Size(width, 16f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    val step = width / holes.coerceAtLeast(1)
    for (i in 0 until holes) {
        drawCircle(
            color = screwBrassColor,
            radius = 3.5f,
            center = Offset(left + step * (i + 0.5f), top + 8f)
        )
    }
    drawContext.canvas.nativeCanvas.drawText(label, left - 20f, top + 12f, labelPaint)
}

private fun buildExternalConduitNodes(
    placements: List<BoardPlacementEntity>,
    circuitRows: List<PanelCircuitRow>,
    conduits: List<ConduitEntity>,
    roomById: Map<String, RoomEntity>,
    geom: CanvasGeometry
): List<ExternalConduitNode> {
    val exitPlacements = placements.filter { it.family == "SALIDA_CIRCUITO" }
    if (exitPlacements.isEmpty()) return emptyList()
    val rowByOutputId = circuitRows.mapNotNull { row -> row.outputPlacement?.id?.let { it to row } }.toMap()
    val sortedExits = exitPlacements.sortedWith(compareBy({ it.rowIndex }, { it.startModule }))
    val cardW = 152f
    val cardH = 58f
    val gap = 14f
    val totalW = sortedExits.size * cardW + (sortedExits.size - 1) * gap
    val startX = -totalW / 2f
    val cardTop = geom.cabinetTop + geom.cabinetHeight + 48f

    return sortedExits.mapIndexed { idx, exit ->
        val row = rowByOutputId[exit.id]
        val conduit = row?.outputConduit
            ?: conduits.firstOrNull { it.exitPlacementId == exit.id }
            ?: exit.circuitId?.let { cid -> conduits.firstOrNull { it.circuitId == cid } }
        val (exitPos, exitSize) = geom.deviceInnerRect(exit)
        val exitBottomCenter = Offset(exitPos.x + exitSize.width / 2f, exitPos.y + exitSize.height)
        val left = startX + idx * (cardW + gap)
        val rect = RectF(left, cardTop, left + cardW, cardTop + cardH)
        val destRoom = conduit?.destRoomId?.let(roomById::get)?.name
            ?: row?.roomNames?.firstOrNull()
            ?: "Sin ambiente"
        val title = if (conduit != null) {
            conduit.name.take(20)
        } else {
            "+ Canalización (${row?.circuit?.code ?: exit.label})"
        }
        val subtitle = if (conduit != null) {
            val typeShort = ConduitType.fromName(conduit.conduitType).shortLabel
            val diam = conduit.diameterOrSize.ifBlank { "diám. s/d" }
            "$typeShort · $diam · ${if (conduit.lengthM > 0) "${conduit.lengthM}m" else "long. s/d"}"
        } else {
            "Destino: $destRoom".take(24)
        }
        val meta = if (conduit != null) {
            val segs = conduit.routeSegments().size
            val pts = (conduit.linkedPointIds().size).coerceAtLeast(row?.pointCount ?: 0)
            "→ $destRoom · $pts pts${if (segs > 0) " · $segs tr." else ""}".take(27)
        } else {
            "Tocá para crear y vincular"
        }
        ExternalConduitNode(
            exitPlacement = exit,
            circuitRow = row,
            conduit = conduit,
            exitTop = exitBottomCenter,
            cardRect = rect,
            title = title,
            subtitle = subtitle,
            meta = meta
        )
    }
}

private fun DrawScope.drawDinDeviceCard(
    placement: BoardPlacementEntity,
    innerPos: Offset,
    innerSize: Size,
    isSelected: Boolean,
    isConnectSource: Boolean,
    hasError: Boolean,
    paints: PanelCanvasPaints,
    outputRow: PanelCircuitRow? = null
) {
    // Rich family-specific schematic vector illustration
    drawTechnicalDeviceArt(
        family = placement.family,
        topLeft = innerPos,
        itemSize = innerSize,
        poles = placement.poles,
        rotationDeg = placement.rotationDeg,
        isGeneric = placement.isGeneric,
        paints = paints.artPaints,
        drawDefaultTerminals = false // Drawn cleanly by independent anchor dots
    )

    val nativeCanvas = drawContext.canvas.nativeCanvas
    val boxLeft = innerPos.x
    val boxTop = innerPos.y
    val boxW = innerSize.width
    val boxH = innerSize.height

    val titlePaint = if (boxW < 46f) paints.titleSmallPaint else paints.titlePaint
    val subPaint = if (boxW < 46f) paints.subSmallPaint else paints.subPaint

    if (placement.family == "SALIDA_CIRCUITO") {
        // Show circuit code, destination room, section, and live L / N / PE connection indicators
        val shortTitle = outputRow?.let { "SAL ${it.circuit.code}" } ?: placement.label
        nativeCanvas.drawText(shortTitle.take(12), boxLeft + boxW / 2f, boxTop + 56f, titlePaint)
        val roomOrName = outputRow?.roomNames?.firstOrNull()
            ?: outputRow?.circuit?.name
            ?: placement.model
        nativeCanvas.drawText(roomOrName.take(12), boxLeft + boxW / 2f, boxTop + 70f, paints.subSmallPaint)
        val sec = outputRow?.link?.phaseSectionMm2?.takeIf { it.isNotBlank() }
            ?: placement.curveType
        if (sec.isNotBlank()) {
            nativeCanvas.drawText(sec.take(10), boxLeft + boxW / 2f, boxTop + 82f, paints.subSmallPaint)
        }
        // Live L / N / PE wiring status pills directly on the physical component
        val dotY = boxTop + boxH - 12f
        val flags = listOf(
            Triple(boxLeft + boxW * 0.22f, Color(0xFFE53935), outputRow?.hasLConnection == true),
            Triple(boxLeft + boxW * 0.50f, Color(0xFF1E88E5), outputRow?.hasNConnection == true),
            Triple(boxLeft + boxW * 0.78f, Color(0xFF2E9E45), outputRow?.hasPeConnection == true)
        )
        for ((dx, color, wired) in flags) {
            if (wired) {
                drawCircle(color, radius = 4.6f, center = Offset(dx, dotY))
            } else {
                drawCircle(Color.White, radius = 4.4f, center = Offset(dx, dotY))
                drawCircle(color, radius = 4.4f, center = Offset(dx, dotY), style = Stroke(width = 1.6f))
            }
        }
    } else {
        // Device identifier label
        nativeCanvas.drawText(
            placement.label,
            boxLeft + boxW / 2f,
            boxTop + 31f,
            titlePaint
        )

        // Summary rating label (e.g., 16A C / 40A 30mA / 2M)
        val subText = buildString {
            if (placement.ratedCurrentA > 0) append("${formatCleanNumber(placement.ratedCurrentA)}A")
            if (placement.curveType.isNotBlank()) append(" ${placement.curveType}")
            if (placement.differentialMa > 0) append(" ${placement.differentialMa}mA")
            if (isEmpty()) append("${placement.moduleWidth}M")
        }.trim()
        nativeCanvas.drawText(
            subText,
            boxLeft + boxW / 2f,
            boxTop + boxH - 18f,
            subPaint
        )
    }

    // Selection / Error / Connect outline
    val borderColor = when {
        hasError -> errorBorderColor
        isConnectSource -> AutomationTurquoise
        isSelected -> ElectricCyan
        placement.family == "SALIDA_CIRCUITO" -> Color(0xFF0F766E)
        else -> defaultBorderColor
    }
    val strokeW = if (hasError || isSelected || isConnectSource) 4.2f else if (placement.family == "SALIDA_CIRCUITO") 2.2f else 1.5f
    drawRoundRect(
        color = borderColor,
        topLeft = innerPos,
        size = innerSize,
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(
            width = strokeW,
            pathEffect = if (isConnectSource) paints.connectDashEffect else null
        )
    )
}
