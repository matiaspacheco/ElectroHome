package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "client_name") val clientName: String = "",
    @ColumnInfo(name = "address") val address: String = "",
    @ColumnInfo(name = "locality") val locality: String = "",
    @ColumnInfo(name = "province") val province: String = "San Juan",
    @ColumnInfo(name = "country") val country: String = "Argentina",
    @ColumnInfo(name = "dwelling_type") val dwellingType: String = "CASA",
    @ColumnInfo(name = "floors") val floors: Int = 1,
    @ColumnInfo(name = "supply_type") val supplyType: String = "MONOFASICO",
    @ColumnInfo(name = "voltage") val voltage: Int = 220,
    @ColumnInfo(name = "frequency") val frequency: Int = 50,
    @ColumnInfo(name = "utility_company") val utilityCompany: String = "",
    @ColumnInfo(name = "competent_authority") val competentAuthority: String = "",
    @ColumnInfo(name = "norm_reference") val normReference: String = "AEA 90364 (edición a confirmar)",
    @ColumnInfo(name = "status") val status: String = "BORRADOR",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "is_demo") val isDemo: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
