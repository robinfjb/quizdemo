package com.robin.quizdemo.data

import com.robin.quizdemo.data.model.AbilityNameDto
import com.robin.quizdemo.data.model.ColorNodeDto
import com.robin.quizdemo.data.model.PokemonAbilityRefDto
import com.robin.quizdemo.data.model.PokemonDetail
import com.robin.quizdemo.data.model.PokemonRefDto
import com.robin.quizdemo.data.model.SpeciesDto
import com.robin.quizdemo.data.model.SpeciesPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

class FakePokemonDataSource : PokemonDataSource {

    val searchCalls = mutableListOf<Pair<String, Int>>()
    val detailCalls = mutableListOf<Int>()
    var searchError: Exception? = null
    var detailError: Exception? = null
    var total = 3
    var searchDelayMs: Long = 0

    var cancelledSearches = 0
        private set

    override suspend fun searchSpecies(query: String, offset: Int): SpeciesPage {
        searchCalls += query to offset
        try {
            if (searchDelayMs > 0) delay(searchDelayMs)
        } catch (e: CancellationException) {
            cancelledSearches++
            throw e
        }
        searchError?.let { throw it }
        val items = if (offset == 0) {
            listOf(
                species(1, "pikachu", 25),
                species(2, "pichu", 172),
            )
        } else {
            listOf(species(3, "pikachu-gmax", 10190))
        }
        return SpeciesPage(items = items, total = total)
    }

    override suspend fun getPokemon(id: Int): PokemonDetail {
        detailCalls += id
        detailError?.let { throw it }
        return PokemonDetail(id = id, name = "pikachu")
    }

    private fun species(id: Int, name: String, pokemonId: Int) = SpeciesDto(
        id = id,
        name = name,
        captureRate = 190,
        pokemoncolor = ColorNodeDto(id = id, name = "yellow"),
        pokemons = listOf(
            PokemonRefDto(
                id = pokemonId,
                name = name,
                pokemonabilities = listOf(
                    PokemonAbilityRefDto(id = pokemonId, ability = AbilityNameDto(name = "static")),
                ),
            ),
        ),
    )
}
