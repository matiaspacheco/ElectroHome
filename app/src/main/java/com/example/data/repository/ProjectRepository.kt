package com.example.data.repository

import com.example.data.backup.BackupManager
import com.example.data.backup.ElectroHomeBackupPayload
import com.example.data.local.PreferenceEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectHistoryEntity
import com.example.domain.model.ProjectStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val backupManager: BackupManager = BackupManager()
) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.observeAll()

    fun observeProject(id: String): Flow<ProjectEntity?> = projectDao.observeById(id)

    fun observeHistory(projectId: String): Flow<List<ProjectHistoryEntity>> =
        projectDao.observeHistory(projectId)

    suspend fun getAllOnce(): List<ProjectEntity> = projectDao.getAllOnce()

    suspend fun getByIdOnce(id: String): ProjectEntity? = projectDao.getByIdOnce(id)

    suspend fun saveProject(
        project: ProjectEntity,
        actionLabel: String = "Proyecto guardado",
        detail: String = ""
    ): ProjectEntity {
        val now = System.currentTimeMillis()
        val existing = projectDao.getByIdOnce(project.id)
        val normalized = project.copy(
            name = project.name.trim(),
            clientName = project.clientName.trim(),
            address = project.address.trim(),
            locality = project.locality.trim(),
            province = project.province.trim(),
            country = project.country.trim().ifBlank { "Argentina" },
            utilityCompany = project.utilityCompany.trim(),
            competentAuthority = project.competentAuthority.trim(),
            normReference = project.normReference.trim(),
            notes = project.notes.trim(),
            createdAt = existing?.createdAt ?: project.createdAt,
            updatedAt = now
        )
        if (existing == null) projectDao.upsert(normalized) else projectDao.update(normalized)
        projectDao.insertHistory(
            ProjectHistoryEntity(
                projectId = normalized.id,
                action = if (existing == null) "Proyecto creado" else actionLabel,
                detail = detail.ifBlank { "${normalized.supplyType} · ${normalized.voltage}V / ${normalized.frequency}Hz" },
                timestamp = now
            )
        )
        return normalized
    }

    suspend fun duplicateProject(sourceId: String): ProjectEntity? {
        val source = projectDao.getByIdOnce(sourceId) ?: return null
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            name = "${source.name} (Copia)",
            status = ProjectStatus.BORRADOR.name,
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsert(copy)
        projectDao.insertHistory(
            ProjectHistoryEntity(
                projectId = copy.id,
                action = "Duplicado",
                detail = "Creado a partir de \"${source.name}\"",
                timestamp = now
            )
        )
        return copy
    }

    suspend fun toggleArchive(projectId: String): ProjectEntity? {
        val project = projectDao.getByIdOnce(projectId) ?: return null
        val isArchived = project.status == ProjectStatus.ARCHIVADO.name
        val nextStatus = if (isArchived) ProjectStatus.EN_CURSO.name else ProjectStatus.ARCHIVADO.name
        val updated = project.copy(status = nextStatus, updatedAt = System.currentTimeMillis())
        projectDao.update(updated)
        projectDao.insertHistory(
            ProjectHistoryEntity(
                projectId = updated.id,
                action = if (isArchived) "Restaurado del archivo" else "Archivado",
                detail = "Estado cambiado a ${ProjectStatus.fromName(nextStatus).label}",
                timestamp = updated.updatedAt
            )
        )
        return updated
    }

    suspend fun deleteProject(projectId: String) {
        projectDao.deleteById(projectId)
    }

    suspend fun createDemoProject(
        defaultProvince: String = "San Juan",
        defaultLocality: String = "Capital"
    ): ProjectEntity {
        val now = System.currentTimeMillis()
        val demo = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = "Vivienda Demo — Casa del Sol",
            clientName = "Ejemplo Ficticio (DEMO)",
            address = "Calle Ejemplo 123 (sin validez real)",
            locality = defaultLocality.ifBlank { "Capital" },
            province = defaultProvince.ifBlank { "San Juan" },
            country = "Argentina",
            dwellingType = "CASA",
            floors = 2,
            supplyType = "TRIFASICO",
            voltage = 380,
            frequency = 50,
            utilityCompany = "Distribuidora a confirmar",
            competentAuthority = "Autoridad local a confirmar",
            normReference = "AEA 90364 (edición y cláusulas a confirmar)",
            status = ProjectStatus.EN_CURSO.name,
            notes = "DATO DE DEMOSTRACIÓN: Proyecto creado únicamente para probar la interfaz, guardado SQLite, filtros y copias de seguridad.",
            isDemo = true,
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsert(demo)
        projectDao.insertHistory(
            ProjectHistoryEntity(
                projectId = demo.id,
                action = "Proyecto demo creado",
                detail = "Etiquetado explícitamente como dato de demostración",
                timestamp = now
            )
        )
        return demo
    }

    suspend fun buildFullBackupJson(
        preferences: List<PreferenceEntity>,
        catalogComponents: List<com.example.data.local.CatalogComponentEntity> = emptyList(),
        boards: List<com.example.data.local.BoardEntity> = emptyList(),
        boardPlacements: List<com.example.data.local.BoardPlacementEntity> = emptyList(),
        boardConnections: List<com.example.data.local.BoardConnectionEntity> = emptyList(),
        rooms: List<com.example.data.local.RoomEntity> = emptyList(),
        circuits: List<com.example.data.local.CircuitEntity> = emptyList(),
        electricalPoints: List<com.example.data.local.ElectricalPointEntity> = emptyList(),
        automationDevices: List<com.example.data.local.AutomationDeviceEntity> = emptyList(),
        automationRules: List<com.example.data.local.AutomationRuleEntity> = emptyList(),
        documents: List<com.example.data.local.DocumentEntity> = emptyList(),
        conduits: List<com.example.data.local.ConduitEntity> = emptyList(),
        boardCircuitLinks: List<com.example.data.local.BoardCircuitLinkEntity> = emptyList()
    ): String {
        val projects = projectDao.getAllOnce()
        val history = projectDao.getAllHistoryOnce()
        return backupManager.exportJson(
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
    }

    suspend fun buildSingleProjectBackupJson(
        projectId: String,
        boards: List<com.example.data.local.BoardEntity> = emptyList(),
        boardPlacements: List<com.example.data.local.BoardPlacementEntity> = emptyList(),
        boardConnections: List<com.example.data.local.BoardConnectionEntity> = emptyList(),
        rooms: List<com.example.data.local.RoomEntity> = emptyList(),
        circuits: List<com.example.data.local.CircuitEntity> = emptyList(),
        electricalPoints: List<com.example.data.local.ElectricalPointEntity> = emptyList(),
        automationDevices: List<com.example.data.local.AutomationDeviceEntity> = emptyList(),
        automationRules: List<com.example.data.local.AutomationRuleEntity> = emptyList(),
        documents: List<com.example.data.local.DocumentEntity> = emptyList(),
        conduits: List<com.example.data.local.ConduitEntity> = emptyList(),
        boardCircuitLinks: List<com.example.data.local.BoardCircuitLinkEntity> = emptyList()
    ): String? {
        val project = projectDao.getByIdOnce(projectId) ?: return null
        val history = projectDao.getAllHistoryOnce().filter { it.projectId == projectId }
        val projectBoards = boards.filter { it.projectId == projectId }
        val boardIds = projectBoards.map { it.id }.toSet()
        val projectPlacements = boardPlacements.filter { it.boardId in boardIds }
        val projectConnections = boardConnections.filter { it.boardId in boardIds }
        return backupManager.exportJson(
            projects = listOf(project),
            history = history,
            preferences = emptyList(),
            boards = projectBoards,
            boardPlacements = projectPlacements,
            boardConnections = projectConnections,
            rooms = rooms.filter { it.projectId == projectId },
            circuits = circuits.filter { it.projectId == projectId },
            electricalPoints = electricalPoints.filter { it.projectId == projectId },
            automationDevices = automationDevices.filter { it.projectId == projectId },
            automationRules = automationRules.filter { it.projectId == projectId },
            documents = documents.filter { it.projectId == projectId },
            conduits = conduits.filter { it.projectId == projectId },
            boardCircuitLinks = boardCircuitLinks.filter { it.boardId in boardIds }
        )
    }

    suspend fun restoreProjectsFromPayload(payload: ElectroHomeBackupPayload): Int {
        if (payload.projects.isEmpty()) return 0
        projectDao.upsertAll(payload.projects)
        val validIds = payload.projects.map { it.id }.toSet()
        val matchingHistory = payload.history.filter { it.projectId in validIds }
        if (matchingHistory.isNotEmpty()) {
            projectDao.insertHistoryAll(matchingHistory)
        }
        val now = System.currentTimeMillis()
        payload.projects.forEach { project ->
            projectDao.insertHistory(
                ProjectHistoryEntity(
                    projectId = project.id,
                    action = "Importado desde respaldo",
                    detail = "Esquema v${payload.schemaVersion}",
                    timestamp = now
                )
            )
        }
        return payload.projects.size
    }
}
