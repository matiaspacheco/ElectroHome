package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

/**
 * Canalizaciones externas al tablero (cañerías, conductos, bandejas, canaletas,
 * cajas de paso y de derivación) vinculadas al proyecto y opcionalmente a un circuito.
 */
@JsonClass(generateAdapter = true)
@Entity(
    tableName = "conduits",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["project_id"]),
        Index(value = ["circuit_id"])
    ]
)
data class ConduitEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "circuit_id") val circuitId: String? = null,
    @ColumnInfo(name = "conduit_type") val conduitType: String = "CANERIA",
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "material") val material: String = "PVC rígido / corrugado (a confirmar)",
    @ColumnInfo(name = "diameter_or_size") val diameterOrSize: String = "",
    @ColumnInfo(name = "inner_area_mm2") val innerAreaMm2: Double = 0.0,
    @ColumnInfo(name = "length_m") val lengthM: Double = 0.0,
    @ColumnInfo(name = "conductor_count") val conductorCount: Int = 0,
    @ColumnInfo(name = "conductor_outer_area_mm2") val conductorOuterAreaMm2: Double = 0.0,
    @ColumnInfo(name = "fill_percent") val fillPercent: Double? = null,
    @ColumnInfo(name = "origin_room_id") val originRoomId: String? = null,
    @ColumnInfo(name = "dest_room_id") val destRoomId: String? = null,
    @ColumnInfo(name = "bends_count") val bendsCount: Int = 0,
    @ColumnInfo(name = "branches_note") val branchesNote: String = "",
    @ColumnInfo(name = "route_notes") val routeNotes: String = "",
    @ColumnInfo(name = "route_segments_json") val routeSegmentsJson: String = "",
    @ColumnInfo(name = "linked_point_ids_csv") val linkedPointIdsCsv: String = "",
    @ColumnInfo(name = "exit_placement_id") val exitPlacementId: String? = null
)

/**
 * Vínculo único (board_id, circuit_id) entre un circuito real del proyecto y un tablero.
 * Evita duplicar circuitos al incorporarlos al tablero y mantiene sincronización bidireccional
 * sin borrar la disposición ni las coordenadas personalizadas de bornes.
 */
@JsonClass(generateAdapter = true)
@Entity(
    tableName = "board_circuit_links",
    foreignKeys = [
        ForeignKey(
            entity = BoardEntity::class,
            parentColumns = ["id"],
            childColumns = ["board_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CircuitEntity::class,
            parentColumns = ["id"],
            childColumns = ["circuit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["board_id", "circuit_id"], unique = true),
        Index(value = ["board_id"]),
        Index(value = ["circuit_id"])
    ]
)
data class BoardCircuitLinkEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "board_id") val boardId: String,
    @ColumnInfo(name = "circuit_id") val circuitId: String,
    @ColumnInfo(name = "protection_placement_id") val protectionPlacementId: String? = null,
    @ColumnInfo(name = "neutral_placement_id") val neutralPlacementId: String? = null,
    @ColumnInfo(name = "pe_placement_id") val pePlacementId: String? = null,
    @ColumnInfo(name = "output_conduit_id") val outputConduitId: String? = null,
    @ColumnInfo(name = "output_terminal_label") val outputTerminalLabel: String = "",
    @ColumnInfo(name = "phase_section_mm2") val phaseSectionMm2: String = "",
    @ColumnInfo(name = "neutral_section_mm2") val neutralSectionMm2: String = "",
    @ColumnInfo(name = "pe_section_mm2") val peSectionMm2: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "output_placement_id") val outputPlacementId: String? = null
)
