package com.robin.quizdemo

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class MainActivityNavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun 启动先展示欢迎页() {
        rule.waitForIdle()
        rule.onNodeWithText("点击任意位置跳过").assertExists()
    }

    @Test
    fun 点击欢迎页后进入搜索页() {
        rule.waitForIdle()
        rule.onNodeWithText("点击任意位置跳过").performClick()

        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("输入名称模糊搜索宝可梦物种")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        rule.onNodeWithText("搜索").assertExists()
        rule.onNodeWithText("输入宝可梦名称开始搜索").assertExists()
    }
}
