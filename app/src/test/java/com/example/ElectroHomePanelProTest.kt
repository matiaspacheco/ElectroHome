package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.repository.BoardRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.ComponentFamily
import com.example.domain.model.ComponentVisualGuide
import com.example.domain.model.ConductorEvaluationContext
import com.example.domain.model.ConductorSections
import com.example.domain.model.PanelCatalogCategory
import com.example.domain.model.SectionRecommendationLevel
import com.example.domain.model.TerminalAnchor
import com.example.domain.model.TerminalAnchorCodec
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.WireType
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
class ElectroHomePanelProTest {

    private lateinit var db: ElectroHomeDatabase
    private lateinit var projectRepo: ProjectRepository
    private lateinit var boardRepo: BoardRepository
    private lateinit var catalogRepo: CatalogRepository
    private lateinit var prefsRepo: PreferencesRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ElectroHomeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        projectRepo = ProjectRepository(db.projectDao())
        boardRepo = BoardRepository(db.boardDao())
        catalogRepo = CatalogRepository(db.catalogDao())
        prefsRepo = PreferencesRepository(db.preferenceDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `conductor sections include all 14 presets and validate custom values`() {
        val labels = ConductorSections.PRESET_OPTIONS.map { it.label }
        val expected = listOf(
            "0,75 mm²", "1,0 mm²", "1,5 mm²", "2,5 mm²", "4 mm²", "6 mm²", "10 mm²",
            "16 mm²", "25 mm²", "35 mm²", "50 mm²", "70 mm²", "95 mm²", "120 mm²"
        )
        assertEquals(expected, labels)

        assertEquals(185.0, ConductorSections.parseSectionMm2("185")!!, 0.001)
        assertEquals(1.25, ConductorSections.parseSectionMm2("1,25 mm²")!!, 0.001)
        assertEquals("1,25 mm²", ConductorSections.formatSectionMm2(1.25))
        assertNull(ConductorSections.parseSectionMm2("0"))
        assertNull(ConductorSections.parseSectionMm2("-4"))
        assertNull(ConductorSections.parseSectionMm2("abc"))
    }

    @Test
    fun `conductor recommendations depend on context and never claim universal safety`() {
        val emptyCtx = ConductorEvaluationContext()
        val evalEmpty = ConductorSections.evaluate("2,5 mm²", emptyCtx)
        assertEquals(SectionRecommendationLevel.VERIFICAR, evalEmpty.level)
        assertTrue(evalEmpty.explanation.contains(ConductorSections.PENDING_VERIFICATION_MSG))
        assertTrue(evalEmpty.missingData.isNotEmpty())

        // High voltage drop circuit triggers honest warning
        val longCircuit = CircuitEntity(
            id = "c1", projectId = "p1", code = "C1", name = "Bomba lejana",
            circuitType = "TUE", phases = 1, voltageV = 220, powerW = 3500.0,
            powerFactor = 0.9, lengthM = 60.0, conductorType = "Cobre", installMethod = "Embutido"
        )
        val longCtx = ConductorEvaluationContext.fromProjectData(longCircuit, null, null)
        val evalThin = ConductorSections.evaluate("1,5 mm²", longCtx)
        assertEquals(SectionRecommendationLevel.ADVERTENCIA, evalThin.level)
        assertTrue(evalThin.explanation.contains("ΔV") || evalThin.explanation.contains("Caída de tensión"))

        // Low voltage drop still reminds that official ampacity table is absent
        val evalThick = ConductorSections.evaluate("16 mm²", longCtx)
        assertEquals(SectionRecommendationLevel.ORIENTATIVA, evalThick.level)
        assertTrue(evalThick.explanation.contains("No implica conformidad normativa automática"))
    }

    @Test
    fun `independent terminal anchor moves only one point and clamps normalized coordinates`() {
        val defaults = TerminalAnchorDefaults.forFamily("TERMOMAGNETICO", poles = 2, moduleWidth = 2)
        assertEquals(4, defaults.size)

        val targetId = defaults[0].id
        val updated = TerminalAnchorDefaults.updateSingleTerminal(defaults, targetId, 0.12f, 1.50f)
        assertEquals(0.12f, updated[0].normX, 0.001f)
        assertEquals(TerminalAnchor.MAX_NORM, updated[0].normY, 0.001f)

        // Points 2, 3, 4 must remain completely identical
        for (i in 1 until defaults.size) {
            assertEquals(defaults[i], updated[i])
        }

        // Codec round-trip preserves escaping and coordinates
        val special = listOf(
            TerminalAnchor("t|1", "Borne; A|B", "ENTRADA", 0.25f, 0.10f),
            TerminalAnchor("t2", "Salida N", "NEUTRO", 0.75f, 0.90f)
        )
        val decoded = TerminalAnchorCodec.decode(TerminalAnchorCodec.encode(special))
        assertEquals(special.size, decoded.size)
        assertEquals("Borne; A|B", decoded[0].name)
        assertEquals(0.25f, decoded[0].normX, 0.001f)
        assertEquals(0.90f, decoded[1].normY, 0.001f)
    }

    @Test
    fun `terminal anchor updates and per-connection section edits persist without affecting siblings`() = runTest {
        projectRepo.saveProject(ProjectEntity(id = "p-pro", name = "Tablero Pro"))
        boardRepo.saveBoard(BoardEntity(id = "b-pro", projectId = "p-pro", name = "TP", rows = 2, modulesPerRow = 12))

        val baseAnchors = TerminalAnchorDefaults.forFamily("DIFERENCIAL", poles = 2, moduleWidth = 2)
        val p1 = BoardPlacementEntity(
            id = "pl-1", boardId = "b-pro", componentId = "gen_id_2p_40_30",
            label = "ID1", family = "DIFERENCIAL", rowIndex = 0, startModule = 0, moduleWidth = 2,
            terminalsJson = TerminalAnchorCodec.encode(baseAnchors)
        )
        val p2 = BoardPlacementEntity(
            id = "pl-2", boardId = "b-pro", componentId = "gen_tm_2p_16c",
            label = "TM1", family = "TERMOMAGNETICO", rowIndex = 0, startModule = 2, moduleWidth = 2
        )
        boardRepo.upsertPlacement(p1)
        boardRepo.upsertPlacement(p2)

        val c1 = BoardConnectionEntity(
            id = "conn-1", boardId = "b-pro", fromPlacementId = "pl-1", toPlacementId = "pl-2",
            wireType = WireType.FASE.name, sectionMm2 = "4 mm²",
            terminalFrom = "Salida L", terminalTo = "Entrada L",
            fromTerminalId = "out_1", toTerminalId = "in_1", circuitCode = "C1"
        )
        val c2 = BoardConnectionEntity(
            id = "conn-2", boardId = "b-pro", fromPlacementId = "pl-1", toPlacementId = "pl-2",
            wireType = WireType.NEUTRO.name, sectionMm2 = "2,5 mm²",
            terminalFrom = "Salida N", terminalTo = "Entrada N",
            fromTerminalId = "", toTerminalId = "", circuitCode = "C2" // legacy empty terminalId
        )
        boardRepo.upsertConnection(c1)
        boardRepo.upsertConnection(c2)

        // Move ONLY one anchor on pl-1 — must NOT cascade delete c1/c2 or touch pl-1 bounds
        val movedAnchors = TerminalAnchorDefaults.updateSingleTerminal(baseAnchors, "out_1", 0.33f, 0.88f)
        boardRepo.updatePlacementTerminals("b-pro", "pl-1", TerminalAnchorCodec.encode(movedAnchors))

        val reloadedP1 = boardRepo.getPlacementsOnce("b-pro").first { it.id == "pl-1" }
        assertEquals(0, reloadedP1.rowIndex)
        assertEquals(0, reloadedP1.startModule)
        val reloadedAnchor = TerminalAnchorDefaults.resolveAnchor(reloadedP1, "out_1", "Salida L", isOrigin = true)
        assertEquals(0.33f, reloadedAnchor.normX, 0.001f)
        assertEquals(0.88f, reloadedAnchor.normY, 0.001f)

        // Edit ONLY conn-1 section — conn-2 must remain untouched
        boardRepo.updateConnection(c1.copy(sectionMm2 = "6 mm²"))
        val allConns = boardRepo.getConnectionsOnce("b-pro").associateBy { it.id }
        assertEquals(2, allConns.size)
        assertEquals("6 mm²", allConns["conn-1"]?.sectionMm2)
        assertEquals("2,5 mm²", allConns["conn-2"]?.sectionMm2)

        // Legacy empty terminalId resolves cleanly
        val legacyResolved = TerminalAnchorDefaults.resolveAnchor(reloadedP1, "", "Salida N", isOrigin = true)
        assertNotNull(legacyResolved.id)

        // Resetting single terminal resets ONLY out_1
        val singleReset = TerminalAnchorDefaults.resetSingleTerminal(reloadedP1, "out_1")
        assertEquals(baseAnchors.first { it.id == "out_1" }.normX, singleReset.first { it.id == "out_1" }.normX, 0.001f)
    }

    @Test
    fun `visual catalog covers 8 categories, new fusible and medidor items, and beginner guides`() = runTest {
        catalogRepo.seedIfEmpty()
        val items = catalogRepo.getAllOnce()
        assertTrue(items.any { it.family == ComponentFamily.FUSIBLE.name })
        assertTrue(items.any { it.family == ComponentFamily.MEDIDOR.name })

        // Exact 8 categories (+ TODAS)
        assertEquals(9, PanelCatalogCategory.entries.size)
        assertEquals(PanelCatalogCategory.PROTECCIONES, PanelCatalogCategory.forItem(items.first { it.family == "FUSIBLE" }))
        assertEquals(PanelCatalogCategory.MEDICION, PanelCatalogCategory.forItem(items.first { it.family == "MEDIDOR" }))

        // Every family has beginner-friendly explanation
        ComponentFamily.entries.forEach { fam ->
            val guide = ComponentVisualGuide.guideFor(fam.name)
            assertTrue(guide.shortDescription.isNotBlank())
            assertTrue(guide.whatIsItFor.isNotBlank())
            assertTrue(guide.connectionSummary.isNotBlank())
        }
    }

    @Test
    fun `showConnectionPoints preference persists across reads`() = runTest {
        assertTrue(prefsRepo.preferencesFlow.first().showConnectionPoints)
        prefsRepo.setShowConnectionPoints(false)
        assertFalse(prefsRepo.preferencesFlow.first().showConnectionPoints)
        prefsRepo.setShowConnectionPoints(true)
        assertTrue(prefsRepo.preferencesFlow.first().showConnectionPoints)
    }

    @Test
    fun `migration 3 to 4 adds terminal and circuit columns without losing existing rows`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null) // in-memory SQLite
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE `board_placements` (`id` TEXT NOT NULL PRIMARY KEY, `board_id` TEXT NOT NULL, `label` TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE `board_connections` (`id` TEXT NOT NULL PRIMARY KEY, `board_id` TEXT NOT NULL, `section_mm2` TEXT NOT NULL)")
                        db.execSQL("INSERT INTO `board_placements` VALUES ('p1', 'b1', 'TM1')")
                        db.execSQL("INSERT INTO `board_connections` VALUES ('c1', 'b1', '2,5 mm²')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        ElectroHomeDatabase.MIGRATION_3_4.migrate(rawDb)

        rawDb.query("SELECT id, label, terminals_json FROM board_placements").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("p1", c.getString(0))
            assertEquals("TM1", c.getString(1))
            assertEquals("", c.getString(2))
        }
        rawDb.query("SELECT id, section_mm2, from_terminal_id, to_terminal_id, circuit_code FROM board_connections").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("c1", c.getString(0))
            assertEquals("2,5 mm²", c.getString(1))
            assertEquals("", c.getString(2))
            assertEquals("", c.getString(3))
            assertEquals("", c.getString(4))
        }
        helper.close()
    }
}
