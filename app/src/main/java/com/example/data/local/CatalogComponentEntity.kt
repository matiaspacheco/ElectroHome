package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "catalog_components")
data class CatalogComponentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "family") val family: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "manufacturer") val manufacturer: String = "Genérico (sin marca)",
    @ColumnInfo(name = "model") val model: String = "Referencia genérica",
    @ColumnInfo(name = "description") val description: String = "",
    @ColumnInfo(name = "declared_standard") val declaredStandard: String = "",
    @ColumnInfo(name = "poles") val poles: Int = 0,
    @ColumnInfo(name = "rated_current_a") val ratedCurrentA: Double = 0.0,
    @ColumnInfo(name = "voltage_v") val voltageV: Int = 230,
    @ColumnInfo(name = "curve_type") val curveType: String = "",
    @ColumnInfo(name = "differential_ma") val differentialMa: Int = 0,
    @ColumnInfo(name = "breaking_capacity_ka") val breakingCapacityKa: Double = 0.0,
    @ColumnInfo(name = "admissible_section_mm2") val admissibleSectionMm2: String = "",
    @ColumnInfo(name = "width_mm") val widthMm: Double = 0.0,
    @ColumnInfo(name = "height_mm") val heightMm: Double = 0.0,
    @ColumnInfo(name = "depth_mm") val depthMm: Double = 0.0,
    @ColumnInfo(name = "din_modules") val dinModules: Int = 0,
    @ColumnInfo(name = "mounting_type") val mountingType: String = "RIEL_DIN",
    @ColumnInfo(name = "compatibilities") val compatibilities: String = "",
    @ColumnInfo(name = "document_ref") val documentRef: String = "",
    @ColumnInfo(name = "source_info") val sourceInfo: String = "Dato genérico de referencia — verificar con ficha oficial",
    @ColumnInfo(name = "search_aliases") val searchAliases: String = "",
    @ColumnInfo(name = "is_generic") val isGeneric: Boolean = true,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
