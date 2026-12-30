package com.robin.quizdemo.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class PokemonColorsTest {

    @Test
    fun `pokeDisplayName按连字符拆分并大写首字母`() {
        assertEquals("Pikachu", "pikachu".pokeDisplayName())
        assertEquals("Pikachu Rock Star", "pikachu-rock-star".pokeDisplayName())
        assertEquals("Ho Oh", "ho-oh".pokeDisplayName())
    }

    @Test
    fun `pokemonSpeciesColor映射已知颜色并对未知颜色回退`() {
        assertEquals(Color(0xFFF87171), pokemonSpeciesColor("red"))
        assertEquals(Color(0xFFFDE047), pokemonSpeciesColor("yellow"))
        assertEquals(Color(0xFF4ADE80), pokemonSpeciesColor("green"))
        assertEquals(Color(0xFF94A3B8), pokemonSpeciesColor("not-a-color"))
        assertEquals(Color(0xFF94A3B8), pokemonSpeciesColor(null))
    }

    @Test
    fun `textColorOn浅色背景取深色文字深色背景取白色`() {
        assertEquals(Color(0xFF1F2937), textColorOn(Color(0xFFFDE047)))
        assertEquals(Color(0xFF1F2937), textColorOn(Color(0xFFF8FAFC)))
        assertEquals(Color.White, textColorOn(Color(0xFF3730A3)))
        assertEquals(Color.White, textColorOn(Color(0xFF4B5563)))
    }
}
