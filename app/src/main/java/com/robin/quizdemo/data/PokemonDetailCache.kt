package com.robin.quizdemo.data

import com.robin.quizdemo.data.model.AbilityEdgeDto
import com.robin.quizdemo.data.model.ColorNodeDto
import com.robin.quizdemo.data.model.PokemonDetail
import com.robin.quizdemo.data.model.SpeciesDto
import com.robin.quizdemo.data.model.SpeciesNodeDto

/**
 * 搜索结果中已包含详情页所需数据（名称、技能、颜色），
 * 搜索成功后按宝可梦 ID 缓存现成的 PokemonDetail，详情页命中即免二次请求。
 */
class PokemonDetailCache {

    private val cache = mutableMapOf<Int, PokemonDetail>()

    fun putFromSearch(items: List<SpeciesDto>) {
        items.forEach { species ->
            species.pokemons.forEach { pokemon ->
                cache[pokemon.id] = PokemonDetail(
                    id = pokemon.id,
                    name = pokemon.name,
                    pokemonspecy = SpeciesNodeDto(
                        pokemoncolor = ColorNodeDto(name = species.colorName),
                    ),
                    abilities = pokemon.pokemonabilities.map {
                        AbilityEdgeDto(ability = it.ability)
                    },
                )
            }
        }
    }

    fun get(id: Int): PokemonDetail? = cache[id]

    companion object {
        val shared = PokemonDetailCache()
    }
}
