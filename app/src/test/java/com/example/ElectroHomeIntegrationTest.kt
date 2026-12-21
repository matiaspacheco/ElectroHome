package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupParseResult
import com.example.data.local.BoardCircuitLinkEntity
import com.example.data.local.BoardConnectionEntity
import com.example.data.local.BoardEntity
import com.example.data.local.BoardPlacementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ConduitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import com.example.data.repository.ProjectRepository
import com.example.domain.model.CompatibilitySeverity
import com.example.domain.model.ConduitType
import com.example.domain.model.EarthingScheme
import com.example.domain.model.ElectricalTerminalCompatibility
import com.example.domain.model.PanelIntegrationValidator
import com.example.domain.model.PanelZone
import com.example.domain.model.TerminalAnchor
import com.example.domain.model.TerminalAnchorCodec
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.TerminalDirection
import com.example.domain.model.WireType
import com.example.domain.model.calculateConduitOccupancy
import com.example.engineering.ValidationRuleStatus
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
import java.io.File

/**
 * 6 pruebas funcionales obligatorias para la integración v1.2.0 (Build 7 / Room v5 / Backup v5).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ElectroHomeIntegrationTest {

    private lateinit var context: Context
    private lateinit var db: ElectroHomeDatabase
    private lateinit var projectRepo: ProjectRepository
    private val backupManager = BackupManager()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ElectroHomeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        projectRepo = ProjectRepository(db.projectDao(), backupManager)
    }

    @After
    fun teardown() {
        db.close()
    }

    /**
     * Prueba 1: Crear proyecto + ambiente + puntos + circuito en Room y comprobar que
     * el circuito queda observable para mostrarse en "CIRCUITOS DEL PROYECTO".
     */
    @Test
    fun `prueba 1 proyecto ambiente puntos y circuito quedan disponibles en flujo reactivo`() = runTest {
        val project = ProjectEntity(id = "p-int-1", name = "Vivienda Integrada", voltage = 220, supplyType = "MONOFASICO")
        val room = RoomEntity(id = "r-cocina", projectId = project.id, name = "Cocina", areaM2 = 14.0)
        val circuit = CircuitEntity(
            id = "c-tug-1",
            projectId = project.id,
            roomId = room.id,
            code = "C1",
            name = "TUG Cocina",
            circuitType = "TUG",
            powerW = 2200.0,
            sectionMm2 = 2.5
        )
        val point = ElectricalPointEntity(
            id = "pt-1",
            projectId = project.id,
            roomId = room.id,
            circuitId = circuit.id,
            pointType = "TUG",
            name = "Toma mesada",
            quantity = 2,
            powerW = 1100.0
        )

        projectRepo.saveProject(project)
        db.electricalDao().upsertRoom(room)
        db.electricalDao().upsertCircuit(circuit)
        db.electricalDao().upsertPoint(point)

        val observedCircuits = db.electricalDao().observeCircuits(project.id).first()
        val observedRooms = db.electricalDao().observeRooms(project.id).first()
        val observedPoints = db.electricalDao().observePoints(project.id).first()

        assertEquals(1, observedCircuits.size)
        assertEquals("C1", observedCircuits.first().code)
        assertEquals(room.id, observedCircuits.first().roomId)
        assertEquals(1, observedRooms.size)
        assertEquals(1, observedPoints.size)
        assertEquals(circuit.id, observedPoints.first().circuitId)
    }

    /**
     * Prueba 2: Incorporar el mismo circuito dos veces NO duplica el vínculo (índice único
     * board_id, circuit_id); asignar protección, barra N, barra PE, conexiones L/N/PE y canalización
     * externa mantiene coherencia en PanelIntegrationValidator.
     */
    @Test
    fun `prueba 2 incorporar circuito es idempotente y vincula proteccion barras N PE y canalizacion`() = runTest {
        val project = ProjectEntity(id = "p-int-2", name = "Casa Coherente")
        val room = RoomEntity(id = "r-living", projectId = project.id, name = "Living", areaM2 = 22.0)
        val circuit = CircuitEntity(
            id = "c-iug-1",
            projectId = project.id,
            roomId = room.id,
            code = "C1",
            name = "IUG Living",
            powerW = 800.0,
            sectionMm2 = 1.5
        )
        val board = BoardEntity(id = "b-int-2", projectId = project.id, name = "TP", rows = 2, modulesPerRow = 12)
        val tm = BoardPlacementEntity(
            id = "pl-tm1", boardId = board.id, componentId = "gen_tm", label = "TM C1",
            family = "TERMOMAGNETICO", zoneId = PanelZone.PROTECCIONES_CIRCUITO.name,
            circuitId = circuit.id, rowIndex = 1, startModule = 0, moduleWidth = 2, poles = 2
        )
        val barN = BoardPlacementEntity(
            id = "pl-n", boardId = board.id, componentId = "gen_barra_neutro_n", label = "Barra Neutro (N)",
            family = "BARRA", zoneId = PanelZone.DIST_NEUTRO.name,
            rowIndex = 1, startModule = 4, moduleWidth = 3, poles = 1, terminalCapacity = 6
        )
        val barPe = BoardPlacementEntity(
            id = "pl-pe", boardId = board.id, componentId = "gen_barra_pe", label = "Barra Tierra (PE)",
            family = "BARRA", zoneId = PanelZone.DIST_PE.name,
            rowIndex = 1, startModule = 8, moduleWidth = 3, poles = 1, terminalCapacity = 6
        )
        val conduit = ConduitEntity(
            id = "cond-1", projectId = project.id, circuitId = circuit.id,
            conduitType = ConduitType.CANERIA.name, name = "Cañería TP -> Living",
            innerAreaMm2 = 200.0, lengthM = 12.0, conductorCount = 3, conductorOuterAreaMm2 = 12.0,
            originRoomId = room.id, destRoomId = room.id
        )

        projectRepo.saveProject(project)
        db.electricalDao().upsertRoom(room)
        db.electricalDao().upsertCircuit(circuit)
        db.boardDao().upsertBoard(board)
        db.boardDao().upsertPlacement(tm)
        db.boardDao().upsertPlacement(barN)
        db.boardDao().upsertPlacement(barPe)
        db.conduitDao().upsertConduit(conduit)

        val exitOut = BoardPlacementEntity(
            id = "pl-sal-c1", boardId = board.id, componentId = "gen_salida_circuito", label = "SAL C1",
            family = "SALIDA_CIRCUITO", zoneId = PanelZone.SALIDAS_CANALIZACION.name,
            circuitId = circuit.id, rowIndex = 1, startModule = 2, moduleWidth = 2, poles = 3
        )
        db.boardDao().upsertPlacement(exitOut)

        val linkFirst = BoardCircuitLinkEntity(
            id = "lnk-1", boardId = board.id, circuitId = circuit.id,
            protectionPlacementId = tm.id, neutralPlacementId = barN.id, pePlacementId = barPe.id,
            outputPlacementId = exitOut.id,
            outputConduitId = conduit.id, outputTerminalLabel = "Borne Salida C1",
            phaseSectionMm2 = "1,5 mm²", neutralSectionMm2 = "1,5 mm²", peSectionMm2 = "1,5 mm²"
        )
        val linkDuplicate = linkFirst.copy(id = "lnk-2-dup")

        val rowId1 = db.boardCircuitLinkDao().insertLinkIfAbsent(linkFirst)
        val rowId2 = db.boardCircuitLinkDao().insertLinkIfAbsent(linkDuplicate)

        assertTrue("First insert must succeed", rowId1 > 0L)
        assertEquals("Duplicate (board_id, circuit_id) must be ignored", -1L, rowId2)
        val links = db.boardCircuitLinkDao().getLinksByBoardOnce(board.id)
        assertEquals(1, links.size)
        assertEquals("lnk-1", links.first().id)

        val connN = BoardConnectionEntity(
            id = "conn-n", boardId = board.id, circuitId = circuit.id,
            fromPlacementId = tm.id, toPlacementId = barN.id,
            fromTerminalId = "out_2", toTerminalId = "n_1",
            wireType = WireType.NEUTRO.name, sectionMm2 = "1,5 mm²", circuitCode = "C1"
        )
        db.boardDao().upsertConnection(connN)

        val rules = PanelIntegrationValidator.evaluateBoardIntegration(
            board = board,
            placements = listOf(tm, exitOut, barN, barPe),
            connections = listOf(connN),
            circuits = listOf(circuit),
            links = links,
            conduits = listOf(conduit),
            rooms = listOf(room),
            points = emptyList(),
            earthingScheme = EarthingScheme.TN_S
        )

        val int01 = rules.first { it.id == "INT-01" }
        val int02 = rules.first { it.id == "INT-02" }
        val int03 = rules.first { it.id == "INT-03" }
        val int04 = rules.first { it.id == "INT-04" }
        val int05 = rules.first { it.id == "INT-05" }

        assertEquals(ValidationRuleStatus.CONFORME, int01.status)
        assertEquals(ValidationRuleStatus.CONFORME, int02.status)
        assertEquals(ValidationRuleStatus.CONFORME, int03.status)
        assertEquals(ValidationRuleStatus.CONFORME, int04.status)
        assertEquals(ValidationRuleStatus.CONFORME, int05.status)
    }

    /**
     * Prueba 3: Mover un componente y mover UN SOLO punto de conexión (TerminalAnchor)
     * conserva intactos los demás bornes, persiste en Room y actualiza el anclaje resuelto.
     */
    @Test
    fun `prueba 3 mover un terminal anchor solo afecta ese borne y persiste en room`() = runTest {
        projectRepo.saveProject(ProjectEntity(id = "p-int-3", name = "Prueba Bornes"))
        db.boardDao().upsertBoard(BoardEntity(id = "b-int-3", projectId = "p-int-3", name = "TP", rows = 2, modulesPerRow = 12))

        val initialAnchors = TerminalAnchorDefaults.forFamily("TERMOMAGNETICO", poles = 2, moduleWidth = 2)
        assertTrue(initialAnchors.size >= 4)

        val updatedAnchors = TerminalAnchorDefaults.updateSingleTerminal(
            anchors = initialAnchors,
            targetId = "out_1",
            newNormX = 0.37f,
            newNormY = 0.81f
        )

        val moved = updatedAnchors.first { it.id == "out_1" }
        assertEquals(0.37f, moved.normX, 0.001f)
        assertEquals(0.81f, moved.normY, 0.001f)

        // All other anchors must remain completely unchanged.
        initialAnchors.filter { it.id != "out_1" }.forEach { orig ->
            val after = updatedAnchors.first { it.id == orig.id }
            assertEquals(orig.normX, after.normX, 0.0001f)
            assertEquals(orig.normY, after.normY, 0.0001f)
        }

        val placement = BoardPlacementEntity(
            id = "pl-move", boardId = "b-int-3", componentId = "gen_tm", label = "TM Move",
            family = "TERMOMAGNETICO", rowIndex = 1, startModule = 5, moduleWidth = 2, poles = 2,
            terminalsJson = TerminalAnchorCodec.encode(updatedAnchors)
        )
        db.boardDao().upsertPlacement(placement)

        val reloaded = db.boardDao().observePlacements("b-int-3").first().first { it.id == "pl-move" }
        assertEquals(1, reloaded.rowIndex)
        assertEquals(5, reloaded.startModule)

        val resolved = TerminalAnchorDefaults.resolveAnchor(reloaded, "out_1", "Salida L", isOrigin = true)
        assertEquals("out_1", resolved.id)
        assertEquals(0.37f, resolved.normX, 0.001f)
        assertEquals(0.81f, resolved.normY, 0.001f)
    }

    /**
     * Prueba 4: Validación estricta L / N / PE: bloquea unión genérica N↔PE y cruces inválidos;
     * PanelIntegrationValidator marca NO_CONFORME, ADVERTENCIA y NO_VERIFICADO honestamente.
     */
    @Test
    fun `prueba 4 bloquea union N PE y reporta no conforme advertencia y no verificado`() {
        val barN = BoardPlacementEntity(
            id = "pl-n", boardId = "b", componentId = "gen_barra_neutro_n", label = "Barra Neutro (N)",
            family = "BARRA", zoneId = PanelZone.DIST_NEUTRO.name, rowIndex = 1, startModule = 0, moduleWidth = 3
        )
        val barPe = BoardPlacementEntity(
            id = "pl-pe", boardId = "b", componentId = "gen_barra_pe", label = "Barra Tierra (PE)",
            family = "BARRA", zoneId = PanelZone.DIST_PE.name, rowIndex = 1, startModule = 4, moduleWidth = 3
        )
        val tm = BoardPlacementEntity(
            id = "pl-tm", boardId = "b", componentId = "gen_tm", label = "TM1",
            family = "TERMOMAGNETICO", zoneId = PanelZone.PROTECCIONES_CIRCUITO.name, rowIndex = 0, startModule = 0, moduleWidth = 2, poles = 2
        )

        val nAnchor = TerminalAnchor("n_1", "N1", TerminalDirection.NEUTRO.name, 0.2f, 0.5f)
        val peAnchor = TerminalAnchor("pe_1", "PE1", TerminalDirection.TIERRA.name, 0.2f, 0.5f)
        val lAnchor = TerminalAnchor("out_1", "Salida L", TerminalDirection.SALIDA.name, 0.25f, 0.92f)

        assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.NEUTRO, nAnchor, peAnchor, barN, barPe).isBlocked)
        assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.PE, peAnchor, nAnchor, barPe, barN).isBlocked)
        assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.FASE, lAnchor, peAnchor, tm, barPe).isBlocked)
        assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.FASE, lAnchor, nAnchor, tm, barN).isBlocked)
        assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.PE, peAnchor, lAnchor, barPe, tm).isBlocked)
        assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.NEUTRO, nAnchor, peAnchor, barN, barPe).isBlocked)

        val validPhase = ElectricalTerminalCompatibility.validateConnection(
            WireType.FASE,
            lAnchor,
            TerminalAnchor("in_1", "Entrada L", TerminalDirection.ENTRADA.name, 0.25f, 0.08f),
            tm,
            tm
        )
        assertEquals(CompatibilitySeverity.OK, validPhase.severity)

        val badConn = BoardConnectionEntity(
            id = "conn-bad", boardId = "b", fromPlacementId = barN.id, toPlacementId = barPe.id,
            fromTerminalId = "n_1", toTerminalId = "pe_1", wireType = WireType.NEUTRO.name, sectionMm2 = ""
        )
        val incompleteConduit = ConduitEntity(
            id = "cond-empty", projectId = "p", conduitType = ConduitType.CANERIA.name,
            name = "Cañería sin datos", innerAreaMm2 = 0.0, conductorCount = 0, conductorOuterAreaMm2 = 0.0
        )
        assertEquals(ValidationRuleStatus.NO_VERIFICADO, calculateConduitOccupancy(incompleteConduit).status)

        val board = BoardEntity(id = "b", projectId = "p", name = "TP", rows = 2, modulesPerRow = 12)
        val rules = PanelIntegrationValidator.evaluateBoardIntegration(
            board = board,
            placements = listOf(tm, barN, barPe),
            connections = listOf(badConn),
            circuits = emptyList(),
            links = emptyList(),
            conduits = listOf(incompleteConduit),
            rooms = emptyList(),
            points = emptyList()
        )

        assertEquals(ValidationRuleStatus.NO_CONFORME, rules.first { it.id == "INT-01" }.status)
        assertEquals(ValidationRuleStatus.ADVERTENCIA, rules.first { it.id == "INT-04" }.status)
        assertEquals(ValidationRuleStatus.NO_VERIFICADO, rules.first { it.id == "INT-05" }.status)
    }

    /**
     * Prueba 5: Editar un circuito existente (preservando su `id`) NO borra el vínculo al tablero,
     * NO borra conexiones ni las coordenadas personalizadas de bornes (`terminalsJson`).
     */
    @Test
    fun `prueba 5 editar circuito preserva vinculo conexiones y bornes personalizados`() = runTest {
        val project = ProjectEntity(id = "p-int-5", name = "Casa Edicion")
        val room1 = RoomEntity(id = "r1", projectId = project.id, name = "Dormitorio 1")
        val room2 = RoomEntity(id = "r2", projectId = project.id, name = "Estudio")
        val originalCircuit = CircuitEntity(
            id = "c-edit-1", projectId = project.id, roomId = room1.id,
            code = "C2", name = "TUG Dormitorio", powerW = 1500.0
        )
        val board = BoardEntity(id = "b-int-5", projectId = project.id, name = "TP", rows = 2, modulesPerRow = 12)
        val customJson = TerminalAnchorCodec.encode(
            listOf(
                TerminalAnchor("in_1", "Entrada L", TerminalDirection.ENTRADA.name, 0.31f, 0.12f),
                TerminalAnchor("out_1", "Salida L", TerminalDirection.SALIDA.name, 0.69f, 0.88f)
            )
        )
        val tm = BoardPlacementEntity(
            id = "pl-edit", boardId = board.id, componentId = "gen_tm", label = "TM C2",
            family = "TERMOMAGNETICO", circuitId = originalCircuit.id,
            rowIndex = 0, startModule = 0, moduleWidth = 2, terminalsJson = customJson
        )
        val conn = BoardConnectionEntity(
            id = "conn-edit", boardId = board.id, circuitId = originalCircuit.id,
            fromPlacementId = tm.id, toPlacementId = tm.id,
            fromTerminalId = "in_1", toTerminalId = "out_1",
            wireType = WireType.FASE.name, sectionMm2 = "2,5 mm²"
        )
        val link = BoardCircuitLinkEntity(
            id = "lnk-edit", boardId = board.id, circuitId = originalCircuit.id,
            protectionPlacementId = tm.id, phaseSectionMm2 = "2,5 mm²"
        )

        projectRepo.saveProject(project)
        db.electricalDao().upsertRoom(room1)
        db.electricalDao().upsertRoom(room2)
        db.electricalDao().upsertCircuit(originalCircuit)
        db.boardDao().upsertBoard(board)
        db.boardDao().upsertPlacement(tm)
        db.boardDao().upsertConnection(conn)
        db.boardCircuitLinkDao().insertLinkIfAbsent(link)

        // Update circuit preserving its ID (same behavior as edit flow in ElectricalScreen).
        db.electricalDao().upsertCircuit(
            originalCircuit.copy(name = "TUG Estudio Ampliado", powerW = 2400.0, roomId = room2.id)
        )

        val updatedCircuit = db.electricalDao().observeCircuits(project.id).first().single()
        val preservedLink = db.boardCircuitLinkDao().getLinkOnce(board.id, originalCircuit.id)
        val preservedConn = db.boardDao().observeConnections(board.id).first().single()
        val preservedPlacement = db.boardDao().observePlacements(board.id).first().single()

        assertEquals("TUG Estudio Ampliado", updatedCircuit.name)
        assertEquals(2400.0, updatedCircuit.powerW, 0.01)
        assertEquals(room2.id, updatedCircuit.roomId)
        assertNotNull(preservedLink)
        assertEquals(tm.id, preservedLink!!.protectionPlacementId)
        assertEquals("conn-edit", preservedConn.id)
        assertEquals(customJson, preservedPlacement.terminalsJson)
    }

    /**
     * Prueba 6: Migración SQLite no destructiva v4 -> v5 preservando datos existentes,
     * más respaldo Backup v5 round-trip y compatibilidad hacia atrás con respaldos v3 y v4.
     */
    @Test
    fun `prueba 6 migracion v4 a v5 y backup v5 mantienen datos y compatibilidad v3 v4`() = runTest {
        val dbFile = File(context.cacheDir, "migration_v4_v5_test.db")
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        // Minimal v4 schema mirroring ElectroHomeDatabase v4 tables being altered/referenced.
        raw.execSQL(
            """CREATE TABLE `projects` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL)"""
        )
        raw.execSQL(
            """CREATE TABLE `boards` (`id` TEXT NOT NULL PRIMARY KEY, `project_id` TEXT NOT NULL, `name` TEXT NOT NULL)"""
        )
        raw.execSQL(
            """CREATE TABLE `circuits` (
                `id` TEXT NOT NULL PRIMARY KEY, `project_id` TEXT NOT NULL, `code` TEXT NOT NULL,
                `name` TEXT NOT NULL, `circuit_type` TEXT NOT NULL, `phases` INTEGER NOT NULL,
                `voltage_v` INTEGER NOT NULL, `power_w` REAL NOT NULL, `power_factor` REAL NOT NULL,
                `length_m` REAL NOT NULL, `conductor_type` TEXT NOT NULL, `section_mm2` REAL NOT NULL,
                `install_method` TEXT NOT NULL, `protection_label` TEXT NOT NULL, `notes` TEXT NOT NULL
            )"""
        )
        raw.execSQL(
            """CREATE TABLE `board_placements` (
                `id` TEXT NOT NULL PRIMARY KEY, `board_id` TEXT NOT NULL, `component_id` TEXT NOT NULL,
                `label` TEXT NOT NULL, `family` TEXT NOT NULL, `manufacturer` TEXT NOT NULL,
                `model` TEXT NOT NULL, `row_index` INTEGER NOT NULL, `start_module` INTEGER NOT NULL,
                `module_width` INTEGER NOT NULL, `poles` INTEGER NOT NULL, `rated_current_a` REAL NOT NULL,
                `curve_type` TEXT NOT NULL, `differential_ma` INTEGER NOT NULL, `breaking_capacity_ka` REAL NOT NULL,
                `rotation_deg` INTEGER NOT NULL, `is_generic` INTEGER NOT NULL, `notes` TEXT NOT NULL,
                `terminals_json` TEXT NOT NULL DEFAULT ''
            )"""
        )
        raw.execSQL(
            """CREATE TABLE `board_connections` (
                `id` TEXT NOT NULL PRIMARY KEY, `board_id` TEXT NOT NULL,
                `from_placement_id` TEXT NOT NULL, `to_placement_id` TEXT NOT NULL,
                `wire_type` TEXT NOT NULL, `section_mm2` TEXT NOT NULL,
                `terminal_from` TEXT NOT NULL, `terminal_to` TEXT NOT NULL,
                `label` TEXT NOT NULL, `notes` TEXT NOT NULL,
                `from_terminal_id` TEXT NOT NULL DEFAULT '', `to_terminal_id` TEXT NOT NULL DEFAULT '',
                `circuit_code` TEXT NOT NULL DEFAULT ''
            )"""
        )
        raw.execSQL("INSERT INTO `projects` VALUES ('p-old', 'Proyecto v4')")
        raw.execSQL("INSERT INTO `boards` VALUES ('b-old', 'p-old', 'TP v4')")
        raw.execSQL("INSERT INTO `circuits` VALUES ('c-old', 'p-old', 'C1', 'IUG v4', 'IUG', 1, 220, 600.0, 0.95, 10.0, 'Cobre', 1.5, 'Caño', 'TM 10A', '')")
        raw.execSQL("INSERT INTO `board_placements` VALUES ('pl-old', 'b-old', 'gen_tm', 'TM1', 'TERMOMAGNETICO', '', '', 0, 0, 2, 2, 10.0, 'C', 0, 6.0, 0, 1, '', 'in_1|L|ENTRADA|0.25|0.08')")
        raw.execSQL("INSERT INTO `board_connections` VALUES ('co-old', 'b-old', 'pl-old', 'pl-old', 'FASE', '1,5 mm²', 'L', 'L', '', '', 'in_1', 'in_1', 'C1')")
        raw.version = 4
        raw.close()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val supportDb = helper.writableDatabase
        ElectroHomeDatabase.MIGRATION_4_5.migrate(supportDb)

        // Existing rows preserved and new columns have defaults.
        supportDb.query("SELECT name, room_id, conductor_count FROM circuits WHERE id = 'c-old'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("IUG v4", c.getString(0))
            assertTrue(c.isNull(1))
            assertEquals(3, c.getInt(2))
        }
        supportDb.query("SELECT label, zone_id, terminal_capacity, terminals_json FROM board_placements WHERE id = 'pl-old'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("TM1", c.getString(0))
            assertEquals("PROTECCIONES_CIRCUITO", c.getString(1))
            assertEquals(0, c.getInt(2))
            assertTrue(c.getString(3).contains("in_1"))
        }
        supportDb.query("SELECT conductor_material, circuit_code FROM board_connections WHERE id = 'co-old'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Cobre", c.getString(0))
            assertEquals("C1", c.getString(1))
        }
        // New tables exist and accept rows.
        supportDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('conduits','board_circuit_links')").use { c ->
            val found = mutableSetOf<String>()
            while (c.moveToNext()) found.add(c.getString(0))
            assertEquals(setOf("conduits", "board_circuit_links"), found)
        }
        helper.close()
        dbFile.delete()

        // Backup v5 round-trip including conduits and boardCircuitLinks.
        val project = ProjectEntity(id = "p-bkp", name = "Backup v5")
        val board = BoardEntity(id = "b-bkp", projectId = project.id, name = "TP", rows = 2, modulesPerRow = 12)
        val circuit = CircuitEntity(id = "c-bkp", projectId = project.id, code = "C1", name = "TUG")
        val conduit = ConduitEntity(id = "cd-bkp", projectId = project.id, circuitId = circuit.id, name = "Caño 1")
        val link = BoardCircuitLinkEntity(id = "lk-bkp", boardId = board.id, circuitId = circuit.id, outputConduitId = conduit.id)

        projectRepo.saveProject(project)
        val json = projectRepo.buildFullBackupJson(
            preferences = emptyList(),
            catalogComponents = emptyList(),
            boards = listOf(board),
            boardPlacements = emptyList(),
            boardConnections = emptyList(),
            rooms = emptyList(),
            circuits = listOf(circuit),
            electricalPoints = emptyList(),
            automationDevices = emptyList(),
            automationRules = emptyList(),
            documents = emptyList(),
            conduits = listOf(conduit),
            boardCircuitLinks = listOf(link)
        )
        val parsed = backupManager.parseJson(json)
        assertTrue(parsed is BackupParseResult.Success)
        val payload = (parsed as BackupParseResult.Success).payload
        assertEquals(6, payload.schemaVersion)
        assertEquals(1, payload.conduits.size)
        assertEquals(1, payload.boardCircuitLinks.size)

        // Legacy v3 and v4 backups still parse cleanly.
        val v3Json = """{"format":"ELECTROHOME_BACKUP","schemaVersion":3,"appVersion":"1.0.0","exportedAt":100,"projects":[{"id":"p3","name":"V3"}]}"""
        val v4Json = """{"format":"ELECTROHOME_BACKUP","schemaVersion":4,"appVersion":"1.1.0","exportedAt":200,"projects":[{"id":"p4","name":"V4"}]}"""
        assertTrue(backupManager.parseJson(v3Json) is BackupParseResult.Success)
        assertTrue(backupManager.parseJson(v4Json) is BackupParseResult.Success)
        assertFalse((backupManager.parseJson(v4Json) as BackupParseResult.Success).payload.conduits.isNotEmpty())
        assertNull((backupManager.parseJson(v3Json) as BackupParseResult.Success).payload.boardCircuitLinks.firstOrNull())
    }
}
