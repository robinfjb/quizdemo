package com.robin.quizdemo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.robin.quizdemo.data.PokemonDataSource
import com.robin.quizdemo.data.PokemonDetailCache
import com.robin.quizdemo.data.PokemonRepository
import com.robin.quizdemo.data.model.PokemonDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailViewModel(
    private val dataSource: PokemonDataSource = PokemonRepository,
    private val detailCache: PokemonDetailCache = PokemonDetailCache.shared,
) : ViewModel() {

    private val _state = MutableStateFlow<DetailUiState>(DetailUiState.Idle)
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    fun load(pokemonId: Int) {
        // 搜索结果已携带详情所需数据，命中缓存则无需再次请求
        val cached = detailCache.get(pokemonId)
        if (cached != null) {
            _state.value = DetailUiState.Success(cached)
            return
        }
        viewModelScope.launch {
            _state.value = DetailUiState.Loading
            runCatching { dataSource.getPokemon(pokemonId) }
                .onSuccess { _state.value = DetailUiState.Success(it) }
                .onFailure { e -> _state.value = DetailUiState.Error(e.message ?: "加载失败") }
        }
    }
}

sealed interface DetailUiState {
    data object Idle : DetailUiState
    data object Loading : DetailUiState
    data class Error(val message: String) : DetailUiState
    data class Success(val detail: PokemonDetail) : DetailUiState
}
