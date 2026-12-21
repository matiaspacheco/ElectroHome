package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BoardDao {
    @Query("SELECT * FROM boards ORDER BY updated_at DESC")
    fun observeAllBoards(): Flow<List<BoardEntity>>

    @Query("SELECT * FROM boards WHERE project_id = :projectId ORDER BY updated_at DESC")
    fun observeBoardsByProject(projectId: String): Flow<List<BoardEntity>>

    @Query("SELECT * FROM boards ORDER BY updated_at DESC")
    suspend fun getAllBoardsOnce(): List<BoardEntity>

    @Query("SELECT * FROM boards WHERE id = :boardId LIMIT 1")
    fun observeBoardById(boardId: String): Flow<BoardEntity?>

    @Query("SELECT * FROM boards WHERE id = :boardId LIMIT 1")
    suspend fun getBoardOnce(boardId: String): BoardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoard(board: BoardEntity)

    @androidx.room.Update
    suspend fun updateBoard(board: BoardEntity)

    @Query("UPDATE boards SET updated_at = :timestamp WHERE id = :boardId")
    suspend fun touchBoard(boardId: String, timestamp: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoards(boards: List<BoardEntity>)

    @Query("DELETE FROM boards WHERE id = :boardId")
    suspend fun deleteBoardById(boardId: String)

    // Placements
    @Query("SELECT * FROM board_placements WHERE board_id = :boardId ORDER BY row_index ASC, start_module ASC")
    fun observePlacements(boardId: String): Flow<List<BoardPlacementEntity>>

    @Query("SELECT * FROM board_placements WHERE board_id = :boardId ORDER BY row_index ASC, start_module ASC")
    suspend fun getPlacementsOnce(boardId: String): List<BoardPlacementEntity>

    @Query("SELECT * FROM board_placements")
    suspend fun getAllPlacementsOnce(): List<BoardPlacementEntity>

    @Query("SELECT * FROM board_placements WHERE id = :placementId LIMIT 1")
    suspend fun getPlacementOnce(placementId: String): BoardPlacementEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlacementIfAbsent(placement: BoardPlacementEntity): Long

    @androidx.room.Update
    suspend fun updatePlacement(placement: BoardPlacementEntity)

    @Transaction
    suspend fun upsertPlacement(placement: BoardPlacementEntity) {
        if (insertPlacementIfAbsent(placement) == -1L) {
            updatePlacement(placement)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlacements(placements: List<BoardPlacementEntity>)

    @Query("DELETE FROM board_placements WHERE id = :placementId")
    suspend fun deletePlacementById(placementId: String)

    @Query("DELETE FROM board_placements WHERE board_id = :boardId")
    suspend fun deleteAllPlacementsForBoard(boardId: String)

    // Connections
    @Query("SELECT * FROM board_connections WHERE board_id = :boardId")
    fun observeConnections(boardId: String): Flow<List<BoardConnectionEntity>>

    @Query("SELECT * FROM board_connections WHERE board_id = :boardId")
    suspend fun getConnectionsOnce(boardId: String): List<BoardConnectionEntity>

    @Query("SELECT * FROM board_connections")
    suspend fun getAllConnectionsOnce(): List<BoardConnectionEntity>

    @Query("UPDATE board_placements SET terminals_json = :terminalsJson WHERE id = :placementId")
    suspend fun updatePlacementTerminals(placementId: String, terminalsJson: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnection(connection: BoardConnectionEntity)

    @androidx.room.Update
    suspend fun updateConnection(connection: BoardConnectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnections(connections: List<BoardConnectionEntity>)

    @Query("DELETE FROM board_connections WHERE id = :connectionId")
    suspend fun deleteConnectionById(connectionId: String)

    @Query("DELETE FROM board_connections WHERE board_id = :boardId")
    suspend fun deleteAllConnectionsForBoard(boardId: String)

    @Transaction
    suspend fun replaceBoardLayout(
        boardId: String,
        placements: List<BoardPlacementEntity>,
        connections: List<BoardConnectionEntity>
    ) {
        deleteAllConnectionsForBoard(boardId)
        deleteAllPlacementsForBoard(boardId)
        if (placements.isNotEmpty()) upsertPlacements(placements)
        if (connections.isNotEmpty()) upsertConnections(connections)
    }
}
