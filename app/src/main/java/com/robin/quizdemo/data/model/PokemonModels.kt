package com.robin.quizdemo.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SpeciesDto(
    val id: Int,
    val name: String,
    @SerialName("capture_rate") val captureRate: Int = 0,
    val pokemoncolor: ColorNodeDto? = null,
    val pokemons: List<PokemonRefDto> = emptyList(),
) {
    val colorName: String? get() = pokemoncolor?.name
}

@Serializable
data class ColorNodeDto(val id: Int = 0, val name: String? = null)

@Serializable
data class PokemonRefDto(
    val id: Int,
    val name: String,
    val pokemonabilities: List<PokemonAbilityRefDto> = emptyList(),
)

@Serializable
data class PokemonAbilityRefDto(
    val id: Int = 0,
    val ability: AbilityNameDto,
)

data class SpeciesPage(
    val items: List<SpeciesDto>,
    val total: Int,
)

@Serializable
data class PokemonDetail(
    val id: Int,
    val name: String,
    val height: Int = 0,
    val weight: Int = 0,
    @SerialName("base_experience") val baseExperience: Int = 0,
    val pokemonspecy: SpeciesNodeDto? = null,
    @SerialName("pokemontypes") val types: List<TypeEdgeDto> = emptyList(),
    @SerialName("pokemonabilities") val abilities: List<AbilityEdgeDto> = emptyList(),
    @SerialName("pokemonstats") val stats: List<StatEdgeDto> = emptyList(),
) {
    val colorName: String? get() = pokemonspecy?.pokemoncolor?.name
}

@Serializable
data class SpeciesNodeDto(val pokemoncolor: ColorNodeDto? = null)

@Serializable
data class TypeEdgeDto(val type: TypeNameDto)

@Serializable
data class TypeNameDto(val name: String = "")

@Serializable
data class AbilityEdgeDto(val ability: AbilityNameDto)

@Serializable
data class AbilityNameDto(val name: String = "")

@Serializable
data class StatEdgeDto(
    @SerialName("base_stat") val baseStat: Int = 0,
    val stat: StatNameDto,
)

@Serializable
data class StatNameDto(val name: String = "")
