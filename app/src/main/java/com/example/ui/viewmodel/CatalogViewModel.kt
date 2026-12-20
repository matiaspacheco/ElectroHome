package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CatalogComponentEntity
import com.example.data.local.ElectroHomeDatabase
import com.example.data.repository.CatalogRepository
import com.example.domain.model.ComponentFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CatalogOriginFilter(val label: String) {
    TODOS("Todos"),
    GENERICOS("Genéricos"),
    PERSONALIZADOS("Personalizados"),
    SOLO_DIN("Montaje DIN")
}

data class CatalogUiState(
    val components: List<CatalogComponentEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFamily: ComponentFamily? = null,
    val originFilter: CatalogOriginFilter = CatalogOriginFilter.TODOS,
    val filteredComponents: List<CatalogComponentEntity> = emptyList()
)

private fun filterCatalogComponents(
    components: List<CatalogComponentEntity>,
    searchQuery: String,
    selectedFamily: ComponentFamily?,
    originFilter: CatalogOriginFilter
): List<CatalogComponentEntity> {
    val q = searchQuery.trim().lowercase()
    return components.filter { item ->
        val matchesFamily = selectedFamily == null || item.family == selectedFamily.name
        val matchesOrigin = when (originFilter) {
            CatalogOriginFilter.TODOS -> true
            CatalogOriginFilter.GENERICOS -> item.isGeneric && !item.isCustom
            CatalogOriginFilter.PERSONALIZADOS -> item.isCustom
            CatalogOriginFilter.SOLO_DIN -> item.dinModules > 0
        }
        val familyLabel = ComponentFamily.fromName(item.family).label.lowercase()
        val matchesQuery = q.isEmpty() ||
            item.name.lowercase().contains(q) ||
            item.manufacturer.lowercase().contains(q) ||
            item.model.lowercase().contains(q) ||
            item.description.lowercase().contains(q) ||
            item.searchAliases.lowercase().contains(q) ||
            familyLabel.contains(q)
        matchesFamily && matchesOrigin && matchesQuery
    }
}

class CatalogViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ElectroHomeDatabase.getInstance(application)
    val repository = CatalogRepository(db.catalogDao())

    private val searchFlow = MutableStateFlow("")
    private val familyFlow = MutableStateFlow<ComponentFamily?>(null)
    private val originFlow = MutableStateFlow(CatalogOriginFilter.TODOS)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }

    val uiState: StateFlow<CatalogUiState> = combine(
        repository.allComponents,
        searchFlow,
        familyFlow,
        originFlow
    ) { items, query, family, origin ->
        CatalogUiState(
            components = items,
            searchQuery = query,
            selectedFamily = family,
            originFilter = origin,
            filteredComponents = filterCatalogComponents(items, query, family, origin)
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CatalogUiState()
        )

    fun setSearchQuery(query: String) {
        searchFlow.value = query
    }

    fun setSelectedFamily(family: ComponentFamily?) {
        familyFlow.value = family
    }

    fun setOriginFilter(filter: CatalogOriginFilter) {
        originFlow.value = filter
    }

    fun saveComponent(item: CatalogComponentEntity, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            runCatching { repository.saveComponent(item) }
                .onSuccess {
                    _events.emit("Componente guardado en catálogo local")
                    onSaved?.invoke()
                }
                .onFailure { err ->
                    _events.emit("Error al guardar componente: ${err.message}")
                }
        }
    }

    fun duplicateAsCustom(id: String) {
        viewModelScope.launch {
            runCatching { repository.duplicateAsCustom(id) }
                .onSuccess { copy ->
                    if (copy != null) {
                        _events.emit("Copia personalizada creada: ${copy.name}")
                    }
                }
                .onFailure { err ->
                    _events.emit("Error al duplicar: ${err.message}")
                }
        }
    }

    fun deleteComponent(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteComponent(id) }
                .onSuccess { _events.emit("Componente eliminado del catálogo") }
                .onFailure { err -> _events.emit("Error al eliminar: ${err.message}") }
        }
    }

    fun updateFamilyAliases(family: ComponentFamily, aliasesCsv: String) {
        viewModelScope.launch {
            runCatching { repository.updateAliasesForFamily(family.name, aliasesCsv) }
                .onSuccess { _events.emit("Alias de búsqueda actualizados para ${family.shortLabel}") }
                .onFailure { err -> _events.emit("Error al actualizar alias: ${err.message}") }
        }
    }
}
