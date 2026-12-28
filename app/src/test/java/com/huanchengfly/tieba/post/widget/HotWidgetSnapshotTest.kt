package com.huanchengfly.tieba.post.widget

import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.utils.BlockRules
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HotWidgetSnapshotTest {
    @Test
    fun discardsInvalidOrDuplicateEntriesAndRecoversFromInvalidCache() {
        val topic = HotWidgetEntry(7L, "  一行\n二行  ", 2)
        val loaded = HotWidgetSnapshot().replacing(listOf(topic, topic, topic.copy(id = -1), topic.copy(id = 8L, title = " ")), null)
        assertEquals(listOf(topic.copy(title = "一行 二行")), loaded.topics)
        assertEquals(loaded, HotWidgetSnapshot.decode(loaded.encode()))
        assertEquals(HotWidgetSnapshot(), HotWidgetSnapshot.decode("invalid"))
    }

    @Test
    fun hidesCachedRowsUntilRulesLoadAndAppliesLiveForumAndTitleRules() {
        val rules = BlockRules(listOf(
            Block(category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_FORUM_EXACT, keywords = Json.encodeToString(listOf("示例"))),
            Block(category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_KEYWORD, keywords = Json.encodeToString(listOf("广告"))),
        ))
        val snapshot = HotWidgetSnapshot(
            topics = listOf(HotWidgetEntry(5L, "广告词", 1), HotWidgetEntry(6L, "热议", 2)),
            threads = listOf(HotWidgetEntry(1L, "帖子", 1, "示例"), HotWidgetEntry(2L, "公告", 2, "测试")),
        )
        assertTrue(snapshot.filtered(null).threads.isEmpty())
        assertEquals(listOf(6L), snapshot.filtered(rules).topics.map { it.id })
        assertEquals(listOf(2L), snapshot.filtered(rules).threads.map { it.id })
    }
}
