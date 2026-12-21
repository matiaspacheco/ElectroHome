package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "board_placements",
    foreignKeys = [
        ForeignKey(
            entity = BoardEntity::class,
            parentColumns = ["id"],
            childColumns = ["board_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["board_id"])]
)
data class BoardPlacementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "board_id") val boardId: String,
    @ColumnInfo(name = "component_id") val componentId: String,
    @ColumnInfo(name = "label") val label: String,
    @ColumnInfo(name = "family") val family: String,
    @ColumnInfo(name = "manufacturer") val manufacturer: String = "Genérico",
    @ColumnInfo(name = "model") val model: String = "",
    @ColumnInfo(name = "row_index") val rowIndex: Int = 0,
    @ColumnInfo(name = "start_module") val startModule: Int = 0,
    @ColumnInfo(name = "module_width") val moduleWidth: Int = 2,
    @ColumnInfo(name = "poles") val poles: Int = 2,
    @ColumnInfo(name = "rated_current_a") val ratedCurrentA: Double = 0.0,
    @ColumnInfo(name = "curve_type") val curveType: String = "",
    @ColumnInfo(name = "differential_ma") val differentialMa: Int = 0,
    @ColumnInfo(name = "breaking_capacity_ka") val breakingCapacityKa: Double = 0.0,
    @ColumnInfo(name = "rotation_deg") val rotationDeg: Int = 0,
    @ColumnInfo(name = "is_generic") val isGeneric: Boolean = true,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "terminals_json") val terminalsJson: String = "",
    @ColumnInfo(name = "zone_id") val zoneId: String = "PROTECCIONES_CIRCUITO",
    @ColumnInfo(name = "circuit_id") val circuitId: String? = null,
    @ColumnInfo(name = "terminal_capacity") val terminalCapacity: Int = 0
)
