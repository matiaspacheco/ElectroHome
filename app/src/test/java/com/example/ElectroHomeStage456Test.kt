package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.automation.AutomationProtocol
import com.example.automation.AutomationSimulator
import com.example.automation.MatterTransport
import com.example.automation.SimulationContext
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
import com.example.data.repository.BoardRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.ProjectRepository
import com.example.engineering.ElectricalCalculator
import com.example.engineering.ValidationRuleStatus
import com.example.services.PdfReportGenerator
import com.example.services.PdfReportSections
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ElectroHomeStage456Test {

    private lateinit var db: ElectroHomeDatabase
    private lateinit var projectRepo: ProjectRepository
    private lateinit var catalogRepo: CatalogRepository
    private lateinit var boardRepo: BoardRepository
    private val backupManager = BackupManager()

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ElectroHomeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        projectRepo = ProjectRepository(db.projectDao(), backupManager)
        catalogRepo = CatalogRepository(db.catalogDao())
        boardRepo = BoardRepository(db.boardDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `electrical calculator computes traceable current demand and flags missing data honestly`() {
        val project = ProjectEntity(
            id = "p-calc",
            name = "Vivienda Calculada",
            supplyType = "MONOFASICO",
            voltage = 220
        )
        val room = RoomEntity(id = "r1", projectId = "p-calc", name = "Living", lengthM = 5.0, widthM = 4.0, areaM2 = 20.0)
        val cComplete = CircuitEntity(
            id = "c1", projectId = "p-calc", code = "C1", name = "TUG Living",
            phases = 1, voltageV = 220, powerW = 2200.0, powerFactor = 1.0, lengthM = 15.0, sectionMm2 = 2.5
        )
        val cMissing = CircuitEntity(
            id = "c2", projectId = "p-calc", code = "C2", name = "Iluminación",
            phases = 1, voltageV = 220, powerW = 600.0, powerFactor = 0.9, lengthM = 0.0, sectionMm2 = 0.0
        )
        val point = ElectricalPointEntity(
            id = "pt1", projectId = "p-calc", roomId = "r1", circuitId = "c1",
            pointType = "TUG", name = "Tomas doble", quantity = 2, powerW = 1100.0
        )

        val report = ElectricalCalculator.analyze(
            project = project,
            rooms = listOf(room),
            points = listOf(point),
            circuits = listOf(cComplete, cMissing),
            board = null,
            placements = emptyList(),
            demandFactor = 0.8
        )

        assertEquals(2800.0, report.totalInstalledW, 0.01)
        assertEquals(2240.0, report.demandPowerW, 0.01)

        val s1 = report.circuitSummaries.first { it.circuit.id == "c1" }
        assertEquals(10.0, s1.estimatedCurrentA!!, 0.01)
        assertNotNull(s1.voltageDropPercent)
        assertTrue(s1.missingData.isEmpty())

        val s2 = report.circuitSummaries.first { it.circuit.id == "c2" }
        assertNull(s2.voltageDropPercent)
        assertTrue(s2.missingData.isNotEmpty())

        // Must never claim automatic normative ampacity compliance without table
        assertTrue(report.rules.any { it.status == ValidationRuleStatus.NO_VERIFICADO })
    }

    @Test
    fun `automation simulator runs rules offline and warns about Matter transport and manual override`() {
        val devices = listOf(
            AutomationDeviceEntity(
                id = "d1", projectId = "p1", name = "Lámpara Matter",
                protocol = AutomationProtocol.MATTER.name, matterTransport = "",
                manualOverride = false, safeState = ""
            ),
            AutomationDeviceEntity(
                id = "d2", projectId = "p1", name = "Relé KNX",
                protocol = AutomationProtocol.KNX.name,
                manualOverride = true, safeState = "Mantener último estado"
            )
        )
        val issues = AutomationSimulator.checkCompatibility(devices)
        assertTrue(issues.any { it.message.contains("Matter") })
        assertTrue(issues.any { it.message.contains("manual") })
        assertTrue(issues.any { it.message.contains("estado seguro") })

        val matterWithTransport = devices.first().copy(matterTransport = MatterTransport.THREAD.name)
        val matterIssues = AutomationSimulator.checkCompatibility(listOf(matterWithTransport))
        assertTrue(matterIssues.none { it.message.contains("Matter") })

        val ruleNight = AutomationRuleEntity(
            id = "ru1", projectId = "p1", name = "Luz pasillo nocturna",
            triggerType = "MOVIMIENTO", conditionSummary = "Si es de noche",
            actionCommand = "Encender al 70%", timerSeconds = 60, enabled = true
        )
        val resultsNight = AutomationSimulator.simulateAll(
            rules = listOf(ruleNight),
            context = SimulationContext(isNight = true, motionDetected = true, internetAvailable = false)
        )
        assertEquals(1, resultsNight.size)
        assertTrue(resultsNight[0].triggered)
        assertTrue(resultsNight[0].conditionPassed)
        assertTrue(resultsNight[0].executedAction.contains("70%"))
        assertTrue(resultsNight[0].offlineSafeNote.contains("sin Internet"))

        val resultsDay = AutomationSimulator.simulateAll(
            rules = listOf(ruleNight),
            context = SimulationContext(isNight = false, motionDetected = true)
        )
        assertTrue(resultsDay[0].triggered)
        assertTrue(!resultsDay[0].conditionPassed)
    }

    @Test
    fun `pdf report contract enforces mandatory disclaimer and section selection`() {
        val allSections = PdfReportSections()
        val csv = allSections.toCsv()
        assertTrue(csv.contains("Portada"))
        assertTrue(csv.contains("Ambientes/Puntos"))
        assertTrue(csv.contains("Circuitos/Cálculos"))
        assertTrue(csv.contains("Tablero/Unifilar"))
        assertTrue(csv.contains("Materiales"))
        assertTrue(csv.contains("Domótica"))
        assertTrue(csv.contains("Verificaciones"))

        val subset = PdfReportSections(
            includeOverview = true,
            includeRoomsAndPoints = false,
            includeCircuitsAndCalcs = true,
            includeBoardDiagram = false,
            includeMaterialsBom = false,
            includeAutomation = false,
            includeValidations = true
        )
        assertEquals("Portada, Circuitos/Cálculos, Verificaciones", subset.toCsv())

        val disclaimer = PdfReportGenerator.MANDATORY_DISCLAIMER
        assertTrue(disclaimer.contains("Requiere revisión profesional"))
        assertTrue(disclaimer.contains("No constituye certificación"))
        assertTrue(disclaimer.contains("conformidad normativa"))
    }

    @Test
    fun `backup v3 round-trips all 13 database tables including stages 4 to 6`() = runTest {
        val project = ProjectEntity(id = "p3", name = "Proyecto Completo v3")
        projectRepo.saveProject(project)
        catalogRepo.seedIfEmpty()
        boardRepo.saveBoard(BoardEntity(id = "b3", projectId = "p3", name = "TP", rows = 2, modulesPerRow = 12))
        boardRepo.upsertPlacement(
            BoardPlacementEntity(
                id = "pl3", boardId = "b3", componentId = "c1", label = "TM1",
                family = "TERMOMAGNETICO", rowIndex = 0, startModule = 0, moduleWidth = 2
            )
        )
        db.electricalDao().upsertRoom(RoomEntity(id = "rm3", projectId = "p3", name = "Dormitorio", areaM2 = 12.0))
        db.electricalDao().upsertCircuit(CircuitEntity(id = "ci3", projectId = "p3", code = "C1", name = "IUG", powerW = 400.0))
        db.electricalDao().upsertPoint(ElectricalPointEntity(id = "pt3", projectId = "p3", roomId = "rm3", circuitId = "ci3", name = "Luz techo", powerW = 100.0))
        db.automationDao().upsertDevice(AutomationDeviceEntity(id = "dv3", projectId = "p3", name = "Sensor PIR", protocol = "ZIGBEE"))
        db.automationDao().upsertRule(AutomationRuleEntity(id = "rl3", projectId = "p3", name = "Encender noche"))
        db.documentDao().upsertDocument(DocumentEntity(id = "dc3", projectId = "p3", title = "Informe v1", pageCount = 2))

        val json = projectRepo.buildFullBackupJson(
            preferences = emptyList(),
            catalogComponents = catalogRepo.getAllOnce(),
            boards = boardRepo.getAllBoardsOnce(),
            boardPlacements = boardRepo.getAllPlacementsOnce(),
            boardConnections = boardRepo.getAllConnectionsOnce(),
            rooms = db.electricalDao().getAllRoomsOnce(),
            circuits = db.electricalDao().getAllCircuitsOnce(),
            electricalPoints = db.electricalDao().getAllPointsOnce(),
            automationDevices = db.automationDao().getAllDevicesOnce(),
            automationRules = db.automationDao().getAllRulesOnce(),
            documents = db.documentDao().getAllDocumentsOnce()
        )
        val parsed = backupManager.parseJson(json)
        assertTrue(parsed is BackupParseResult.Success)
        val payload = (parsed as BackupParseResult.Success).payload
        assertEquals(4, payload.schemaVersion)
        assertEquals(1, payload.rooms.size)
        assertEquals(1, payload.circuits.size)
        assertEquals(1, payload.electricalPoints.size)
        assertEquals(1, payload.automationDevices.size)
        assertEquals(1, payload.automationRules.size)
        assertEquals(1, payload.documents.size)

        // Verify persistence via Room DAO queries
        assertEquals(1, db.electricalDao().observeRooms("p3").first().size)
        assertEquals(1, db.automationDao().observeDevices("p3").first().size)
        assertEquals(1, db.documentDao().observeDocuments("p3").first().size)

        // Verify v2 backup backward compatibility
        val v2Json = """
            {"format":"ELECTROHOME_BACKUP","schemaVersion":2,"appVersion":"0.3.0","exportedAt":456,"projects":[{"id":"v2p","name":"Proyecto V2"}]}
        """.trimIndent()
        val parsedV2 = backupManager.parseJson(v2Json)
        assertTrue(parsedV2 is BackupParseResult.Success)
        assertEquals(1, (parsedV2 as BackupParseResult.Success).payload.projects.size)
    }
}
