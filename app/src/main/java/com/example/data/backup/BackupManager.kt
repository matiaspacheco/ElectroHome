package com.example.data.backup

import com.example.BuildConfig
import com.example.data.local.AutomationDeviceEntity
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BoardCircuitLinkEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CatalogComponentEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.PreferenceEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectHistoryEntity
import com.example.data.local.RoomEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class BackupManager {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(ElectroHomeBackupPayload::class.java).indent("  ")

    fun exportJson(
        projects: List<ProjectEntity>,
        history: List<ProjectHistoryEntity> = emptyList(),
        preferences: List<PreferenceEntity> = emptyList(),
        catalogComponents: List<CatalogComponentEntity> = emptyList(),
        boards: List<BoardEntity> = emptyList(),
        boardPlacements: List<BoardPlacementEntity> = emptyList(),
        boardConnections: List<BoardConnectionEntity> = emptyList(),
        rooms: List<RoomEntity> = emptyList(),
        circuits: List<CircuitEntity> = emptyList(),
        electricalPoints: List<ElectricalPointEntity> = emptyList(),
        automationDevices: List<AutomationDeviceEntity> = emptyList(),
        automationRules: List<AutomationRuleEntity> = emptyList(),
        documents: List<DocumentEntity> = emptyList(),
        conduits: List<ConduitEntity> = emptyList(),
        boardCircuitLinks: List<BoardCircuitLinkEntity> = emptyList()
    ): String {
        val payload = ElectroHomeBackupPayload(
            format = SUPPORTED_FORMAT,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = System.currentTimeMillis(),
            projects = projects,
            history = history,
            preferences = preferences,
            catalogComponents = catalogComponents,
            boards = boards,
            boardPlacements = boardPlacements,
            boardConnections = boardConnections,
            rooms = rooms,
            circuits = circuits,
            electricalPoints = electricalPoints,
            automationDevices = automationDevices,
            automationRules = automationRules,
            documents = documents,
            conduits = conduits,
            boardCircuitLinks = boardCircuitLinks
        )
        return adapter.toJson(payload)
    }

    fun parseJson(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Error("El archivo está vacío.")
        }
        return try {
            val payload = adapter.fromJson(rawJson)
                ?: return BackupParseResult.Error("No se pudo interpretar el contenido JSON.")
            if (payload.format != SUPPORTED_FORMAT) {
                return BackupParseResult.Error("El archivo no corresponde a una copia de seguridad de ElectroHome.")
            }
            if (payload.schemaVersion > CURRENT_SCHEMA_VERSION) {
                return BackupParseResult.Error(
                    "Versión de esquema incompatible (${payload.schemaVersion}). Actualizá la aplicación."
                )
            }
            if (payload.projects.any { it.id.isBlank() || it.name.isBlank() }) {
                return BackupParseResult.Error("El respaldo contiene proyectos con identificador o nombre inválido.")
            }
            BackupParseResult.Success(payload)
        } catch (e: Exception) {
            BackupParseResult.Error("Error al leer el respaldo: ${e.message ?: "formato inválido"}")
        }
    }

    companion object {
        const val SUPPORTED_FORMAT = "ELECTROHOME_BACKUP"
        const val CURRENT_SCHEMA_VERSION = 6
    }
}
