package com.robin.quizdemo.data

import com.robin.quizdemo.data.model.PokemonDetail
import com.robin.quizdemo.data.model.SpeciesPage
import com.robin.quizdemo.data.remote.PokeApi

interface PokemonDataSource {
    suspend fun searchSpecies(query: String, offset: Int): SpeciesPage
    suspend fun getPokemon(id: Int): PokemonDetail
}

object PokemonRepository : PokemonDataSource {

    const val PAGE_SIZE = 20

    override suspend fun searchSpecies(query: String, offset: Int): SpeciesPage {
        val keyword = query.trim()
        require(keyword.isNotEmpty()) { "搜索关键词不能为空" }
        return PokeApi.searchSpecies(
            namePattern = "%$keyword%",
            limit = PAGE_SIZE,
            offset = offset,
        )
    }

    override suspend fun getPokemon(id: Int): PokemonDetail = PokeApi.getPokemon(id)
}
