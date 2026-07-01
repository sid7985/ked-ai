package com.arkai.aria.ui.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.db.dao.ContentIndexDao
import com.arkai.aria.data.db.entities.ContentIndexEntity
import com.arkai.aria.search.ContentIndexer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * MemoryViewModel — ARIA's knowledge graph / memory view.
 *
 * Shows the user what ARIA knows about them:
 * - Indexed contacts and relationships
 * - Known apps and usage patterns
 * - Conversation memory facts
 * - Search capability across all indexed content
 */
@HiltViewModel
class MemoryViewModel @Inject constructor(
    private val contentIndexer: ContentIndexer,
    private val contentIndexDao: ContentIndexDao,
) : ViewModel() {

    data class MemoryStats(
        val contactCount: Int = 0,
        val appCount: Int = 0,
        val totalEntries: Int = 0,
        val isLoading: Boolean = true,
    )

    private val _stats = MutableStateFlow(MemoryStats())
    val stats: StateFlow<MemoryStats> = _stats.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<ContentIndexEntity>>(emptyList())
    val searchResults: StateFlow<List<ContentIndexEntity>> = _searchResults.asStateFlow()

    /** Category filter for browsing. */
    val categories = listOf("all", "contact", "contact_email", "app")

    private val _selectedCategory = MutableStateFlow("all")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    init {
        loadStats()
    }

    fun search(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = if (query.isBlank()) {
                emptyList()
            } else {
                contentIndexer.search(query)
            }
        }
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun reindex() {
        viewModelScope.launch {
            _stats.value = _stats.value.copy(isLoading = true)
            contentIndexer.reindexAll()
            loadStats()
        }
    }

    private fun loadStats() {
        viewModelScope.launch {
            try {
                val statsMap = contentIndexer.getStats()
                _stats.value = MemoryStats(
                    contactCount = (statsMap["contact"] ?: 0) + (statsMap["contact_email"] ?: 0),
                    appCount = statsMap["app"] ?: 0,
                    totalEntries = statsMap.values.sum(),
                    isLoading = false,
                )
            } catch (e: Exception) {
                _stats.value = _stats.value.copy(isLoading = false)
            }
        }
    }
}
