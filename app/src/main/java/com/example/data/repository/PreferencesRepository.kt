package com.example.data.repository

import com.example.data.local.PreferenceDao
import com.example.data.local.PreferenceEntity
import com.example.domain.model.ExperienceMode
import com.example.domain.model.MeasurementUnitSystem
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val experienceMode: ExperienceMode = ExperienceMode.GUIADO,
    val appDisplayName: String = "ElectroHome",
    val developerName: String = "Matías Pacheco",
    val defaultProvince: String = "San Juan",
    val defaultLocality: String = "",
    val defaultUtility: String = "",
    val units: MeasurementUnitSystem = MeasurementUnitSystem.METRICO,
    val activeProjectId: String? = null,
    val showConnectionPoints: Boolean = true
)

class PreferencesRepository(private val preferenceDao: PreferenceDao) {
    val preferencesFlow: Flow<AppPreferences> = preferenceDao.observeAll().map { entries ->
        val map = entries.associateBy({ it.key }, { it.value })
        AppPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(map[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            experienceMode = ExperienceMode.fromName(
                map[KEY_EXPERIENCE_MODE] ?: ExperienceMode.GUIADO.name
            ),
            appDisplayName = map[KEY_APP_NAME]?.takeIf { it.isNotBlank() } ?: "ElectroHome",
            developerName = map[KEY_DEV_NAME]?.takeIf { it.isNotBlank() } ?: "Matías Pacheco",
            defaultProvince = map[KEY_DEFAULT_PROVINCE] ?: "San Juan",
            defaultLocality = map[KEY_DEFAULT_LOCALITY] ?: "",
            defaultUtility = map[KEY_DEFAULT_UTILITY] ?: "",
            units = MeasurementUnitSystem.fromName(map[KEY_UNITS] ?: MeasurementUnitSystem.METRICO.name),
            activeProjectId = map[KEY_ACTIVE_PROJECT_ID]?.takeIf { it.isNotBlank() },
            showConnectionPoints = map[KEY_SHOW_CONNECTION_POINTS]?.toBooleanStrictOrNull() ?: true
        )
    }

    suspend fun getAllEntitiesOnce(): List<PreferenceEntity> = preferenceDao.getAllOnce()

    suspend fun restoreEntities(entities: List<PreferenceEntity>) {
        if (entities.isNotEmpty()) {
            preferenceDao.upsertAll(entities)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) = upsert(KEY_THEME_MODE, mode.name)
    suspend fun setExperienceMode(mode: ExperienceMode) = upsert(KEY_EXPERIENCE_MODE, mode.name)
    suspend fun setAppDisplayName(name: String) = upsert(KEY_APP_NAME, name.trim())
    suspend fun setDeveloperName(name: String) = upsert(KEY_DEV_NAME, name.trim())
    suspend fun setDefaultProvince(province: String) = upsert(KEY_DEFAULT_PROVINCE, province.trim())
    suspend fun setDefaultLocality(locality: String) = upsert(KEY_DEFAULT_LOCALITY, locality.trim())
    suspend fun setDefaultUtility(utility: String) = upsert(KEY_DEFAULT_UTILITY, utility.trim())
    suspend fun setActiveProjectId(id: String?) = upsert(KEY_ACTIVE_PROJECT_ID, id.orEmpty())
    suspend fun setShowConnectionPoints(show: Boolean) = upsert(KEY_SHOW_CONNECTION_POINTS, show.toString())

    private suspend fun upsert(key: String, value: String) {
        preferenceDao.upsert(
            PreferenceEntity(
                key = key,
                value = value,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_EXPERIENCE_MODE = "experience_mode"
        const val KEY_APP_NAME = "app_display_name"
        const val KEY_DEV_NAME = "developer_name"
        const val KEY_DEFAULT_PROVINCE = "default_province"
        const val KEY_DEFAULT_LOCALITY = "default_locality"
        const val KEY_DEFAULT_UTILITY = "default_utility"
        const val KEY_UNITS = "units"
        const val KEY_ACTIVE_PROJECT_ID = "active_project_id"
        const val KEY_SHOW_CONNECTION_POINTS = "show_connection_points"
    }
}
