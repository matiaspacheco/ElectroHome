package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

// -------------------- ETAPA 4: INSTALACIÓN ELÉCTRICA --------------------

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "rooms",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["project_id"])]
)
data class RoomEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "room_type") val roomType: String = "DORMITORIO",
    @ColumnInfo(name = "length_m") val lengthM: Double = 0.0,
    @ColumnInfo(name = "width_m") val widthM: Double = 0.0,
    @ColumnInfo(name = "height_m") val heightM: Double = 2.6,
    @ColumnInfo(name = "area_m2") val areaM2: Double = 0.0,
    @ColumnInfo(name = "notes") val notes: String = ""
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "circuits",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["project_id"])]
)
data class CircuitEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "code") val code: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "circuit_type") val circuitType: String = "TUG",
    @ColumnInfo(name = "phases") val phases: Int = 1,
    @ColumnInfo(name = "voltage_v") val voltageV: Int = 220,
    @ColumnInfo(name = "power_w") val powerW: Double = 0.0,
    @ColumnInfo(name = "power_factor") val powerFactor: Double = 0.9,
    @ColumnInfo(name = "length_m") val lengthM: Double = 0.0,
    @ColumnInfo(name = "conductor_type") val conductorType: String = "Cobre unipolar aislado",
    @ColumnInfo(name = "section_mm2") val sectionMm2: Double = 0.0,
    @ColumnInfo(name = "install_method") val installMethod: String = "Cañería embutida (a confirmar)",
    @ColumnInfo(name = "protection_label") val protectionLabel: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "room_id") val roomId: String? = null,
    @ColumnInfo(name = "insulation_type") val insulationType: String = "PVC IRAM NM 247-3 (a confirmar)",
    @ColumnInfo(name = "conductor_count") val conductorCount: Int = 3,
    @ColumnInfo(name = "ambient_temp_c") val ambientTempC: Double = 40.0
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "electrical_points",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["project_id"]), Index(value = ["room_id"]), Index(value = ["circuit_id"])]
)
data class ElectricalPointEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "room_id") val roomId: String? = null,
    @ColumnInfo(name = "circuit_id") val circuitId: String? = null,
    @ColumnInfo(name = "point_type") val pointType: String = "TUG",
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "quantity") val quantity: Int = 1,
    @ColumnInfo(name = "power_w") val powerW: Double = 0.0,
    @ColumnInfo(name = "notes") val notes: String = ""
)

// -------------------- ETAPA 5: DOMÓTICA RESIDENCIAL --------------------

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "automation_devices",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["project_id"]), Index(value = ["room_id"])]
)
data class AutomationDeviceEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "room_id") val roomId: String? = null,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "category") val category: String = "SENSOR",
    @ColumnInfo(name = "device_type") val deviceType: String = "Movimiento",
    @ColumnInfo(name = "manufacturer") val manufacturer: String = "Genérico",
    @ColumnInfo(name = "model") val model: String = "A confirmar",
    @ColumnInfo(name = "protocol") val protocol: String = "ZIGBEE",
    @ColumnInfo(name = "matter_transport") val matterTransport: String = "",
    @ColumnInfo(name = "power_supply") val powerSupply: String = "220VAC / 24VDC / Batería",
    @ColumnInfo(name = "inputs") val inputs: String = "",
    @ColumnInfo(name = "outputs") val outputs: String = "",
    @ColumnInfo(name = "safe_state") val safeState: String = "Mantener apagado / estado seguro local",
    @ColumnInfo(name = "manual_override") val manualOverride: Boolean = true,
    @ColumnInfo(name = "is_generic") val isGeneric: Boolean = true,
    @ColumnInfo(name = "compat_notes") val compatNotes: String = "Verificar compatibilidad exacta por fabricante/modelo."
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "automation_rules",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["project_id"])]
)
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "trigger_type") val triggerType: String = "MOVIMIENTO",
    @ColumnInfo(name = "trigger_device_id") val triggerDeviceId: String? = null,
    @ColumnInfo(name = "trigger_value") val triggerValue: String = "Detectado",
    @ColumnInfo(name = "condition_summary") val conditionSummary: String = "Si es de noche",
    @ColumnInfo(name = "action_device_id") val actionDeviceId: String? = null,
    @ColumnInfo(name = "action_command") val actionCommand: String = "Encender luz al 70%",
    @ColumnInfo(name = "timer_seconds") val timerSeconds: Int = 0,
    @ColumnInfo(name = "exception_note") val exceptionNote: String = "Control manual tiene prioridad",
    @ColumnInfo(name = "safe_fallback") val safeFallback: String = "Operación manual ante caída de red o controlador",
    @ColumnInfo(name = "enabled") val enabled: Boolean = true,
    @ColumnInfo(name = "notes") val notes: String = ""
)

// -------------------- ETAPA 6: DOCUMENTOS PDF --------------------

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["project_id"])]
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "version_tag") val versionTag: String = "Rev 1.0",
    @ColumnInfo(name = "sections_csv") val sectionsCsv: String = "",
    @ColumnInfo(name = "page_count") val pageCount: Int = 1,
    @ColumnInfo(name = "byte_size") val byteSize: Long = 0L,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "notes") val notes: String = ""
)
