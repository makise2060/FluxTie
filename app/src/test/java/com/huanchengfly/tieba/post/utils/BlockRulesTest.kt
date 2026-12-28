package com.huanchengfly.tieba.post.utils

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.models.database.Block
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockRulesTest {
    @Test
    fun forumActionConsumesOnlyServerReasonsForTheSameForum() {
        assertTrue(isForumDislikeReason("屏蔽「Steam」吧", "Steam"))
        assertTrue(isForumDislikeReason("屏蔽：steam吧", "Steam"))
        assertTrue(isForumDislikeReason("屏蔽此吧", "Steam"))
        assertFalse(isForumDislikeReason("屏蔽 Steam Deck 吧", "Steam"))
        assertFalse(isForumDislikeReason("屏蔽作者", "Steam"))
        assertFalse(isForumDislikeReason("不感兴趣", "Steam"))
        assertFalse(isForumDislikeReason("屏蔽此吧", ""))
    }

    @Test
    fun enhancedBlockPromptIsOnlyClaimedOnceAndNotShownWhenEnabled() {
        val fresh = mutablePreferencesOf()
        assertTrue(fresh.claimForumBlockHint())
        assertFalse(fresh.claimForumBlockHint())

        val enabled = mutablePreferencesOf(hideBlockedContentKey to true)
        assertFalse(enabled.claimForumBlockHint())
        enabled[hideBlockedContentKey] = false
        assertTrue(enabled.claimForumBlockHint())
    }

    @Test
    fun exactForumBlockDoesNotMatchLongerNamesOrTitles() {
        val snapshot = BlockRules(listOf(rule("Steam", Block.TYPE_FORUM_EXACT)))
        assertNotNull(snapshot.forumMatch(" steam "))
        assertNull(snapshot.forumMatch("Steam Deck"))
        assertNull(snapshot.threadMatch(ThreadInfo(title = "Steam", forumName = "游戏")))
    }

    @Test
    fun forumKeywordsAndRegexAreScopedToTheForumName() {
        val snapshot = BlockRules(listOf(rule("油田"), rule("^保安[0-9]+$", regex = true)))
        assertEquals("油田", snapshot.forumMatch("辽宁油田")?.expression)
        assertEquals("油田", snapshot.forumMatch("内蒙油田")?.expression)
        assertTrue(snapshot.forumMatch("保安2")?.isRegex == true)
        assertNull(snapshot.forumMatch("某保安2"))
        assertNull(snapshot.forumMatch(""))
        assertNull(snapshot.keywordMatch("辽宁油田"))
    }

    @Test
    fun allowlistWinsWithinItsScope() {
        val snapshot = BlockRules(listOf(
            rule("油田"),
            rule("辽宁油田", Block.TYPE_FORUM_EXACT, category = Block.CATEGORY_WHITE_LIST),
            rule("广告", Block.TYPE_KEYWORD),
        ))
        assertNull(snapshot.forumMatch("辽宁油田"))
        assertNotNull(snapshot.forumMatch("内蒙油田"))
        assertNotNull(snapshot.keywordMatch("辽宁油田广告"))
    }

    @Test
    fun invalidRegexAndMalformedLegacyRulesAreIgnored() {
        val invalid = rule("[", regex = true)
        val malformed = rule("油田").copy(keywords = "not-json")
        assertFalse(invalid.isValidRule())
        assertFalse(malformed.isValidRule())
        assertNull(BlockRules(listOf(invalid, malformed)).forumMatch("辽宁油田"))
    }

    @Test
    fun forumNameFallsBackToTheThreadField() {
        assertEquals("关联吧", ThreadInfo(forumName = "备用吧", forumInfo = SimpleForum(name = "关联吧")).forumNameForBlock())
        assertEquals("备用吧", ThreadInfo(forumName = "备用吧", forumInfo = SimpleForum()).forumNameForBlock())
        assertEquals("备用吧", ThreadInfo(forumName = "备用吧").forumNameForBlock())
    }

    @Test
    fun duplicateUsersUseStableIdAndKeepAllowlistDistinct() {
        val block = Block(category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_USER, username = "旧名字", uid = "42")
        assertTrue(block.sameRule(block.copy(id = 123, username = "新名字")))
        assertFalse(block.sameRule(block.copy(uid = "43")))
        assertFalse(block.sameRule(block.copy(category = Block.CATEGORY_WHITE_LIST)))
        assertFalse(block.sameRule(rule("42", Block.TYPE_KEYWORD)))
        val snapshot = BlockRules(listOf(block))
        assertNotNull(snapshot.userMatch(42, "新名字"))
        assertNull(snapshot.userMatch(43, "旧名字"))
        assertNull(snapshot.userMatch(0, null))
    }

    @Test
    fun backupPreservesRuleSemanticsWithoutDatabaseIds() {
        val original = listOf(
            rule("油田"),
            rule("辽宁油田", Block.TYPE_FORUM_EXACT, category = Block.CATEGORY_WHITE_LIST),
            rule("^保安.+$", regex = true),
            rule("广告", Block.TYPE_KEYWORD),
            Block(id = 15, category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_USER, uid = "42", username = "测试用户"),
        )
        val backup = BlockBackup.encode(original)
        val restored = BlockBackup.decode(backup.inputStream())
        assertEquals(original.size, restored.size)
        assertTrue(original.zip(restored).all { (before, after) -> after.id == 0L && before.sameRule(after) })
        assertNull(BlockRules(restored).forumMatch("辽宁油田"))
        assertNotNull(BlockRules(restored).forumMatch("东部油田"))
        assertFalse(Json.parseToJsonElement(backup.decodeToString()).toString().contains(Char(34).toString() + "id" + Char(34)))
    }

    @Test
    fun backupRejectsUnknownVersionsOversizedFilesAndInvalidRules() {
        val wrongVersion = """{"version":2,"rules":[]}"""
        val wrongRegex = """{"version":1,"rules":[{"category":10,"type":2,"expressions":["["],"regex":true}]}"""
        val unrelatedData = """{"version":1,"rules":[],"userCredentials":[]}"""
        listOf(wrongVersion, wrongRegex, unrelatedData).forEach { text ->
            assertTrue(runCatching { BlockBackup.decode(text.byteInputStream()) }.isFailure)
        }
        assertTrue(runCatching { BlockBackup.decode(ByteArray(524_289).inputStream()) }.isFailure)
    }

    private fun rule(
        expression: String,
        type: Int = Block.TYPE_FORUM,
        regex: Boolean = false,
        category: Int = Block.CATEGORY_BLACK_LIST,
    ) = Block(category = category, type = type, keywords = Json.encodeToString(listOf(expression)), isRegex = regex)
}
