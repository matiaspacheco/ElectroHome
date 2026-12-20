package com.example.data.repository

import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardDao
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class BoardRepository(private val boardDao: BoardDao) {
    val allBoards: Flow<List<BoardEntity>> = boardDao.observeAllBoards()

    fun observeBoardsByProject(projectId: String): Flow<List<BoardEntity>> =
        boardDao.observeBoardsByProject(projectId)

    fun observeBoard(boardId: String): Flow<BoardEntity?> = boardDao.observeBoardById(boardId)

    fun observePlacements(boardId: String): Flow<List<BoardPlacementEntity>> =
        boardDao.observePlacements(boardId)

    fun observeConnections(boardId: String): Flow<List<BoardConnectionEntity>> =
        boardDao.observeConnections(boardId)

    suspend fun getAllBoardsOnce(): List<BoardEntity> = boardDao.getAllBoardsOnce()
    suspend fun getAllPlacementsOnce(): List<BoardPlacementEntity> = boardDao.getAllPlacementsOnce()
    suspend fun getAllConnectionsOnce(): List<BoardConnectionEntity> = boardDao.getAllConnectionsOnce()
    suspend fun getPlacementsOnce(boardId: String): List<BoardPlacementEntity> =
        boardDao.getPlacementsOnce(boardId)
    suspend fun getConnectionsOnce(boardId: String): List<BoardConnectionEntity> =
        boardDao.getConnectionsOnce(boardId)

    suspend fun saveBoard(board: BoardEntity): BoardEntity {
        val normalized = board.copy(
            id = board.id.ifBlank { UUID.randomUUID().toString() },
            name = board.name.trim().ifBlank { "Tablero Principal" },
            manufacturer = board.manufacturer.trim().ifBlank { "Genérico" },
            model = board.model.trim().ifBlank { "Gabinete DIN" },
            rows = board.rows.coerceIn(1, 6),
            modulesPerRow = board.modulesPerRow.coerceIn(4, 36),
            widthMm = board.widthMm.coerceAtLeast(100),
            heightMm = board.heightMm.coerceAtLeast(100),
            depthMm = board.depthMm.coerceAtLeast(50),
            updatedAt = System.currentTimeMillis()
        )
        val existing = boardDao.getBoardOnce(normalized.id)
        if (existing == null) boardDao.upsertBoard(normalized) else boardDao.updateBoard(normalized)
        return normalized
    }

    suspend fun deleteBoard(boardId: String) = boardDao.deleteBoardById(boardId)

    suspend fun upsertPlacement(placement: BoardPlacementEntity) {
        val existing = boardDao.getPlacementOnce(placement.id)
        if (existing == null) boardDao.upsertPlacement(placement) else boardDao.updatePlacement(placement)
        boardDao.touchBoard(placement.boardId, System.currentTimeMillis())
    }

    suspend fun deletePlacement(placementId: String) {
        boardDao.deletePlacementById(placementId)
    }

    suspend fun updatePlacementTerminals(boardId: String, placementId: String, terminalsJson: String) {
        boardDao.updatePlacementTerminals(placementId, terminalsJson)
        boardDao.touchBoard(boardId, System.currentTimeMillis())
    }

    suspend fun upsertConnection(connection: BoardConnectionEntity) {
        boardDao.upsertConnection(connection)
        boardDao.touchBoard(connection.boardId, System.currentTimeMillis())
    }

    suspend fun updateConnection(connection: BoardConnectionEntity) {
        boardDao.updateConnection(connection)
        boardDao.touchBoard(connection.boardId, System.currentTimeMillis())
    }

    suspend fun deleteConnection(connectionId: String) {
        boardDao.deleteConnectionById(connectionId)
    }

    suspend fun replaceBoardLayout(
        boardId: String,
        placements: List<BoardPlacementEntity>,
        connections: List<BoardConnectionEntity>
    ) {
        boardDao.replaceBoardLayout(boardId, placements, connections)
        boardDao.touchBoard(boardId, System.currentTimeMillis())
    }

    suspend fun restoreAll(
        boards: List<BoardEntity>,
        placements: List<BoardPlacementEntity>,
        connections: List<BoardConnectionEntity>
    ) {
        if (boards.isNotEmpty()) boardDao.upsertBoards(boards)
        val validBoardIds = boards.map { it.id }.toSet()
        val validPlacements = placements.filter { it.boardId in validBoardIds }
        if (validPlacements.isNotEmpty()) boardDao.upsertPlacements(validPlacements)
        val validPlacementIds = validPlacements.map { it.id }.toSet()
        val validConnections = connections.filter {
            it.boardId in validBoardIds &&
                it.fromPlacementId in validPlacementIds &&
                it.toPlacementId in validPlacementIds
        }
        if (validConnections.isNotEmpty()) boardDao.upsertConnections(validConnections)
    }
}
