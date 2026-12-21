package com.example.data.backup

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
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ElectroHomeBackupPayload(
    val format: String = "ELECTROHOME_BACKUP",
    val schemaVersion: Int = 6,
    val appVersion: String = "",
    val exportedAt: Long = System.currentTimeMillis(),
    val projects: List<ProjectEntity> = emptyList(),
    val history: List<ProjectHistoryEntity> = emptyList(),
    val preferences: List<PreferenceEntity> = emptyList(),
    val catalogComponents: List<CatalogComponentEntity> = emptyList(),
    val boards: List<BoardEntity> = emptyList(),
    val boardPlacements: List<BoardPlacementEntity> = emptyList(),
    val boardConnections: List<BoardConnectionEntity> = emptyList(),
    val rooms: List<RoomEntity> = emptyList(),
    val circuits: List<CircuitEntity> = emptyList(),
    val electricalPoints: List<ElectricalPointEntity> = emptyList(),
    val automationDevices: List<AutomationDeviceEntity> = emptyList(),
    val automationRules: List<AutomationRuleEntity> = emptyList(),
    val documents: List<DocumentEntity> = emptyList(),
    val conduits: List<ConduitEntity> = emptyList(),
    val boardCircuitLinks: List<BoardCircuitLinkEntity> = emptyList()
)

sealed class BackupParseResult {
    data class Success(val payload: ElectroHomeBackupPayload) : BackupParseResult()
    data class Error(val message: String) : BackupParseResult()
}
