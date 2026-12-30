package com.robin.quizdemo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.robin.quizdemo.data.PokemonDataSource
import com.robin.quizdemo.data.PokemonDetailCache
import com.robin.quizdemo.data.PokemonRepository
import com.robin.quizdemo.data.model.SpeciesDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MS = 400L

@OptIn(FlowPreview::class)
class SearchViewModel(
    private val dataSource: PokemonDataSource = PokemonRepository,
    private val detailCache: PokemonDetailCache = PokemonDetailCache.shared,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        viewModelScope.launch {
            _query
                .debounce(SEARCH_DEBOUNCE_MS)
                .distinctUntilChanged()
                .collect { q ->
                    if (q.isBlank()) {
                        searchJob?.cancel()
                        loadMoreJob?.cancel()
                        _state.value = SearchUiState()
                    } else {
                        loadFirstPage(q.trim())
                    }
                }
        }
    }

    fun onQueryChanged(value: String) {
        _query.value = value
    }

    fun retry() {
        loadFirstPage(_query.value.trim())
    }

    fun loadMore() {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || current.error != null) return
        if (!current.hasMore || current.searchedQuery.isEmpty()) return

        val expectedQuery = current.searchedQuery
        _state.update { it.copy(isLoadingMore = true) }

        loadMoreJob = viewModelScope.launch {
            try {
                val page = dataSource.searchSpecies(expectedQuery, current.results.size)
                _state.update { state ->
                    if (state.searchedQuery != expectedQuery) return@update state
                    detailCache.putFromSearch(page.items)
                    state.copy(
                        isLoadingMore = false,
                        moreError = null,
                        results = state.results + page.items,
                        total = page.total,
                        hasMore = state.results.size + page.items.size < page.total,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { state ->
                    if (state.searchedQuery != expectedQuery) return@update state
                    state.copy(isLoadingMore = false, moreError = e.message ?: "加载更多失败")
                }
            }
        }
    }

    fun retryMore() = loadMore()

    private fun loadFirstPage(keyword: String) {
        // 新请求优先：取消前一次未完成的首页搜索与加载更多
        searchJob?.cancel()
        loadMoreJob?.cancel()
        _state.value = SearchUiState(searchedQuery = keyword, isLoading = true)

        searchJob = viewModelScope.launch {
            try {
                val page = dataSource.searchSpecies(keyword, offset = 0)
                if (keyword != _query.value.trim()) return@launch
                detailCache.putFromSearch(page.items)
                _state.value = SearchUiState(
                    searchedQuery = keyword,
                    results = page.items,
                    total = page.total,
                    hasMore = page.items.size < page.total,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (keyword != _query.value.trim()) return@launch
                _state.value = SearchUiState(searchedQuery = keyword, error = e.message ?: "加载失败")
            }
        }
    }
}

data class SearchUiState(
    val searchedQuery: String = "",
    val results: List<SpeciesDto> = emptyList(),
    val total: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
    val moreError: String? = null,
)
