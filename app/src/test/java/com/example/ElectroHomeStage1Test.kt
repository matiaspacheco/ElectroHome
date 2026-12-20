package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupParseResult
import com.example.data.local.ElectroHomeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.ExperienceMode
import com.example.domain.model.ProjectProgressCalculator
import com.example.domain.model.ProjectStatus
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ElectroHomeStage1Test {

    private lateinit var db: ElectroHomeDatabase
    private lateinit var projectRepo: ProjectRepository
    private lateinit var prefsRepo: PreferencesRepository
    private val backupManager = BackupManager()

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ElectroHomeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        projectRepo = ProjectRepository(db.projectDao(), backupManager)
        prefsRepo = PreferencesRepository(db.preferenceDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `project CRUD duplicate archive and history persistence`() = runTest {
        val created = projectRepo.saveProject(
            ProjectEntity(
                id = "proj-1",
                name = "Casa Rivadavia",
                clientName = "Familia Gómez",
                locality = "Rivadavia",
                province = "San Juan",
                supplyType = "TRIFASICO",
                voltage = 380,
                frequency = 50
            )
        )
        assertEquals("Casa Rivadavia", created.name)
        assertEquals(1, projectRepo.getAllOnce().size)

        val duplicate = projectRepo.duplicateProject("proj-1")
        assertNotNull(duplicate)
        assertTrue(duplicate!!.name.contains("(Copia)"))
        assertEquals(2, projectRepo.getAllOnce().size)

        val archived = projectRepo.toggleArchive("proj-1")
        assertEquals(ProjectStatus.ARCHIVADO.name, archived?.status)

        val history = projectRepo.observeHistory("proj-1").first()
        assertTrue(history.size >= 2)

        projectRepo.deleteProject("proj-1")
        assertEquals(1, projectRepo.getAllOnce().size)
        // Foreign key cascade should remove history of deleted project
        assertTrue(projectRepo.observeHistory("proj-1").first().isEmpty())
    }

    @Test
    fun `backup JSON export and restore round trip`() = runTest {
        projectRepo.saveProject(
            ProjectEntity(
                id = "p-exp-1",
                name = "Vivienda Export Test",
                province = "San Juan",
                locality = "Capital",
                supplyType = "MONOFASICO",
                voltage = 220,
                frequency = 50
            )
        )
        prefsRepo.setThemeMode(ThemeMode.DARK)
        prefsRepo.setExperienceMode(ExperienceMode.TECNICO)

        val json = projectRepo.buildFullBackupJson(prefsRepo.getAllEntitiesOnce())
        val parsed = backupManager.parseJson(json)
        assertTrue("Expected Success parse result", parsed is BackupParseResult.Success)
        val payload = (parsed as BackupParseResult.Success).payload
        assertEquals(1, payload.projects.size)
        assertEquals("Vivienda Export Test", payload.projects.first().name)

        // Delete and restore
        projectRepo.deleteProject("p-exp-1")
        assertEquals(0, projectRepo.getAllOnce().size)

        val restoredCount = projectRepo.restoreProjectsFromPayload(payload)
        assertEquals(1, restoredCount)
        assertEquals("Vivienda Export Test", projectRepo.getByIdOnce("p-exp-1")?.name)
    }

    @Test
    fun `backup parser rejects invalid JSON format`() {
        val result = backupManager.parseJson("{\"format\":\"OTHER_APP\",\"schemaVersion\":1}")
        assertTrue(result is BackupParseResult.Error)
    }

    @Test
    fun `preferences persist theme mode and developer credit`() = runTest {
        prefsRepo.setThemeMode(ThemeMode.DARK)
        prefsRepo.setDeveloperName("Matías Pacheco")
        prefsRepo.setAppDisplayName("ElectroHome Pro")

        val prefs = prefsRepo.preferencesFlow.first()
        assertEquals(ThemeMode.DARK, prefs.themeMode)
        assertEquals("Matías Pacheco", prefs.developerName)
        assertEquals("ElectroHome Pro", prefs.appDisplayName)
    }

    @Test
    fun `progress calculator reflects actual filled fields`() {
        val minimal = ProjectEntity(
            id = "m1",
            name = "Obra Mínima",
            clientName = "",
            address = "",
            locality = "",
            province = "San Juan",
            utilityCompany = "",
            normReference = ""
        )
        val full = minimal.copy(
            clientName = "Titular Test",
            address = "Av. Libertador 500",
            locality = "Capital",
            utilityCompany = "Energía San Juan",
            normReference = "AEA 90364 (confirmada)"
        )
        val minReport = ProjectProgressCalculator.evaluate(minimal)
        val fullReport = ProjectProgressCalculator.evaluate(full)
        assertTrue(minReport.percentage < fullReport.percentage)
        assertEquals(100, fullReport.percentage)
        assertFalse(minimal.isDemo)
    }
}
