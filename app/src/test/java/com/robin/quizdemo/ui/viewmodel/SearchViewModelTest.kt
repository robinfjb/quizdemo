package com.robin.quizdemo.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.robin.quizdemo.data.FakePokemonDataSource
import com.robin.quizdemo.data.PokemonDetailCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModelTest {

    // debounce 流是无限协程，测试结束必须取消 viewModelScope，
    // 否则残留协程在 resetMain 后会触发 Main dispatcher 初始化异常
    private fun runSearchViewModelTest(
        block: suspend TestScope.(FakePokemonDataSource, SearchViewModel, PokemonDetailCache) -> Unit,
    ): Unit = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val fake = FakePokemonDataSource()
        val cache = PokemonDetailCache()
        val vm = SearchViewModel(fake, cache)
        try {
            block(fake, vm, cache)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `去抖时间内不触发搜索`() = runSearchViewModelTest { fake, vm, _ ->
        vm.onQueryChanged("pika")
        advanceTimeBy(399)

        assertTrue(vm.state.value.results.isEmpty())
        assertEquals(0, fake.searchCalls.size)
    }

    @Test
    fun `去抖结束后执行搜索并填充结果`() = runSearchViewModelTest { fake, vm, _ ->
        vm.onQueryChanged("pika")
        advanceUntilIdle()

        assertEquals(listOf("pika" to 0), fake.searchCalls)
        assertEquals("pika", vm.state.value.searchedQuery)
        assertEquals(2, vm.state.value.results.size)
        assertEquals(3, vm.state.value.total)
        assertTrue(vm.state.value.hasMore)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `快速连续输入只触发一次搜索`() = runSearchViewModelTest { fake, vm, _ ->
        vm.onQueryChanged("p")
        advanceTimeBy(100)
        vm.onQueryChanged("pi")
        advanceTimeBy(100)
        vm.onQueryChanged("pika")
        advanceUntilIdle()

        assertEquals(1, fake.searchCalls.size)
        assertEquals("pika", vm.state.value.searchedQuery)
    }

    @Test
    fun `空白输入清空搜索状态`() = runSearchViewModelTest { fake, vm, _ ->
        vm.onQueryChanged("pika")
        advanceUntilIdle()

        vm.onQueryChanged("")
        advanceUntilIdle()

        assertTrue(vm.state.value.results.isEmpty())
        assertTrue(vm.state.value.searchedQuery.isEmpty())
        assertNull(vm.state.value.error)
    }

    @Test
    fun `加载更多追加下一页并在取完时关闭hasMore`() = runSearchViewModelTest { fake, vm, _ ->
        vm.onQueryChanged("pika")
        advanceUntilIdle()

        vm.loadMore()
        advanceUntilIdle()

        assertEquals(3, vm.state.value.results.size)
        assertEquals(3, vm.state.value.total)
        assertFalse(vm.state.value.hasMore)
        assertEquals(listOf("pika" to 0, "pika" to 2), fake.searchCalls)
    }

    @Test
    fun `搜索成功后填充详情缓存`() = runSearchViewModelTest { fake, vm, cache ->
        vm.onQueryChanged("pika")
        advanceUntilIdle()

        val cached = cache.get(25)
        assertEquals(25, cached?.id)
        assertEquals("static", cached?.abilities?.first()?.ability?.name)
        assertEquals("yellow", cached?.colorName)
    }

    @Test
    fun `首页搜索失败进入错误状态且重试后恢复`() = runSearchViewModelTest { fake, vm, _ ->
        fake.searchError = IOException("网络错误")

        vm.onQueryChanged("pika")
        advanceUntilIdle()

        assertEquals("网络错误", vm.state.value.error)
        assertTrue(vm.state.value.results.isEmpty())

        fake.searchError = null
        vm.retry()
        advanceUntilIdle()

        assertEquals(2, vm.state.value.results.size)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `加载更多失败保留已有结果且重试后恢复`() = runSearchViewModelTest { fake, vm, _ ->
        vm.onQueryChanged("pika")
        advanceUntilIdle()
        assertEquals(2, vm.state.value.results.size)

        fake.searchError = IOException("加载更多失败")
        vm.loadMore()
        advanceUntilIdle()

        assertEquals(2, vm.state.value.results.size)
        assertEquals("加载更多失败", vm.state.value.moreError)

        fake.searchError = null
        vm.retryMore()
        advanceUntilIdle()

        assertEquals(3, vm.state.value.results.size)
        assertNull(vm.state.value.moreError)
    }

    @Test
    fun `新查询会取消前一次未完成的搜索`() = runSearchViewModelTest { fake, vm, _ ->
        fake.searchDelayMs = 5_000
        vm.onQueryChanged("pika")
        advanceTimeBy(500)
        assertEquals(1, fake.searchCalls.size)

        vm.onQueryChanged("char")
        fake.searchDelayMs = 0
        advanceUntilIdle()

        assertEquals(1, fake.cancelledSearches)
        assertEquals("char", vm.state.value.searchedQuery)
        assertEquals(2, vm.state.value.results.size)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `新搜索会取消未完成的加载更多`() = runSearchViewModelTest { fake, vm, _ ->
        fake.searchDelayMs = 0
        vm.onQueryChanged("pika")
        advanceUntilIdle()
        assertEquals(2, vm.state.value.results.size)

        fake.searchDelayMs = 5_000
        vm.loadMore()
        runCurrent()
        assertEquals(2, fake.searchCalls.size)

        fake.searchDelayMs = 0
        vm.onQueryChanged("char")
        advanceUntilIdle()

        assertEquals(1, fake.cancelledSearches)
        assertEquals("char", vm.state.value.searchedQuery)
        assertEquals(2, vm.state.value.results.size)
        assertFalse(vm.state.value.isLoadingMore)
    }
}
