package com.arkai.aria.ui.audit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.db.dao.AuditLogDao
import com.arkai.aria.data.db.entities.AuditLogEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * AuditLogViewModel — Provides filtered, searchable audit trail.
 *
 * The audit log is ARIA's transparency layer — every action taken
 * by the agent is recorded with full reasoning chains, tool calls,
 * and outcomes. Users can filter by category and search by keyword.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AuditLogViewModel @Inject constructor(
    private val auditLogDao: AuditLogDao,
) : ViewModel() {

    /** Available filter categories. */
    val categories = listOf("all", "automation", "communication", "device", "calendar", "health", "search")

    private val _selectedCategory = MutableStateFlow("all")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** Filtered audit log entries — reacts to category and search changes. */
    val entries: StateFlow<List<AuditLogEntity>> = combine(
        _selectedCategory,
        _searchQuery,
    ) { category, query ->
        category to query
    }.flatMapLatest { (category, query) ->
        when {
            category == "all" && query.isBlank() -> auditLogDao.getAll()
            category == "all" -> auditLogDao.search("%$query%")
            query.isBlank() -> auditLogDao.getByCategory(category)
            else -> auditLogDao.searchInCategory(category, "%$query%")
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearFilters() {
        _selectedCategory.value = "all"
        _searchQuery.value = ""
    }
}
