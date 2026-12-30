package com.robin.quizdemo.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.robin.quizdemo.data.FakePokemonDataSource
import com.robin.quizdemo.data.PokemonDetailCache
import com.robin.quizdemo.data.model.AbilityNameDto
import com.robin.quizdemo.data.model.ColorNodeDto
import com.robin.quizdemo.data.model.PokemonAbilityRefDto
import com.robin.quizdemo.data.model.PokemonRefDto
import com.robin.quizdemo.data.model.SpeciesDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    private fun runDetailViewModelTest(
        block: suspend TestScope.(FakePokemonDataSource, PokemonDetailCache, DetailViewModel) -> Unit,
    ): Unit = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val fake = FakePokemonDataSource()
        val cache = PokemonDetailCache()
        val vm = DetailViewModel(fake, cache)
        try {
            block(fake, cache, vm)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `加载成功返回Success状态`() = runDetailViewModelTest { fake, _, vm ->
        vm.load(25)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is DetailUiState.Success)
        assertEquals(listOf(25), fake.detailCalls)
        assertEquals(25, (state as DetailUiState.Success).detail.id)
    }

    @Test
    fun `加载失败返回Error状态`() = runDetailViewModelTest { fake, _, vm ->
        fake.detailError = IOException("未找到该宝可梦")

        vm.load(999)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is DetailUiState.Error)
        assertEquals("未找到该宝可梦", (state as DetailUiState.Error).message)
    }

    @Test
    fun `缓存命中时不发起网络请求`() = runDetailViewModelTest { fake, cache, vm ->
        cache.putFromSearch(
            listOf(
                SpeciesDto(
                    id = 1,
                    name = "pikachu",
                    captureRate = 190,
                    pokemoncolor = ColorNodeDto(name = "yellow"),
                    pokemons = listOf(
                        PokemonRefDto(
                            id = 25,
                            name = "pikachu",
                            pokemonabilities = listOf(
                                PokemonAbilityRefDto(id = 1, ability = AbilityNameDto(name = "static")),
                            ),
                        ),
                    ),
                ),
            ),
        )
        fake.detailError = IOException("不应发起网络请求")

        vm.load(25)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is DetailUiState.Success)
        assertEquals(0, fake.detailCalls.size)
        val detail = (state as DetailUiState.Success).detail
        assertEquals(25, detail.id)
        assertEquals("yellow", detail.colorName)
        assertEquals("static", detail.abilities.first().ability.name)
    }

    @Test
    fun `缓存未命中时回退网络请求`() = runDetailViewModelTest { fake, cache, vm ->
        cache.putFromSearch(
            listOf(
                SpeciesDto(
                    id = 1,
                    name = "pikachu",
                    pokemons = listOf(PokemonRefDto(id = 25, name = "pikachu")),
                ),
            ),
        )

        vm.load(26)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is DetailUiState.Success)
        assertEquals(listOf(26), fake.detailCalls)
        assertEquals(26, (state as DetailUiState.Success).detail.id)
    }
}
