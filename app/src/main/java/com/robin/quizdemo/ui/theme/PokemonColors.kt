package com.robin.quizdemo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// pokemon_v2_pokemoncolor.name -> background color for list items
private val SpeciesColorMap = mapOf(
    "black" to Color(0xFF4B5563),
    "blue" to Color(0xFF60A5FA),
    "brown" to Color(0xFFB45309),
    "green" to Color(0xFF4ADE80),
    "gray" to Color(0xFFD1D5DB),
    "pink" to Color(0xFFF9A8D4),
    "purple" to Color(0xFFA78BFA),
    "red" to Color(0xFFF87171),
    "white" to Color(0xFFF8FAFC),
    "yellow" to Color(0xFFFDE047),
)

fun pokemonSpeciesColor(colorName: String?): Color =
    SpeciesColorMap[colorName] ?: Color(0xFF94A3B8)

fun textColorOn(background: Color): Color =
    if (background.luminance() > 0.5f) Color(0xFF1F2937) else Color.White

fun String.pokeDisplayName(): String =
    split('-').joinToString(" ") { part ->
        part.replaceFirstChar { it.uppercase() }
    }
