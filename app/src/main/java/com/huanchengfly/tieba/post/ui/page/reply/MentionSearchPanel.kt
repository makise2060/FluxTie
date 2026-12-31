package com.huanchengfly.tieba.post.ui.page.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * 回复面板内置「搜索人 & @人」面板：
 * - 空输入时优先展示「本帖参与」与「我的关注」（零延迟点选）
 * - 输入关键词 350ms 防抖调用 `/mo/q/search/user` 搜索全站吧友
 */
@Composable
internal fun MentionSearchPanel(
    threadId: Long,
    replyUserName: String?,
    replyUserPortrait: String?,
    onSelect: (MentionCandidate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val haptic = LocalHapticFeedback.current
    val uid = AccountUtil.LocalAccount.current?.uid
    var keyword by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<MentionCandidate>>(emptyList()) }
    var followingList by remember { mutableStateOf<List<MentionCandidate>>(emptyList()) }

    val threadCandidates = remember(threadId, replyUserName, replyUserPortrait) {
        val cached = ThreadParticipantsCache.get(threadId)
        val extra = replyUserName?.takeIf { it.isNotBlank() }?.let {
            MentionCandidate(name = it, showName = it, portrait = replyUserPortrait.orEmpty())
        }
        buildList {
            if (extra != null) add(extra)
            cached.forEach { item ->
                if (none { it.insertName.equals(item.insertName, ignoreCase = true) }) add(item)
            }
        }
    }

    // 预拉取当前账号前一页关注人列表，供未输入关键词时快速点选
    LaunchedEffect(uid) {
        val uidLong = uid?.toLongOrNull() ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                TiebaApi.getInstance().followListFlow(uid = uidLong, page = 1).first()
                    .followList.orEmpty()
                    .mapNotNull { u ->
                        val name = u.name.orEmpty()
                        val show = u.nameShow.orEmpty().ifBlank { name }
                        if (name.isBlank() && show.isBlank()) null
                        else MentionCandidate(
                            uid = u.id,
                            name = name.ifBlank { show },
                            showName = show,
                            portrait = u.portrait.orEmpty(),
                            intro = u.intro.orEmpty(),
                        )
                    }
                    .take(20)
            }.getOrDefault(emptyList())
        }
        followingList = loaded
    }

    // 输入关键词防抖搜索全站用户
    LaunchedEffect(keyword) {
        val q = keyword.trim()
        if (q.isEmpty()) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(350L)
        val found = withContext(Dispatchers.IO) {
            runCatching {
                val bean = TiebaApi.getInstance().searchUserFlow(q).first()
                val seen = LinkedHashSet<String>()
                buildList {
                    fun push(
                        id: String?,
                        name: String?,
                        showNickname: String?,
                        userNickname: String?,
                        portrait: String?,
                        intro: String?,
                    ) {
                        val rawName = name.orEmpty().trim()
                        val display = showNickname.orEmpty().ifBlank { userNickname.orEmpty() }.ifBlank { rawName }
                        if (display.isBlank()) return
                        val key = (id?.takeIf { it.isNotBlank() } ?: rawName.ifBlank { display }).lowercase()
                        if (!seen.add(key)) return
                        add(
                            MentionCandidate(
                                uid = id?.toLongOrNull() ?: 0L,
                                name = rawName.ifBlank { display },
                                showName = display,
                                portrait = portrait.orEmpty(),
                                intro = intro.orEmpty(),
                            )
                        )
                    }
                    bean.data?.exactMatch?.let { u ->
                        push(u.id, u.name, u.showNickname, u.userNickname, u.portrait, u.intro)
                    }
                    bean.data?.fuzzyMatch.orEmpty().forEach { u ->
                        push(u.id, u.name, u.showNickname, u.userNickname, u.portrait, u.intro)
                    }
                }.take(24)
            }.getOrDefault(emptyList())
        }
        searchResults = found
        isSearching = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 搜索框
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.chip)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AlternateEmail,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (keyword.isEmpty()) {
                    Text(
                        text = stringResource(R.string.reply_mention_search_hint),
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.text, fontSize = 14.sp),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (keyword.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { keyword = "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = stringResource(R.string.button_clear),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        val trimmed = keyword.trim()
        if (trimmed.isNotEmpty()) {
            when {
                isSearching -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary,
                            )
                            Text(
                                text = stringResource(R.string.reply_mention_searching),
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
                searchResults.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.reply_mention_empty),
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        item(key = "header_search") {
                            MentionSectionLabel(stringResource(R.string.reply_mention_search_section))
                        }
                        items(searchResults, key = { "search_${it.uid}_${it.insertName}" }) { candidate ->
                            MentionCandidateRow(candidate) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(candidate)
                            }
                        }
                    }
                }
            }
        } else if (threadCandidates.isEmpty() && followingList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.reply_mention_idle_hint),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                )
            }
        } else {
            val threadKeys = remember(threadCandidates) {
                threadCandidates.map { it.insertName.lowercase() }.toSet()
            }
            val uniqueFollowing = remember(followingList, threadKeys) {
                followingList.filterNot { it.insertName.lowercase() in threadKeys }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (threadCandidates.isNotEmpty()) {
                    item(key = "header_thread") {
                        MentionSectionLabel(stringResource(R.string.reply_mention_thread_section))
                    }
                    items(threadCandidates, key = { "thread_${it.uid}_${it.insertName}" }) { candidate ->
                        MentionCandidateRow(candidate) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(candidate)
                        }
                    }
                }
                if (uniqueFollowing.isNotEmpty()) {
                    item(key = "header_following") {
                        Spacer(Modifier.height(4.dp))
                        MentionSectionLabel(stringResource(R.string.reply_mention_following_section))
                    }
                    items(uniqueFollowing, key = { "follow_${it.uid}_${it.insertName}" }) { candidate ->
                        MentionCandidateRow(candidate) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(candidate)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MentionSectionLabel(text: String) {
    Text(
        text = text,
        color = ExtendedTheme.colors.textSecondary,
        style = MaterialTheme.typography.caption,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
private fun MentionCandidateRow(
    candidate: MentionCandidate,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (candidate.portrait.isNotBlank()) {
            Avatar(
                data = StringUtil.getAvatarUrl(candidate.portrait),
                size = 34.dp,
                contentDescription = candidate.displayName,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = candidate.displayName.take(1),
                    color = colors.onPrimaryContainer,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = candidate.displayName,
                color = colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (candidate.intro.isNotBlank()) {
                Text(
                    text = candidate.intro,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
