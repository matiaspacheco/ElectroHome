package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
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
import com.example.data.repository.CatalogRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.CompatibilitySeverity
import com.example.domain.model.ComponentFamily
import com.example.domain.model.ConduitRouteCodec
import com.example.domain.model.ConduitRouteSegment
import com.example.domain.model.ConduitRouteSegmentKind
import com.example.domain.model.ConduitType
import com.example.domain.model.EarthingScheme
import com.example.domain.model.ElectricalTerminalCompatibility
import com.example.domain.model.PanelIntegrationValidator
import com.example.domain.model.PanelZone
import com.example.domain.model.TerminalAnchorDefaults
import com.example.domain.model.WireType
import com.example.domain.model.linkedPointIds
import com.example.domain.model.routeSegments
import com.example.domain.model.withLinkedPointIds
import com.example.engineering.ValidationRuleStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Verificación funcional completa de ElectroHome v1.3.0 (Build 8 / Room v6 / Backup v6):
 * Salida gráfica física «SALIDA DE CIRCUITO», bornes L/N/PE, canalizaciones externas con
 * recorrido y puntos reales vinculados, y persistencia real en disco tras cierre/reapertura.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ElectroHomeCircuitOutputTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val backupManager = BackupManager()

    private fun openDiskDb(file: File): ElectroHomeDatabase =
        Room.databaseBuilder(context, ElectroHomeDatabase::class.java, file.absolutePath)
            .addMigrations(*ElectroHomeDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

    @Test
    fun `flujo completo §10 dormitorio C1 salida grafica L N PE canalizacion y persistencia en disco`() = runTest {
        val dbFile = File(context.cacheDir, "circuit_output_e2e_v6.db")
        if (dbFile.exists()) dbFile.delete()

        val projectId = "p-dorm-e2e"
        val boardId = "b-tp-e2e"
        val roomId = "r-dormitorio"
        val lampId = "pt-lamp-dorm"
        val switchId = "pt-sw-dorm"
        val circuitId = "c1-iug-dorm"
        val exitId = "pl-sal-c1"
        val tmId = "pl-tm-c1"
        val barNId = "pl-bar-n"
        val barPeId = "pl-bar-pe"
        val conduitId = "cond-dorm-1"
        val linkId = "lnk-c1-e2e"

        // --- Sesión 1: crear todo y guardar en SQLite real en disco ---
        val db1 = openDiskDb(dbFile)
        try {
            val catalogRepo = CatalogRepository(db1.catalogDao())
            catalogRepo.seedIfEmpty()
            val catalogSalida = catalogRepo.getAllOnce().firstOrNull { it.id == "gen_salida_circuito" }
            assertNotNull("Debe existir gen_salida_circuito en el catálogo sembrado", catalogSalida)
            assertEquals(ComponentFamily.SALIDA_CIRCUITO.name, catalogSalida!!.family)

            val projectRepo = ProjectRepository(db1.projectDao(), backupManager)
            projectRepo.saveProject(ProjectEntity(id = projectId, name = "Casa Dormitorio E2E", voltage = 220))

            // Paso 1: ambiente Dormitorio
            db1.electricalDao().upsertRoom(
                RoomEntity(id = roomId, projectId = projectId, name = "Dormitorio", roomType = "DORMITORIO", areaM2 = 12.0)
            )
            // Paso 2: luminaria + interruptor
            db1.electricalDao().upsertPoint(
                ElectricalPointEntity(
                    id = lampId, projectId = projectId, roomId = roomId, circuitId = circuitId,
                    pointType = "ILUMINACION", name = "Luminaria techo", quantity = 1, powerW = 100.0
                )
            )
            db1.electricalDao().upsertPoint(
                ElectricalPointEntity(
                    id = switchId, projectId = projectId, roomId = roomId, circuitId = circuitId,
                    pointType = "INTERRUPTOR", name = "Interruptor simple", quantity = 1, powerW = 0.0
                )
            )
            // Paso 3: C1 - Iluminación dormitorio
            db1.electricalDao().upsertCircuit(
                CircuitEntity(
                    id = circuitId, projectId = projectId, roomId = roomId,
                    code = "C1", name = "Iluminación dormitorio", circuitType = "IUG",
                    powerW = 100.0, sectionMm2 = 1.5
                )
            )

            // Tablero + protecciones + barras N/PE + SALIDA_CIRCUITO
            db1.boardDao().upsertBoard(BoardEntity(id = boardId, projectId = projectId, name = "Tablero Principal", rows = 2, modulesPerRow = 12))

            val tm = BoardPlacementEntity(
                id = tmId, boardId = boardId, componentId = "gen_tm", label = "TM C1",
                family = ComponentFamily.TERMOMAGNETICO.name, zoneId = PanelZone.PROTECCIONES_CIRCUITO.name,
                circuitId = circuitId, rowIndex = 0, startModule = 0, moduleWidth = 2, poles = 2
            )
            val barN = BoardPlacementEntity(
                id = barNId, boardId = boardId, componentId = "gen_barra_neutro_n", label = "Barra N",
                family = ComponentFamily.BARRA.name, zoneId = PanelZone.DIST_NEUTRO.name,
                rowIndex = 1, startModule = 4, moduleWidth = 3, poles = 1, terminalCapacity = 6
            )
            val barPe = BoardPlacementEntity(
                id = barPeId, boardId = boardId, componentId = "gen_barra_pe", label = "Barra PE",
                family = ComponentFamily.BARRA.name, zoneId = PanelZone.DIST_PE.name,
                rowIndex = 1, startModule = 8, moduleWidth = 3, poles = 1, terminalCapacity = 6
            )
            val exitOut = BoardPlacementEntity(
                id = exitId, boardId = boardId, componentId = "gen_salida_circuito", label = "SAL C1",
                family = ComponentFamily.SALIDA_CIRCUITO.name, zoneId = PanelZone.SALIDAS_CANALIZACION.name,
                circuitId = circuitId, rowIndex = 1, startModule = 0, moduleWidth = 2, poles = 3
            )
            db1.boardDao().upsertPlacement(tm)
            db1.boardDao().upsertPlacement(barN)
            db1.boardDao().upsertPlacement(barPe)
            db1.boardDao().upsertPlacement(exitOut)

            // Idempotencia al incorporar C1
            val link = BoardCircuitLinkEntity(
                id = linkId, boardId = boardId, circuitId = circuitId,
                protectionPlacementId = tmId, neutralPlacementId = barNId, pePlacementId = barPeId,
                outputPlacementId = exitId, outputConduitId = conduitId,
                outputTerminalLabel = "SAL C1", phaseSectionMm2 = "1,5 mm²",
                neutralSectionMm2 = "1,5 mm²", peSectionMm2 = "1,5 mm²"
            )
            assertTrue(db1.boardCircuitLinkDao().insertLinkIfAbsent(link) > 0L)
            assertEquals(-1L, db1.boardCircuitLinkDao().insertLinkIfAbsent(link.copy(id = "lnk-dup")))

            // Verificar bornes L/N/PE en SALIDA_CIRCUITO
            val exitAnchors = TerminalAnchorDefaults.resolveForPlacement(exitOut)
            val inL = exitAnchors.first { it.id == "in_l" }
            val inN = exitAnchors.first { it.id == "in_n" }
            val inPe = exitAnchors.first { it.id == "in_pe" }
            val tmOutL = TerminalAnchorDefaults.resolveForPlacement(tm).first { it.id == "out_1" }
            val barN1 = TerminalAnchorDefaults.resolveForPlacement(barN).first { it.id == "n_1" }
            val barPe1 = TerminalAnchorDefaults.resolveForPlacement(barPe).first { it.id == "pe_1" }

            // Compatibles permitidos
            assertEquals(CompatibilitySeverity.OK, ElectricalTerminalCompatibility.validateConnection(WireType.FASE, tmOutL, inL, tm, exitOut).severity)
            assertEquals(CompatibilitySeverity.OK, ElectricalTerminalCompatibility.validateConnection(WireType.NEUTRO, barN1, inN, barN, exitOut).severity)
            assertEquals(CompatibilitySeverity.OK, ElectricalTerminalCompatibility.validateConnection(WireType.PE, barPe1, inPe, barPe, exitOut).severity)
            // Incompatibles bloqueados (incluido N <-> PE)
            assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.NEUTRO, barN1, barPe1, barN, barPe).isBlocked)
            assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.PE, barPe1, inN, barPe, exitOut).isBlocked)
            assertTrue(ElectricalTerminalCompatibility.validateConnection(WireType.FASE, tmOutL, inPe, tm, exitOut).isBlocked)

            // Guardar conexiones reales L, N y PE hacia SAL C1
            db1.boardDao().upsertConnection(
                BoardConnectionEntity(
                    id = "conn-c1-l", boardId = boardId, circuitId = circuitId, circuitCode = "C1",
                    fromPlacementId = tmId, toPlacementId = exitId, fromTerminalId = "out_1", toTerminalId = "in_l",
                    wireType = WireType.FASE.name, sectionMm2 = "1,5 mm²"
                )
            )
            db1.boardDao().upsertConnection(
                BoardConnectionEntity(
                    id = "conn-c1-n", boardId = boardId, circuitId = circuitId, circuitCode = "C1",
                    fromPlacementId = barNId, toPlacementId = exitId, fromTerminalId = "n_1", toTerminalId = "in_n",
                    wireType = WireType.NEUTRO.name, sectionMm2 = "1,5 mm²"
                )
            )
            db1.boardDao().upsertConnection(
                BoardConnectionEntity(
                    id = "conn-c1-pe", boardId = boardId, circuitId = circuitId, circuitCode = "C1",
                    fromPlacementId = barPeId, toPlacementId = exitId, fromTerminalId = "pe_1", toTerminalId = "in_pe",
                    wireType = WireType.PE.name, sectionMm2 = "1,5 mm²"
                )
            )

            // Mover SAL C1 via upsertPlacement: NO debe borrar conexiones por CASCADE
            db1.boardDao().upsertPlacement(exitOut.copy(startModule = 1))
            assertEquals(
                "Mover SALIDA_CIRCUITO no debe borrar sus cables conectados",
                3,
                db1.boardDao().observeConnections(boardId).first().size
            )

            // Canalización hacia Dormitorio con segmentos de recorrido + puntos reales vinculados
            val segments = listOf(
                ConduitRouteSegment("s1", ConduitRouteSegmentKind.TRAMO, "Salida TP", 3.5),
                ConduitRouteSegment("s2", ConduitRouteSegmentKind.CAJA_PASO, "Caja pasillo", 0.0),
                ConduitRouteSegment("s3", ConduitRouteSegmentKind.DERIVACION, "Bajante interruptor", 2.2)
            )
            val conduit = ConduitEntity(
                id = conduitId,
                projectId = projectId,
                circuitId = circuitId,
                conduitType = ConduitType.CANERIA.name,
                name = "Cañería TP → Dormitorio",
                diameterOrSize = "Ø20 mm",
                lengthM = 5.7,
                destRoomId = roomId,
                exitPlacementId = exitId,
                routeSegmentsJson = ConduitRouteCodec.encode(segments)
            ).withLinkedPointIds(listOf(lampId, switchId))
            db1.conduitDao().upsertConduit(conduit)
        } finally {
            db1.close()
        }

        // --- Sesión 2: reabrir SQLite desde disco y comprobar persistencia real ---
        val db2 = openDiskDb(dbFile)
        try {
            val rooms = db2.electricalDao().observeRooms(projectId).first()
            val points = db2.electricalDao().observePoints(projectId).first()
            val circuits = db2.electricalDao().observeCircuits(projectId).first()
            val board = db2.boardDao().observeBoardsByProject(projectId).first().single()
            val placements = db2.boardDao().observePlacements(boardId).first()
            val connections = db2.boardDao().observeConnections(boardId).first()
            val links = db2.boardCircuitLinkDao().getLinksByBoardOnce(boardId)
            val conduits = db2.conduitDao().observeConduitsByProject(projectId).first()

            assertEquals(listOf("Dormitorio"), rooms.map { it.name })
            assertEquals(setOf(lampId, switchId), points.map { it.id }.toSet())
            assertEquals("C1", circuits.single().code)
            assertEquals(1, links.size)
            assertEquals(exitId, links.single().outputPlacementId)

            val reloadedExit = placements.first { it.id == exitId }
            assertEquals(ComponentFamily.SALIDA_CIRCUITO.name, reloadedExit.family)
            assertEquals(1, reloadedExit.startModule)

            assertEquals(3, connections.size)
            assertEquals(
                setOf(WireType.FASE.name, WireType.NEUTRO.name, WireType.PE.name),
                connections.filter { it.toPlacementId == exitId }.map { it.wireType }.toSet()
            )

            val reloadedConduit = conduits.single()
            assertEquals(exitId, reloadedConduit.exitPlacementId)
            assertEquals(roomId, reloadedConduit.destRoomId)
            assertEquals(listOf(lampId, switchId), reloadedConduit.linkedPointIds())
            val reloadedSegs = reloadedConduit.routeSegments()
            assertEquals(3, reloadedSegs.size)
            assertEquals(ConduitRouteSegmentKind.CAJA_PASO, reloadedSegs[1].kind)
            assertEquals("Caja pasillo", reloadedSegs[1].label)
            assertEquals(2.2, reloadedSegs[2].lengthM, 0.01)

            // INT-03 debe quedar CONFORME porque existe la salida física vinculada
            val intRules = PanelIntegrationValidator.evaluateBoardIntegration(
                board = board,
                placements = placements,
                connections = connections,
                circuits = circuits,
                links = links,
                conduits = conduits,
                rooms = rooms,
                points = points,
                earthingScheme = EarthingScheme.TN_S
            )
            assertEquals(ValidationRuleStatus.CONFORME, intRules.first { it.id == "INT-03" }.status)
        } finally {
            db2.close()
            dbFile.delete()
        }
    }

    @Test
    fun `INT-03 marca advertencia si circuito incorporado no tiene salida fisica en el tablero`() {
        val board = BoardEntity(id = "b1", projectId = "p1", name = "TP", rows = 2, modulesPerRow = 12)
        val circuit = CircuitEntity(id = "c1", projectId = "p1", code = "C1", name = "TUG")
        val tm = BoardPlacementEntity(
            id = "tm1", boardId = "b1", componentId = "gen_tm", label = "TM1",
            family = "TERMOMAGNETICO", rowIndex = 0, startModule = 0, moduleWidth = 2
        )
        val legacyLink = BoardCircuitLinkEntity(
            id = "l1", boardId = "b1", circuitId = "c1",
            protectionPlacementId = "tm1", outputPlacementId = null
        )
        val rules = PanelIntegrationValidator.evaluateBoardIntegration(
            board = board,
            placements = listOf(tm),
            connections = emptyList(),
            circuits = listOf(circuit),
            links = listOf(legacyLink),
            conduits = emptyList(),
            rooms = emptyList(),
            points = emptyList()
        )
        val int03 = rules.first { it.id == "INT-03" }
        assertTrue(
            "Se esperaba estado no conforme/advertencia cuando falta salida física",
            int03.status == ValidationRuleStatus.ADVERTENCIA || int03.status == ValidationRuleStatus.NO_CONFORME
        )
    }

    @Test
    fun `migracion v5 a v6 preserva datos existentes y agrega columnas por defecto`() {
        val dbFile = File(context.cacheDir, "migration_v5_v6_test.db")
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL(
            """CREATE TABLE `conduits` (
                `id` TEXT NOT NULL PRIMARY KEY, `project_id` TEXT NOT NULL, `circuit_id` TEXT,
                `conduit_type` TEXT NOT NULL, `name` TEXT NOT NULL, `material` TEXT NOT NULL,
                `diameter_or_size` TEXT NOT NULL, `inner_area_mm2` REAL NOT NULL,
                `length_m` REAL NOT NULL, `conductor_count` INTEGER NOT NULL,
                `conductor_outer_area_mm2` REAL NOT NULL, `fill_percent` REAL,
                `origin_room_id` TEXT, `dest_room_id` TEXT, `bends_count` INTEGER NOT NULL,
                `branches_note` TEXT NOT NULL, `route_notes` TEXT NOT NULL
            )"""
        )
        raw.execSQL(
            """CREATE TABLE `board_circuit_links` (
                `id` TEXT NOT NULL PRIMARY KEY, `board_id` TEXT NOT NULL, `circuit_id` TEXT NOT NULL,
                `protection_placement_id` TEXT, `neutral_placement_id` TEXT,
                `pe_placement_id` TEXT, `output_conduit_id` TEXT,
                `output_terminal_label` TEXT NOT NULL, `phase_section_mm2` TEXT NOT NULL,
                `neutral_section_mm2` TEXT NOT NULL, `pe_section_mm2` TEXT NOT NULL,
                `notes` TEXT NOT NULL
            )"""
        )
        raw.execSQL("INSERT INTO `conduits` VALUES ('cd5', 'p5', 'c5', 'CANERIA', 'Caño v5', 'PVC', '20mm', 200.0, 8.0, 3, 12.0, NULL, NULL, NULL, 1, '', '')")
        raw.execSQL("INSERT INTO `board_circuit_links` VALUES ('lk5', 'b5', 'c5', 'tm5', 'n5', 'pe5', 'cd5', 'Out', '1,5 mm²', '1,5 mm²', '1,5 mm²', '')")
        raw.version = 5
        raw.close()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val supportDb = helper.writableDatabase
        ElectroHomeDatabase.MIGRATION_5_6.migrate(supportDb)

        supportDb.query("SELECT name, route_segments_json, linked_point_ids_csv, exit_placement_id FROM conduits WHERE id = 'cd5'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Caño v5", c.getString(0))
            assertEquals("", c.getString(1))
            assertEquals("", c.getString(2))
            assertTrue(c.isNull(3))
        }
        supportDb.query("SELECT output_terminal_label, output_placement_id FROM board_circuit_links WHERE id = 'lk5'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Out", c.getString(0))
            assertTrue(c.isNull(1))
        }
        helper.close()
        dbFile.delete()
    }

    @Test
    fun `backup v6 serializa nuevos campos y mantiene compatibilidad con v5`() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, ElectroHomeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val projectRepo = ProjectRepository(db.projectDao(), backupManager)
            val project = ProjectEntity(id = "pv6", name = "Proyecto v6")
            projectRepo.saveProject(project)

            val segs = listOf(ConduitRouteSegment("s1", ConduitRouteSegmentKind.TRAMO, "Cielo raso", 4.0))
            val conduit = ConduitEntity(
                id = "cdv6", projectId = project.id, name = "Caño Dorm",
                exitPlacementId = "sal-1", routeSegmentsJson = ConduitRouteCodec.encode(segs)
            ).withLinkedPointIds(listOf("pt-a", "pt-b"))
            val link = BoardCircuitLinkEntity(
                id = "lkv6", boardId = "bv6", circuitId = "cv6",
                outputPlacementId = "sal-1", outputConduitId = conduit.id
            )
            val json = projectRepo.buildFullBackupJson(
                preferences = emptyList(),
                catalogComponents = emptyList(),
                boards = emptyList(),
                boardPlacements = emptyList(),
                boardConnections = emptyList(),
                rooms = emptyList(),
                circuits = emptyList(),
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
            assertEquals("sal-1", payload.boardCircuitLinks.single().outputPlacementId)
            assertEquals("sal-1", payload.conduits.single().exitPlacementId)
            assertEquals(listOf("pt-a", "pt-b"), payload.conduits.single().linkedPointIds())
            assertEquals(1, payload.conduits.single().routeSegments().size)

            val v5Json = """{"format":"ELECTROHOME_BACKUP","schemaVersion":5,"appVersion":"1.2.0","exportedAt":500,"projects":[{"id":"p5","name":"V5"}],"conduits":[{"id":"c5","projectId":"p5","name":"Legacy"}],"boardCircuitLinks":[{"id":"l5","boardId":"b5","circuitId":"k5"}]}"""
            val parsedV5 = backupManager.parseJson(v5Json)
            assertTrue(parsedV5 is BackupParseResult.Success)
            val v5Payload = (parsedV5 as BackupParseResult.Success).payload
            assertNull(v5Payload.boardCircuitLinks.single().outputPlacementId)
            assertEquals("", v5Payload.conduits.single().linkedPointIdsCsv)
        } finally {
            db.close()
        }
    }
}
