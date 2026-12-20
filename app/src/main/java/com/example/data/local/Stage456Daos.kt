package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ElectricalDao {
    // Rooms
    @Query("SELECT * FROM rooms WHERE project_id = :projectId ORDER BY name ASC")
    fun observeRooms(projectId: String): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms")
    suspend fun getAllRoomsOnce(): List<RoomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoom(room: RoomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRooms(rooms: List<RoomEntity>)

    @Query("DELETE FROM rooms WHERE id = :id")
    suspend fun deleteRoom(id: String)

    // Circuits
    @Query("SELECT * FROM circuits WHERE project_id = :projectId ORDER BY code ASC")
    fun observeCircuits(projectId: String): Flow<List<CircuitEntity>>

    @Query("SELECT * FROM circuits")
    suspend fun getAllCircuitsOnce(): List<CircuitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCircuit(circuit: CircuitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCircuits(circuits: List<CircuitEntity>)

    @Query("DELETE FROM circuits WHERE id = :id")
    suspend fun deleteCircuit(id: String)

    // Points
    @Query("SELECT * FROM electrical_points WHERE project_id = :projectId ORDER BY name ASC")
    fun observePoints(projectId: String): Flow<List<ElectricalPointEntity>>

    @Query("SELECT * FROM electrical_points")
    suspend fun getAllPointsOnce(): List<ElectricalPointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPoint(point: ElectricalPointEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPoints(points: List<ElectricalPointEntity>)

    @Query("DELETE FROM electrical_points WHERE id = :id")
    suspend fun deletePoint(id: String)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_devices WHERE project_id = :projectId ORDER BY category ASC, name ASC")
    fun observeDevices(projectId: String): Flow<List<AutomationDeviceEntity>>

    @Query("SELECT * FROM automation_devices")
    suspend fun getAllDevicesOnce(): List<AutomationDeviceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: AutomationDeviceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevices(devices: List<AutomationDeviceEntity>)

    @Query("DELETE FROM automation_devices WHERE id = :id")
    suspend fun deleteDevice(id: String)

    @Query("SELECT * FROM automation_rules WHERE project_id = :projectId ORDER BY name ASC")
    fun observeRules(projectId: String): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules")
    suspend fun getAllRulesOnce(): List<AutomationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AutomationRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<AutomationRuleEntity>)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteRule(id: String)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE project_id = :projectId ORDER BY created_at DESC")
    fun observeDocuments(projectId: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents")
    suspend fun getAllDocumentsOnce(): List<DocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(doc: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocuments(docs: List<DocumentEntity>)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocument(id: String)
}
