package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupParseResult
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CatalogComponentEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.repository.BoardRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.ComponentFamily
import com.example.domain.model.WireType
import com.example.engineering.BoardGeometryValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class ElectroHomeStage23Test {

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
    fun `catalog seeds generic items and botineras alias matches borneras`() = runTest {
        catalogRepo.seedIfEmpty()
        val items = catalogRepo.getAllOnce()
        assertTrue(items.size >= 15)
        assertTrue(items.all { it.isGeneric })

        val botinerasMatches = items.filter { it.searchAliases.contains("botineras") }
        assertTrue("Expected botineras alias on bornera items", botinerasMatches.isNotEmpty())
        assertTrue(botinerasMatches.all { it.family == ComponentFamily.BORNERA.name })

        // Custom alias update & custom component save
        catalogRepo.updateAliasesForFamily(ComponentFamily.BORNERA.name, "bornera,botineras,regleta")
        val updated = catalogRepo.getAllOnce().first { it.family == ComponentFamily.BORNERA.name }
        assertTrue(updated.searchAliases.contains("regleta"))

        val custom = catalogRepo.saveComponent(
            CatalogComponentEntity(
                id = "cust-1",
                family = ComponentFamily.TERMOMAGNETICO.name,
                name = "TM Custom 20A",
                dinModules = 2,
                isGeneric = false,
                isCustom = true
            )
        )
        assertEquals("TM Custom 20A", custom.name)
        assertFalse(custom.isGeneric)
    }

    @Test
    fun `board geometry validator detects overlaps out of bounds and free slots`() {
        val board = BoardEntity(
            id = "b1",
            projectId = "p1",
            name = "TP",
            rows = 2,
            modulesPerRow = 6
        )
        val p1 = BoardPlacementEntity(
            id = "pl1", boardId = "b1", componentId = "c1", label = "TM1",
            family = "TERMOMAGNETICO", rowIndex = 0, startModule = 0, moduleWidth = 2
        )
        val p2 = BoardPlacementEntity(
            id = "pl2", boardId = "b1", componentId = "c2", label = "ID1",
            family = "DIFERENCIAL", rowIndex = 0, startModule = 2, moduleWidth = 2
        )
        val valid = BoardGeometryValidator.validate(board, listOf(p1, p2))
        assertFalse(valid.hasCriticalErrors)
        assertEquals(4, valid.totalUsed)
        assertEquals(8, valid.totalFree)

        val nextSlot = BoardGeometryValidator.findFirstFreeSlot(board, listOf(p1, p2), 2)
        assertEquals(0 to 4, nextSlot)

        // Overlap detection
        val overlap = p2.copy(id = "pl3", startModule = 1)
        val withOverlap = BoardGeometryValidator.validate(board, listOf(p1, overlap))
        assertTrue(withOverlap.hasCriticalErrors)
        assertTrue(overlap.id in withOverlap.overlappingIds)

        // Out of bounds detection
        val oob = p2.copy(id = "pl4", startModule = 5, moduleWidth = 2)
        val withOob = BoardGeometryValidator.validate(board, listOf(oob))
        assertTrue(withOob.hasCriticalErrors)
        assertTrue(oob.id in withOob.outOfBoundsIds)

        // Row full for 3M component if row has 2+2 and row 1 has 4
        val r1 = p1.copy(id = "r1", rowIndex = 1, startModule = 0, moduleWidth = 4)
        assertNull(BoardGeometryValidator.findFirstFreeSlot(board, listOf(p1, p2, r1), 3))

        // Align left packs gaps
        val gapped = listOf(
            p1.copy(startModule = 3),
            p2.copy(startModule = 0)
        )
        val aligned = BoardGeometryValidator.alignRowLeft(board, gapped, 0)
        assertEquals(0, aligned.first { it.id == "pl2" }.startModule)
        assertEquals(2, aligned.first { it.id == "pl1" }.startModule)
    }

    @Test
    fun `board connections persist and cascade delete properly`() = runTest {
        projectRepo.saveProject(ProjectEntity(id = "p-board", name = "Casa Board"))
        boardRepo.saveBoard(BoardEntity(id = "b-1", projectId = "p-board", name = "Tablero Principal", rows = 2, modulesPerRow = 12))
        val p1 = BoardPlacementEntity(id = "a", boardId = "b-1", componentId = "c1", label = "TM1", family = "TERMOMAGNETICO", rowIndex = 0, startModule = 0, moduleWidth = 2)
        val p2 = BoardPlacementEntity(id = "b", boardId = "b-1", componentId = "c2", label = "ID1", family = "DIFERENCIAL", rowIndex = 0, startModule = 2, moduleWidth = 2)
        boardRepo.upsertPlacement(p1)
        boardRepo.upsertPlacement(p2)
        boardRepo.upsertConnection(
            BoardConnectionEntity(
                id = "conn-1", boardId = "b-1", fromPlacementId = "a", toPlacementId = "b",
                wireType = WireType.FASE.name, sectionMm2 = "4 mm²"
            )
        )

        assertEquals(1, boardRepo.observeConnections("b-1").first().size)

        // Delete placement cascades connection
        boardRepo.deletePlacement("a")
        assertTrue(boardRepo.observeConnections("b-1").first().isEmpty())
    }

    @Test
    fun `backup v2 exports and restores catalog and boards with backward v1 compatibility`() = runTest {
        projectRepo.saveProject(ProjectEntity(id = "pb", name = "Obra Backup"))
        catalogRepo.seedIfEmpty()
        boardRepo.saveBoard(BoardEntity(id = "bb", projectId = "pb", name = "TP Backup", rows = 2, modulesPerRow = 12))
        boardRepo.upsertPlacement(
            BoardPlacementEntity(id = "pb1", boardId = "bb", componentId = "c1", label = "IG", family = "TERMOMAGNETICO", rowIndex = 0, startModule = 0, moduleWidth = 2)
        )

        val json = projectRepo.buildFullBackupJson(
            preferences = emptyList(),
            catalogComponents = catalogRepo.getAllOnce(),
            boards = boardRepo.getAllBoardsOnce(),
            boardPlacements = boardRepo.getAllPlacementsOnce(),
            boardConnections = boardRepo.getAllConnectionsOnce()
        )
        val parsed = backupManager.parseJson(json)
        assertTrue(parsed is BackupParseResult.Success)
        val payload = (parsed as BackupParseResult.Success).payload
        assertEquals(6, payload.schemaVersion)
        assertEquals(1, payload.boards.size)
        assertEquals(1, payload.boardPlacements.size)
        assertTrue(payload.catalogComponents.isNotEmpty())

        // Verify v1 backup payload parses cleanly
        val v1Json = """
            {"format":"ELECTROHOME_BACKUP","schemaVersion":1,"appVersion":"0.1.0","exportedAt":123,"projects":[{"id":"v1p","name":"Proyecto V1"}]}
        """.trimIndent()
        val parsedV1 = backupManager.parseJson(v1Json)
        assertTrue(parsedV1 is BackupParseResult.Success)
        assertNotNull((parsedV1 as BackupParseResult.Success).payload.projects.firstOrNull())
    }
}
