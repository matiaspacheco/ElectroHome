package com.example.engineering

import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity

data class RowOccupancy(
    val rowIndex: Int,
    val usedModules: Int,
    val capacityModules: Int,
    val hasOverlap: Boolean,
    val hasOverflow: Boolean
) {
    val freeModules: Int get() = (capacityModules - usedModules).coerceAtLeast(0)
    val percent: Int
        get() = if (capacityModules <= 0) 0 else ((usedModules * 100f) / capacityModules).toInt()
}

data class BoardValidationSummary(
    val totalCapacity: Int,
    val totalUsed: Int,
    val occupancyPercent: Int,
    val rowStats: List<RowOccupancy>,
    val overlappingIds: Set<String>,
    val outOfBoundsIds: Set<String>,
    val warnings: List<String>
) {
    val hasCriticalErrors: Boolean get() = overlappingIds.isNotEmpty() || outOfBoundsIds.isNotEmpty()
    val totalFree: Int get() = (totalCapacity - totalUsed).coerceAtLeast(0)
}

/**
 * Pure geometry and enclosure occupancy validator for DIN rail boards.
 * Strictly enforces: visual proximity never counts as an electrical connection.
 */
object BoardGeometryValidator {

    fun validate(board: BoardEntity, placements: List<BoardPlacementEntity>): BoardValidationSummary {
        val overlappingIds = mutableSetOf<String>()
        val outOfBoundsIds = mutableSetOf<String>()
        val rowStats = mutableListOf<RowOccupancy>()
        val warnings = mutableListOf<String>()

        for (p in placements) {
            val invalidRow = p.rowIndex < 0 || p.rowIndex >= board.rows
            val invalidHorizontal = p.startModule < 0 ||
                p.moduleWidth <= 0 ||
                (p.startModule + p.moduleWidth) > board.modulesPerRow
            if (invalidRow || invalidHorizontal) {
                outOfBoundsIds.add(p.id)
            }
        }

        for (row in 0 until board.rows) {
            val rowItems = placements.filter { it.rowIndex == row }
            var rowOverlap = false
            for (i in rowItems.indices) {
                val a = rowItems[i]
                val aStart = a.startModule
                val aEnd = a.startModule + a.moduleWidth
                for (j in i + 1 until rowItems.size) {
                    val b = rowItems[j]
                    val bStart = b.startModule
                    val bEnd = b.startModule + b.moduleWidth
                    if (aStart < bEnd && bStart < aEnd) {
                        overlappingIds.add(a.id)
                        overlappingIds.add(b.id)
                        rowOverlap = true
                    }
                }
            }
            val used = rowItems.sumOf { it.moduleWidth.coerceAtLeast(0) }
            val hasOverflow = rowItems.any { it.id in outOfBoundsIds } || used > board.modulesPerRow
            rowStats.add(
                RowOccupancy(
                    rowIndex = row,
                    usedModules = used,
                    capacityModules = board.modulesPerRow,
                    hasOverlap = rowOverlap,
                    hasOverflow = hasOverflow
                )
            )
        }

        val totalCapacity = (board.rows * board.modulesPerRow).coerceAtLeast(1)
        val totalUsed = placements.sumOf { it.moduleWidth.coerceAtLeast(0) }
        val pct = ((totalUsed * 100f) / totalCapacity).toInt()

        if (outOfBoundsIds.isNotEmpty()) {
            warnings.add("${outOfBoundsIds.size} componente(s) fuera de los límites del gabinete.")
        }
        if (overlappingIds.isNotEmpty()) {
            warnings.add("${overlappingIds.size} componente(s) presentan superposición incompatible.")
        }
        if (pct >= 80 && overlappingIds.isEmpty() && outOfBoundsIds.isEmpty()) {
            warnings.add("Ocupación alta ($pct%). Se recomienda prever reserva libre para futuras ampliaciones y disipación térmica.")
        }
        if (totalUsed > totalCapacity) {
            warnings.add("Se excedió la capacidad total de módulos DIN del gabinete ($totalUsed/$totalCapacity).")
        }

        return BoardValidationSummary(
            totalCapacity = totalCapacity,
            totalUsed = totalUsed,
            occupancyPercent = pct,
            rowStats = rowStats,
            overlappingIds = overlappingIds,
            outOfBoundsIds = outOfBoundsIds,
            warnings = warnings
        )
    }

    /**
     * Finds the first free DIN slot (rowIndex, startModule) for a component of width [moduleWidth].
     * Returns null if no contiguous space fits in the enclosure.
     */
    fun findFirstFreeSlot(
        board: BoardEntity,
        placements: List<BoardPlacementEntity>,
        moduleWidth: Int
    ): Pair<Int, Int>? {
        val width = moduleWidth.coerceAtLeast(1)
        if (width > board.modulesPerRow) return null
        for (row in 0 until board.rows) {
            val occupied = BooleanArray(board.modulesPerRow)
            placements.filter { it.rowIndex == row }.forEach { item ->
                val end = (item.startModule + item.moduleWidth).coerceAtMost(board.modulesPerRow)
                for (m in item.startModule.coerceAtLeast(0) until end) {
                    occupied[m] = true
                }
            }
            var runStart = -1
            var runLen = 0
            for (m in 0 until board.modulesPerRow) {
                if (!occupied[m]) {
                    if (runStart == -1) runStart = m
                    runLen++
                    if (runLen == width) return row to runStart
                } else {
                    runStart = -1
                    runLen = 0
                }
            }
        }
        return null
    }

    /**
     * Packs components in a given row sequentially from left (module 0) without gaps.
     */
    fun alignRowLeft(
        board: BoardEntity,
        placements: List<BoardPlacementEntity>,
        rowIndex: Int
    ): List<BoardPlacementEntity> {
        val sorted = placements
            .filter { it.rowIndex == rowIndex }
            .sortedBy { it.startModule }
        var cursor = 0
        val updatedRow = sorted.map { item ->
            val placed = item.copy(startModule = cursor)
            cursor += item.moduleWidth.coerceAtLeast(1)
            placed
        }.associateBy { it.id }

        return placements.map { updatedRow[it.id] ?: it }
    }

    /**
     * Evenly distributes components across the row when total width allows it.
     */
    fun distributeRowEvenly(
        board: BoardEntity,
        placements: List<BoardPlacementEntity>,
        rowIndex: Int
    ): List<BoardPlacementEntity> {
        val sorted = placements
            .filter { it.rowIndex == rowIndex }
            .sortedBy { it.startModule }
        if (sorted.size <= 1) return alignRowLeft(board, placements, rowIndex)
        val totalWidth = sorted.sumOf { it.moduleWidth.coerceAtLeast(1) }
        val freeSpace = board.modulesPerRow - totalWidth
        if (freeSpace <= 0) return alignRowLeft(board, placements, rowIndex)
        val gap = freeSpace / (sorted.size - 1)
        var cursor = 0
        val updated = sorted.mapIndexed { idx, item ->
            val start = if (idx == sorted.lastIndex) {
                (board.modulesPerRow - item.moduleWidth).coerceAtLeast(cursor)
            } else {
                cursor
            }
            cursor = start + item.moduleWidth + gap
            item.copy(startModule = start)
        }.associateBy { it.id }
        return placements.map { updated[it.id] ?: it }
    }
}
