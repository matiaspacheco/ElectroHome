package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "boards",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["project_id"])]
)
data class BoardEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "enclosure_type") val enclosureType: String = "EMBUTIR",
    @ColumnInfo(name = "manufacturer") val manufacturer: String = "Genérico",
    @ColumnInfo(name = "model") val model: String = "Gabinete DIN",
    @ColumnInfo(name = "width_mm") val widthMm: Int = 340,
    @ColumnInfo(name = "height_mm") val heightMm: Int = 460,
    @ColumnInfo(name = "depth_mm") val depthMm: Int = 110,
    @ColumnInfo(name = "rows") val rows: Int = 2,
    @ColumnInfo(name = "modules_per_row") val modulesPerRow: Int = 12,
    @ColumnInfo(name = "ip_rating") val ipRating: String = "IP40",
    @ColumnInfo(name = "accessories") val accessories: String = "Riel DIN, barra N y PE",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
