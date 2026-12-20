package com.example.data.repository

import com.example.data.local.CatalogComponentEntity
import com.example.data.local.CatalogDao
import com.example.data.local.GenericCatalogSeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class CatalogRepository(private val catalogDao: CatalogDao) {
    val allComponents: Flow<List<CatalogComponentEntity>> = catalogDao.observeAll()

    fun observeById(id: String): Flow<CatalogComponentEntity?> = catalogDao.observeById(id)

    suspend fun getAllOnce(): List<CatalogComponentEntity> = catalogDao.getAllOnce()

    suspend fun seedIfEmpty() {
        seedMutex.withLock {
            val defaults = GenericCatalogSeed.buildDefaultItems()
            val existingIds = catalogDao.getAllOnce().mapTo(HashSet()) { it.id }
            val missing = defaults.filter { it.id !in existingIds }
            if (missing.isNotEmpty()) {
                catalogDao.upsertAll(missing)
            }
        }
    }

    companion object {
        private val seedMutex = Mutex()
    }

    suspend fun saveComponent(item: CatalogComponentEntity): CatalogComponentEntity {
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            id = item.id.ifBlank { UUID.randomUUID().toString() },
            name = item.name.trim(),
            manufacturer = item.manufacturer.trim().ifBlank { "Genérico (sin marca)" },
            model = item.model.trim().ifBlank { "Referencia genérica" },
            description = item.description.trim(),
            declaredStandard = item.declaredStandard.trim(),
            curveType = item.curveType.trim().uppercase(),
            admissibleSectionMm2 = item.admissibleSectionMm2.trim(),
            compatibilities = item.compatibilities.trim(),
            documentRef = item.documentRef.trim(),
            sourceInfo = item.sourceInfo.trim().ifBlank {
                if (item.isGeneric) "Dato genérico de referencia — confirmar con ficha oficial"
                else "Cargado por usuario — verificar documentación técnica"
            },
            searchAliases = item.searchAliases.trim().lowercase(),
            updatedAt = now
        )
        catalogDao.upsert(normalized)
        return normalized
    }

    suspend fun duplicateAsCustom(sourceId: String): CatalogComponentEntity? {
        val source = catalogDao.getByIdOnce(sourceId) ?: return null
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            name = "${source.name} (Personalizado)",
            isCustom = true,
            updatedAt = System.currentTimeMillis()
        )
        catalogDao.upsert(copy)
        return copy
    }

    suspend fun deleteComponent(id: String) {
        catalogDao.deleteById(id)
    }

    suspend fun updateAliasesForFamily(family: String, aliasesCsv: String) {
        val normalized = aliasesCsv.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(",")
        val matches = catalogDao.getAllOnce().filter { it.family == family }
        val updated = matches.map {
            it.copy(searchAliases = normalized, updatedAt = System.currentTimeMillis())
        }
        if (updated.isNotEmpty()) {
            catalogDao.upsertAll(updated)
        }
    }

    suspend fun restoreAll(items: List<CatalogComponentEntity>) {
        if (items.isNotEmpty()) {
            catalogDao.upsertAll(items)
        }
    }
}
