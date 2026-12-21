package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "board_connections",
    foreignKeys = [
        ForeignKey(
            entity = BoardEntity::class,
            parentColumns = ["id"],
            childColumns = ["board_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BoardPlacementEntity::class,
            parentColumns = ["id"],
            childColumns = ["from_placement_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BoardPlacementEntity::class,
            parentColumns = ["id"],
            childColumns = ["to_placement_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["board_id"]),
        Index(value = ["from_placement_id"]),
        Index(value = ["to_placement_id"])
    ]
)
data class BoardConnectionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "board_id") val boardId: String,
    @ColumnInfo(name = "from_placement_id") val fromPlacementId: String,
    @ColumnInfo(name = "to_placement_id") val toPlacementId: String,
    @ColumnInfo(name = "wire_type") val wireType: String = "FASE",
    @ColumnInfo(name = "section_mm2") val sectionMm2: String = "",
    @ColumnInfo(name = "terminal_from") val terminalFrom: String = "Salida",
    @ColumnInfo(name = "terminal_to") val terminalTo: String = "Entrada",
    @ColumnInfo(name = "label") val label: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "from_terminal_id") val fromTerminalId: String = "",
    @ColumnInfo(name = "to_terminal_id") val toTerminalId: String = "",
    @ColumnInfo(name = "circuit_code") val circuitCode: String = "",
    @ColumnInfo(name = "circuit_id") val circuitId: String? = null,
    @ColumnInfo(name = "insulation_type") val insulationType: String = "",
    @ColumnInfo(name = "conductor_material") val conductorMaterial: String = "Cobre",
    @ColumnInfo(name = "conductor_count") val conductorCount: Int = 1,
    @ColumnInfo(name = "length_m") val lengthM: Double = 0.0,
    @ColumnInfo(name = "ambient_temp_c") val ambientTempC: Double = 40.0,
    @ColumnInfo(name = "install_method") val installMethod: String = ""
)
