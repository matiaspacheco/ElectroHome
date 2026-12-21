package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room/SQLite database for ElectroHome (Schema v3 — Complete Stages 0–6).
 *
 * Migrations (strictly non-destructive):
 * - v1 -> v2 (Etapa 2–3): catalog_components, boards, board_placements, board_connections
 * - v2 -> v3 (Etapa 4–6): rooms, circuits, electrical_points, automation_devices, automation_rules, documents
 * - v3 -> v4 (Editor visual Pro): terminals_json on board_placements; from_terminal_id, to_terminal_id, circuit_code on board_connections
 * - v4 -> v5 (Integración Maestro): conduits, board_circuit_links; room_id/aislación/conductores/temp on circuits; zone_id/circuit_id/terminal_capacity on board_placements; extended conductor metadata on board_connections
 * - v5 -> v6 (Salida de circuito y canalización visual): output_placement_id on board_circuit_links; route_segments_json, linked_point_ids_csv, exit_placement_id on conduits
 */
@Database(
    entities = [
        ProjectEntity::class,
        ProjectHistoryEntity::class,
        PreferenceEntity::class,
        CatalogComponentEntity::class,
        BoardEntity::class,
        BoardPlacementEntity::class,
        BoardConnectionEntity::class,
        RoomEntity::class,
        CircuitEntity::class,
        ElectricalPointEntity::class,
        AutomationDeviceEntity::class,
        AutomationRuleEntity::class,
        DocumentEntity::class,
        ConduitEntity::class,
        BoardCircuitLinkEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class ElectroHomeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun preferenceDao(): PreferenceDao
    abstract fun catalogDao(): CatalogDao
    abstract fun boardDao(): BoardDao
    abstract fun electricalDao(): ElectricalDao
    abstract fun automationDao(): AutomationDao
    abstract fun documentDao(): DocumentDao
    abstract fun conduitDao(): ConduitDao
    abstract fun boardCircuitLinkDao(): BoardCircuitLinkDao

    companion object {
        const val DATABASE_NAME = "electrohome_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `catalog_components` (
                        `id` TEXT NOT NULL, `family` TEXT NOT NULL, `name` TEXT NOT NULL,
                        `manufacturer` TEXT NOT NULL, `model` TEXT NOT NULL, `description` TEXT NOT NULL,
                        `declared_standard` TEXT NOT NULL, `poles` INTEGER NOT NULL,
                        `rated_current_a` REAL NOT NULL, `voltage_v` INTEGER NOT NULL,
                        `curve_type` TEXT NOT NULL, `differential_ma` INTEGER NOT NULL,
                        `breaking_capacity_ka` REAL NOT NULL, `admissible_section_mm2` TEXT NOT NULL,
                        `width_mm` REAL NOT NULL, `height_mm` REAL NOT NULL, `depth_mm` REAL NOT NULL,
                        `din_modules` INTEGER NOT NULL, `mounting_type` TEXT NOT NULL,
                        `compatibilities` TEXT NOT NULL, `document_ref` TEXT NOT NULL,
                        `source_info` TEXT NOT NULL, `search_aliases` TEXT NOT NULL,
                        `is_generic` INTEGER NOT NULL, `is_custom` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `boards` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `name` TEXT NOT NULL,
                        `enclosure_type` TEXT NOT NULL, `manufacturer` TEXT NOT NULL, `model` TEXT NOT NULL,
                        `width_mm` INTEGER NOT NULL, `height_mm` INTEGER NOT NULL, `depth_mm` INTEGER NOT NULL,
                        `rows` INTEGER NOT NULL, `modules_per_row` INTEGER NOT NULL,
                        `ip_rating` TEXT NOT NULL, `accessories` TEXT NOT NULL, `notes` TEXT NOT NULL,
                        `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_boards_project_id` ON `boards` (`project_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `board_placements` (
                        `id` TEXT NOT NULL, `board_id` TEXT NOT NULL, `component_id` TEXT NOT NULL,
                        `label` TEXT NOT NULL, `family` TEXT NOT NULL, `manufacturer` TEXT NOT NULL,
                        `model` TEXT NOT NULL, `row_index` INTEGER NOT NULL, `start_module` INTEGER NOT NULL,
                        `module_width` INTEGER NOT NULL, `poles` INTEGER NOT NULL,
                        `rated_current_a` REAL NOT NULL, `curve_type` TEXT NOT NULL,
                        `differential_ma` INTEGER NOT NULL, `breaking_capacity_ka` REAL NOT NULL,
                        `rotation_deg` INTEGER NOT NULL, `is_generic` INTEGER NOT NULL, `notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`board_id`) REFERENCES `boards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_placements_board_id` ON `board_placements` (`board_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `board_connections` (
                        `id` TEXT NOT NULL, `board_id` TEXT NOT NULL,
                        `from_placement_id` TEXT NOT NULL, `to_placement_id` TEXT NOT NULL,
                        `wire_type` TEXT NOT NULL, `section_mm2` TEXT NOT NULL,
                        `terminal_from` TEXT NOT NULL, `terminal_to` TEXT NOT NULL,
                        `label` TEXT NOT NULL, `notes` TEXT NOT NULL, PRIMARY KEY(`id`),
                        FOREIGN KEY(`board_id`) REFERENCES `boards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`from_placement_id`) REFERENCES `board_placements`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`to_placement_id`) REFERENCES `board_placements`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_connections_board_id` ON `board_connections` (`board_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_connections_from_placement_id` ON `board_connections` (`from_placement_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_connections_to_placement_id` ON `board_connections` (`to_placement_id`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rooms` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `name` TEXT NOT NULL,
                        `room_type` TEXT NOT NULL, `length_m` REAL NOT NULL, `width_m` REAL NOT NULL,
                        `height_m` REAL NOT NULL, `area_m2` REAL NOT NULL, `notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_rooms_project_id` ON `rooms` (`project_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `circuits` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL, `circuit_type` TEXT NOT NULL, `phases` INTEGER NOT NULL,
                        `voltage_v` INTEGER NOT NULL, `power_w` REAL NOT NULL, `power_factor` REAL NOT NULL,
                        `length_m` REAL NOT NULL, `conductor_type` TEXT NOT NULL, `section_mm2` REAL NOT NULL,
                        `install_method` TEXT NOT NULL, `protection_label` TEXT NOT NULL, `notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_circuits_project_id` ON `circuits` (`project_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `electrical_points` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `room_id` TEXT, `circuit_id` TEXT,
                        `point_type` TEXT NOT NULL, `name` TEXT NOT NULL, `quantity` INTEGER NOT NULL,
                        `power_w` REAL NOT NULL, `notes` TEXT NOT NULL, PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_electrical_points_project_id` ON `electrical_points` (`project_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_electrical_points_room_id` ON `electrical_points` (`room_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_electrical_points_circuit_id` ON `electrical_points` (`circuit_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `automation_devices` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `room_id` TEXT, `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL, `device_type` TEXT NOT NULL, `manufacturer` TEXT NOT NULL,
                        `model` TEXT NOT NULL, `protocol` TEXT NOT NULL, `matter_transport` TEXT NOT NULL,
                        `power_supply` TEXT NOT NULL, `inputs` TEXT NOT NULL, `outputs` TEXT NOT NULL,
                        `safe_state` TEXT NOT NULL, `manual_override` INTEGER NOT NULL,
                        `is_generic` INTEGER NOT NULL, `compat_notes` TEXT NOT NULL, PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_automation_devices_project_id` ON `automation_devices` (`project_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_automation_devices_room_id` ON `automation_devices` (`room_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `automation_rules` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `name` TEXT NOT NULL,
                        `trigger_type` TEXT NOT NULL, `trigger_device_id` TEXT, `trigger_value` TEXT NOT NULL,
                        `condition_summary` TEXT NOT NULL, `action_device_id` TEXT, `action_command` TEXT NOT NULL,
                        `timer_seconds` INTEGER NOT NULL, `exception_note` TEXT NOT NULL,
                        `safe_fallback` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_automation_rules_project_id` ON `automation_rules` (`project_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `documents` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `title` TEXT NOT NULL,
                        `version_tag` TEXT NOT NULL, `sections_csv` TEXT NOT NULL, `page_count` INTEGER NOT NULL,
                        `byte_size` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_project_id` ON `documents` (`project_id`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `board_placements` ADD COLUMN `terminals_json` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `from_terminal_id` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `to_terminal_id` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `circuit_code` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `circuits` ADD COLUMN `room_id` TEXT")
                db.execSQL("ALTER TABLE `circuits` ADD COLUMN `insulation_type` TEXT NOT NULL DEFAULT 'PVC IRAM NM 247-3 (a confirmar)'")
                db.execSQL("ALTER TABLE `circuits` ADD COLUMN `conductor_count` INTEGER NOT NULL DEFAULT 3")
                db.execSQL("ALTER TABLE `circuits` ADD COLUMN `ambient_temp_c` REAL NOT NULL DEFAULT 40.0")

                db.execSQL("ALTER TABLE `board_placements` ADD COLUMN `zone_id` TEXT NOT NULL DEFAULT 'PROTECCIONES_CIRCUITO'")
                db.execSQL("ALTER TABLE `board_placements` ADD COLUMN `circuit_id` TEXT")
                db.execSQL("ALTER TABLE `board_placements` ADD COLUMN `terminal_capacity` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `circuit_id` TEXT")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `insulation_type` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `conductor_material` TEXT NOT NULL DEFAULT 'Cobre'")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `conductor_count` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `length_m` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `ambient_temp_c` REAL NOT NULL DEFAULT 40.0")
                db.execSQL("ALTER TABLE `board_connections` ADD COLUMN `install_method` TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `conduits` (
                        `id` TEXT NOT NULL, `project_id` TEXT NOT NULL, `circuit_id` TEXT,
                        `conduit_type` TEXT NOT NULL, `name` TEXT NOT NULL, `material` TEXT NOT NULL,
                        `diameter_or_size` TEXT NOT NULL, `inner_area_mm2` REAL NOT NULL,
                        `length_m` REAL NOT NULL, `conductor_count` INTEGER NOT NULL,
                        `conductor_outer_area_mm2` REAL NOT NULL, `fill_percent` REAL,
                        `origin_room_id` TEXT, `dest_room_id` TEXT, `bends_count` INTEGER NOT NULL,
                        `branches_note` TEXT NOT NULL, `route_notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conduits_project_id` ON `conduits` (`project_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conduits_circuit_id` ON `conduits` (`circuit_id`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `board_circuit_links` (
                        `id` TEXT NOT NULL, `board_id` TEXT NOT NULL, `circuit_id` TEXT NOT NULL,
                        `protection_placement_id` TEXT, `neutral_placement_id` TEXT,
                        `pe_placement_id` TEXT, `output_conduit_id` TEXT,
                        `output_terminal_label` TEXT NOT NULL, `phase_section_mm2` TEXT NOT NULL,
                        `neutral_section_mm2` TEXT NOT NULL, `pe_section_mm2` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`board_id`) REFERENCES `boards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`circuit_id`) REFERENCES `circuits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_board_circuit_links_board_id_circuit_id` ON `board_circuit_links` (`board_id`, `circuit_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_circuit_links_board_id` ON `board_circuit_links` (`board_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_circuit_links_circuit_id` ON `board_circuit_links` (`circuit_id`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `board_circuit_links` ADD COLUMN `output_placement_id` TEXT")
                db.execSQL("ALTER TABLE `conduits` ADD COLUMN `route_segments_json` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `conduits` ADD COLUMN `linked_point_ids_csv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `conduits` ADD COLUMN `exit_placement_id` TEXT")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)

        @Volatile
        private var INSTANCE: ElectroHomeDatabase? = null

        fun getInstance(context: Context): ElectroHomeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ElectroHomeDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
