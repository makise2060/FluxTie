package com.huanchengfly.tieba.post.ui.page.main.explore.personalized

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.huanchengfly.tieba.post.api.models.protos.personalized.DislikeReason
import com.huanchengfly.tieba.post.api.models.protos.personalized.ThreadPersonalized
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThreadFeedbackMenuTest {
    @get:Rule
    val compose = createComposeRule()

    private val example = ThreadPersonalized(
        dislikeResource = listOf(
            DislikeReason(dislikeReason = "重复、旧闻", dislikeId = 3),
            DislikeReason(dislikeReason = "广告软文", dislikeId = 4),
            DislikeReason(dislikeReason = "屏蔽此吧", dislikeId = 7),
        ),
    ).wrapImmutable()

    @Test
    fun showsReasonsOnlyAfterOpeningAndSubmitsOnlyOnConfirmation() {
        val submissions = mutableListOf<List<Int>>()
        compose.setContent {
            TiebaLiteTheme {
                ThreadFeedbackMenu("示例", { _, _ -> error("不应触发屏蔽") }, example) { _, reasons ->
                    submissions.add(reasons.map { it.get { dislikeId } })
                }
            }
        }

        openMenu()
        compose.onNodeWithText("屏蔽：示例吧").assertIsDisplayed()
        compose.onNodeWithText("重复、旧闻").assertDoesNotExist()
        compose.onNodeWithText("提交反馈").assertDoesNotExist()
        compose.onNodeWithText("不感兴趣").performClick()
        compose.onNodeWithText("屏蔽：示例吧").assertDoesNotExist()
        compose.onNodeWithText("屏蔽此吧").assertDoesNotExist()
        compose.onNodeWithText("重复、旧闻").performClick().assertIsOn()
        compose.onNodeWithContentDescription("返回").performClick()
        compose.onNodeWithText("屏蔽：示例吧").assertIsDisplayed()
        compose.runOnIdle { assertTrue(submissions.isEmpty()) }

        compose.onNodeWithText("不感兴趣").performClick()
        compose.onNodeWithText("重复、旧闻").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("广告软文").performClick().assertIsOn()
        compose.runOnIdle { assertTrue(submissions.isEmpty()) }
        compose.onNodeWithText("提交反馈").performClick()
        compose.runOnIdle { assertEquals(listOf(listOf(3, 4)), submissions) }
        openMenu()
        compose.onNodeWithText("重复、旧闻").assertDoesNotExist()
    }

    @Test
    fun blockUsesExistingCallbackAndOnlyTheForumReason() {
        var blockedForum: String? = null
        var reportedReasons: List<Int>? = null
        var serverFeedback: (() -> Unit)? = null
        compose.setContent {
            TiebaLiteTheme {
                ThreadFeedbackMenu("示例", { forum, feedback ->
                    blockedForum = forum
                    serverFeedback = feedback
                }, example) { _, reasons -> reportedReasons = reasons.map { it.get { dislikeId } } }
            }
        }

        openMenu()
        compose.onNodeWithText("屏蔽：示例吧").performClick()
        compose.runOnIdle {
            assertEquals("示例", blockedForum)
            assertNull(reportedReasons)
            checkNotNull(serverFeedback).invoke()
            assertEquals(listOf(7), reportedReasons)
        }
    }

    @Test
    fun followedThreadsOnlyOfferBlock() {
        compose.setContent { TiebaLiteTheme { ThreadFeedbackMenu("示例", { _, _ -> }) } }

        openMenu()
        compose.onNodeWithText("屏蔽：示例吧").assertIsDisplayed()
        compose.onNodeWithText("不感兴趣").assertDoesNotExist()
    }

    private fun openMenu() {
        compose.onNodeWithContentDescription("帖子操作").performClick()
    }
}
