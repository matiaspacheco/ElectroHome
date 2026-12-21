package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.automation.AutomationSimulator
import com.example.automation.SimulationContext
import com.example.core.util.DateFormatUtil
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupParseResult
import com.example.data.local.AutomationDeviceEntity
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import com.example.data.repository.CatalogRepository
import com.example.data.repository.ProjectRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ElectroHomeAuditTest {

    private lateinit var db: ElectroHomeDatabase
    private lateinit var projectRepo: ProjectRepository
    private lateinit var catalogRepo: CatalogRepository
    private val backupManager = BackupManager()

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ElectroHomeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        projectRepo = ProjectRepository(db.projectDao(), backupManager)
        catalogRepo = CatalogRepository(db.catalogDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `build config reflects bumped audit version and build number`() {
        assertEquals("1.3.0", BuildConfig.VERSION_NAME)
        assertEquals(8, BuildConfig.VERSION_CODE)
        assertTrue(BuildConfig.BUILD_DATE.isNotBlank())
    }

    @Test
    fun `single project backup exports requested project and all child entities without leaking others`() = runTest {
        val p1 = ProjectEntity(id = "p-keep", name = "Casa A")
        val p2 = ProjectEntity(id = "p-skip", name = "Casa B")
        projectRepo.saveProject(p1)
        projectRepo.saveProject(p2)

        val boards = listOf(
            BoardEntity(id = "b-keep", projectId = "p-keep", name = "TP A", rows = 2, modulesPerRow = 12),
            BoardEntity(id = "b-skip", projectId = "p-skip", name = "TP B", rows = 2, modulesPerRow = 12)
        )
        val placements = listOf(
            BoardPlacementEntity(id = "pl-keep", boardId = "b-keep", componentId = "c1", label = "TM1", family = "TERMOMAGNETICO", rowIndex = 0, startModule = 0, moduleWidth = 2),
            BoardPlacementEntity(id = "pl-skip", boardId = "b-skip", componentId = "c1", label = "TM2", family = "TERMOMAGNETICO", rowIndex = 0, startModule = 0, moduleWidth = 2)
        )
        val connections = listOf(
            BoardConnectionEntity(id = "co-keep", boardId = "b-keep", fromPlacementId = "pl-keep", toPlacementId = "pl-keep", wireType = "FASE"),
            BoardConnectionEntity(id = "co-skip", boardId = "b-skip", fromPlacementId = "pl-skip", toPlacementId = "pl-skip", wireType = "FASE")
        )
        val rooms = listOf(
            RoomEntity(id = "r-keep", projectId = "p-keep", name = "Cocina"),
            RoomEntity(id = "r-skip", projectId = "p-skip", name = "Patio")
        )
        val circuits = listOf(
            CircuitEntity(id = "ci-keep", projectId = "p-keep", code = "C1", name = "TUG Cocina"),
            CircuitEntity(id = "ci-skip", projectId = "p-skip", code = "C2", name = "IUG Patio")
        )
        val points = listOf(
            ElectricalPointEntity(id = "pt-keep", projectId = "p-keep", roomId = "r-keep", circuitId = "ci-keep", name = "Toma"),
            ElectricalPointEntity(id = "pt-skip", projectId = "p-skip", roomId = "r-skip", circuitId = "ci-skip", name = "Aplique")
        )
        val devices = listOf(
            AutomationDeviceEntity(id = "d-keep", projectId = "p-keep", name = "PIR Cocina", protocol = "ZIGBEE"),
            AutomationDeviceEntity(id = "d-skip", projectId = "p-skip", name = "PIR Patio", protocol = "ZIGBEE")
        )
        val rules = listOf(
            AutomationRuleEntity(id = "ru-keep", projectId = "p-keep", name = "Regla A"),
            AutomationRuleEntity(id = "ru-skip", projectId = "p-skip", name = "Regla B")
        )
        val docs = listOf(
            DocumentEntity(id = "dc-keep", projectId = "p-keep", title = "Doc A"),
            DocumentEntity(id = "dc-skip", projectId = "p-skip", title = "Doc B")
        )

        val json = projectRepo.buildSingleProjectBackupJson(
            projectId = "p-keep",
            boards = boards,
            boardPlacements = placements,
            boardConnections = connections,
            rooms = rooms,
            circuits = circuits,
            electricalPoints = points,
            automationDevices = devices,
            automationRules = rules,
            documents = docs
        )
        assertNotNull(json)
        val parsed = backupManager.parseJson(json!!)
        assertTrue(parsed is BackupParseResult.Success)
        val payload = (parsed as BackupParseResult.Success).payload

        assertEquals(listOf("p-keep"), payload.projects.map { it.id })
        assertEquals(listOf("b-keep"), payload.boards.map { it.id })
        assertEquals(listOf("pl-keep"), payload.boardPlacements.map { it.id })
        assertEquals(listOf("co-keep"), payload.boardConnections.map { it.id })
        assertEquals(listOf("r-keep"), payload.rooms.map { it.id })
        assertEquals(listOf("ci-keep"), payload.circuits.map { it.id })
        assertEquals(listOf("pt-keep"), payload.electricalPoints.map { it.id })
        assertEquals(listOf("d-keep"), payload.automationDevices.map { it.id })
        assertEquals(listOf("ru-keep"), payload.automationRules.map { it.id })
        assertEquals(listOf("dc-keep"), payload.documents.map { it.id })
    }

    @Test
    fun `automation simulation results expose unique stable ruleId keys`() {
        val rules = listOf(
            AutomationRuleEntity(id = "rule-1", projectId = "p1", name = "Escena noche", triggerType = "MOVIMIENTO", enabled = true),
            AutomationRuleEntity(id = "rule-2", projectId = "p1", name = "Escena noche", triggerType = "MOVIMIENTO", enabled = true)
        )
        val results = AutomationSimulator.simulateAll(rules, SimulationContext(isNight = true, motionDetected = true))
        assertEquals(2, results.size)
        assertEquals(setOf("rule-1", "rule-2"), results.map { it.ruleId }.toSet())
    }

    @Test
    fun `concurrent catalog seeding produces no duplicate entries`() = runTest {
        awaitAll(
            async { catalogRepo.seedIfEmpty() },
            async { catalogRepo.seedIfEmpty() },
            async { catalogRepo.seedIfEmpty() }
        )
        val seeded = catalogRepo.getAllOnce()
        assertTrue(seeded.isNotEmpty())
        assertEquals(seeded.size, seeded.map { it.id }.toSet().size)
    }

    @Test
    fun `thread-local date formatters return valid strings without errors`() {
        val sampleMillis = 1_766_188_800_000L
        assertTrue(DateFormatUtil.formatDateTime(sampleMillis).isNotBlank())
        assertTrue(DateFormatUtil.formatShortDate(sampleMillis).isNotBlank())
        assertTrue(DateFormatUtil.formatFileTimestamp(sampleMillis).matches(Regex("\\d{8}_\\d{4}")))
    }

    @Test
    fun `database migration chain from v1 to v6 is registered`() {
        assertEquals(1, ElectroHomeDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, ElectroHomeDatabase.MIGRATION_1_2.endVersion)
        assertEquals(2, ElectroHomeDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, ElectroHomeDatabase.MIGRATION_2_3.endVersion)
        assertEquals(3, ElectroHomeDatabase.MIGRATION_3_4.startVersion)
        assertEquals(4, ElectroHomeDatabase.MIGRATION_3_4.endVersion)
        assertEquals(4, ElectroHomeDatabase.MIGRATION_4_5.startVersion)
        assertEquals(5, ElectroHomeDatabase.MIGRATION_4_5.endVersion)
        assertEquals(5, ElectroHomeDatabase.MIGRATION_5_6.startVersion)
        assertEquals(6, ElectroHomeDatabase.MIGRATION_5_6.endVersion)
        assertEquals(6, db.openHelper.readableDatabase.version)
    }
}
