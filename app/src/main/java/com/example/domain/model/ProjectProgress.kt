package com.example.domain.model

import com.example.data.local.ProjectEntity

data class ChecklistItem(
    val id: String,
    val label: String,
    val completed: Boolean,
    val detail: String,
    val stageHint: String
)

data class ProjectProgressReport(
    val percentage: Int,
    val completedCount: Int,
    val totalCount: Int,
    val items: List<ChecklistItem>
)

/**
 * Calculates real project completion from persisted project fields (Etapa 1 scope).
 * Upcoming design modules (Etapas 2-6) are shown separately so completion never fabricates
 * electrical or compliance progress.
 */
object ProjectProgressCalculator {
    fun evaluate(project: ProjectEntity): ProjectProgressReport {
        val items = listOf(
            ChecklistItem(
                id = "name",
                label = "Nombre del proyecto",
                completed = project.name.isNotBlank(),
                detail = if (project.name.isNotBlank()) project.name else "Falta identificar el proyecto",
                stageHint = "Etapa 1"
            ),
            ChecklistItem(
                id = "client",
                label = "Cliente o titular",
                completed = project.clientName.isNotBlank(),
                detail = if (project.clientName.isNotBlank()) project.clientName else "Recomendado para informes PDF",
                stageHint = "Etapa 1"
            ),
            ChecklistItem(
                id = "location",
                label = "Ubicación y provincia",
                completed = project.locality.isNotBlank() && project.province.isNotBlank(),
                detail = listOf(project.locality, project.province)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                    .ifBlank { "Define jurisdicción aplicable" },
                stageHint = "Etapa 1"
            ),
            ChecklistItem(
                id = "address",
                label = "Dirección de la obra",
                completed = project.address.isNotBlank(),
                detail = if (project.address.isNotBlank()) project.address else "Opcional, útil para documentación",
                stageHint = "Etapa 1"
            ),
            ChecklistItem(
                id = "dwelling",
                label = "Tipo de vivienda y plantas",
                completed = project.dwellingType.isNotBlank() && project.floors >= 1,
                detail = "${DwellingType.fromName(project.dwellingType).label} · ${project.floors} planta(s)",
                stageHint = "Etapa 1"
            ),
            ChecklistItem(
                id = "supply",
                label = "Suministro, tensión y frecuencia",
                completed = project.voltage > 0 && project.frequency > 0,
                detail = "${SupplyType.fromName(project.supplyType).label} · ${project.voltage} V / ${project.frequency} Hz",
                stageHint = "Etapa 1"
            ),
            ChecklistItem(
                id = "utility",
                label = "Distribuidora y autoridad",
                completed = project.utilityCompany.isNotBlank(),
                detail = if (project.utilityCompany.isNotBlank()) project.utilityCompany else "Configurar exigencia local",
                stageHint = "Etapa 1"
            ),
            ChecklistItem(
                id = "norm",
                label = "Normativa de referencia",
                completed = project.normReference.isNotBlank(),
                detail = if (project.normReference.isNotBlank()) {
                    project.normReference
                } else {
                    "Pendiente de edición y fuente confirmada"
                },
                stageHint = "Etapa 1"
            )
        )

        val completed = items.count { it.completed }
        val pct = ((completed.toFloat() / items.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
        return ProjectProgressReport(
            percentage = pct,
            completedCount = completed,
            totalCount = items.size,
            items = items
        )
    }
}
