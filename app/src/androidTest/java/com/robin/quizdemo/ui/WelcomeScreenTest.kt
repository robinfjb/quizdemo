package com.robin.quizdemo.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.robin.quizdemo.ui.screens.WelcomeScreen
import com.robin.quizdemo.ui.theme.QuizDemoTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WelcomeScreenTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun 点击任意位置跳过并回调onFinished() {
        var finished = false
        rule.setContent {
            QuizDemoTheme {
                WelcomeScreen(onFinished = { finished = true })
            }
        }
        rule.waitForIdle()
        assertFalse(finished)

        rule.onNodeWithText("点击任意位置跳过").performClick()
        rule.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun 到达时长后自动回调onFinished() {
        var finished = false
        rule.mainClock.autoAdvance = false
        rule.setContent {
            QuizDemoTheme {
                WelcomeScreen(onFinished = { finished = true })
            }
        }
        rule.waitForIdle()
        assertFalse(finished)

        rule.mainClock.advanceTimeBy(2_800)
        rule.waitForIdle()
        assertTrue(finished)
    }
}
