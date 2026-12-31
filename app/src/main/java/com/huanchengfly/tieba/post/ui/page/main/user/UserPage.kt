package com.huanchengfly.tieba.post.ui.page.main.user

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eygraber.compose.placeholder.material.placeholder
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.ClientVersion
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.AboutPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HistoryPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OfflineThreadListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadStorePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.WebViewPageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.PageIconBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import androidx.compose.ui.unit.Dp

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun UserPage(
    viewModel: UserViewModel = pageViewModel<UserUiIntent, UserViewModel>(listOf(UserUiIntent.Refresh)),
) {
    val navigator = LocalNavigator.current
    val currentAccount = AccountUtil.LocalAccount.current
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    val isLoading by viewModel.uiState.collectPartialAsState(UserUiState::isLoading, initial = false)
    val profileAccount by viewModel.uiState.collectPartialAsState(UserUiState::account, initial = null)
    val account = profileAccount?.takeIf { it.uid == currentAccount?.uid } ?: currentAccount
    val waitingForAccount = !accountsLoaded || (isLoading && account == null)
    val colors = ExtendedTheme.colors
    LaunchedEffect(currentAccount?.uid) {
        if (viewModel.loadedAccountUid != currentAccount?.uid) {
            viewModel.loadedAccountUid = currentAccount?.uid
            viewModel.send(UserUiIntent.Refresh)
        }
    }
    val pullRefreshState = rememberPullRefreshState(refreshing = isLoading, onRefresh = { viewModel.send(UserUiIntent.Refresh) })
    val openServiceCenter = {
        val cuid = CuidUtils.getNewCuid()
        navigator.navigate(
            WebViewPageDestination(
                initialUrl = "https://tieba.baidu.com/mo/q/hybrid-main-service/uegServiceCenter?cuid=$cuid&cuid_galaxy2=$cuid&cuid_gid=&timestamp=${System.currentTimeMillis()}&_client_version=${ClientVersion.TIEBA_V12.version}&nohead=1"
            )
        )
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().statusBarsPadding().pullRefresh(pullRefreshState),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isTwoColumn = maxWidth >= 720.dp && maxHeight >= 480.dp
        if (isTwoColumn) {
            Column(
                Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = LocalMainBottomInsets.current + 28.dp),
            ) {
                // 统一顶部标题行：左「我的」大标题 + 右「账号管理」胶囊按钮，双栏严格顶对齐
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.personal_page_title),
                        Modifier.weight(1f).semantics { heading() },
                        color = colors.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (account != null) {
                        TopActionIsland {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        navigator.navigate(AccountManagePageDestination)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.ManageAccounts,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = colors.primary,
                                )
                                Text(
                                    text = stringResource(R.string.title_account_manage),
                                    color = colors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    // 左栏：个人名片、统计、我的内容三格快捷卡
                    Column(
                        modifier = Modifier.weight(0.48f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (waitingForAccount) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(156.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .placeholder(true, color = colors.card)
                            )
                        } else {
                            PersonalIdentityCard(
                                account = account,
                                onLogin = { navigator.navigate(LoginPageDestination) },
                                onProfile = {
                                    account?.uid?.toLongOrNull()?.let { navigator.navigate(UserProfilePageDestination(it)) }
                                },
                                horizontalPadding = 0.dp,
                            )
                        }
                        account?.let {
                            PersonalStats(
                                account = it,
                                onFollow = { navigator.navigate(FollowListPageDestination()) },
                                onPosts = { navigator.navigate(UserProfilePageDestination(it.uid.toLong())) },
                                horizontalPadding = 0.dp,
                                verticalPadding = 0.dp,
                            )
                        }
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PersonalSectionHeading(stringResource(R.string.my_content_title))
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PersonalShortcut(Icons.Rounded.CollectionsBookmark, stringResource(R.string.title_my_collect), { navigator.navigate(ThreadStorePageDestination) })
                                PersonalShortcut(Icons.Rounded.History, stringResource(R.string.title_history), { navigator.navigate(HistoryPageDestination) }, secondary = true)
                                PersonalShortcut(Icons.Rounded.OfflinePin, stringResource(R.string.offline_thread_title), { navigator.navigate(OfflineThreadListPageDestination) })
                            }
                        }
                    }

                    // 右栏：贴吧服务 + 应用（与左栏名片卡严格齐顶，不再硬编码偏移）
                    Column(
                        modifier = Modifier.weight(0.52f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (account != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PersonalSectionHeading(stringResource(R.string.my_service_title))
                                PersonalCardGroup {
                                    PersonalNavigationRow(Icons.Rounded.SupportAgent, stringResource(R.string.my_info_service_center), openServiceCenter)
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PersonalSectionHeading(stringResource(R.string.my_app_title))
                            PersonalCardGroup {
                                PersonalNavigationRow(Icons.Rounded.Settings, stringResource(R.string.title_settings)) {
                                    navigator.navigate(SettingsPageDestination())
                                }
                                Divider(
                                    thickness = 0.5.dp,
                                    color = colors.divider.copy(alpha = if (colors.isNightMode) 0.24f else 0.30f),
                                    modifier = Modifier.padding(start = 64.dp, end = 16.dp),
                                )
                                PersonalNavigationRow(Icons.Rounded.Info, stringResource(R.string.title_about)) {
                                    navigator.navigate(AboutPageDestination)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .widthIn(max = ContentWidth.Form)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = LocalMainBottomInsets.current + 24.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.personal_page_title),
                        Modifier.weight(1f).semantics { heading() },
                        color = colors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (account != null) {
                        IconButton(
                            onClick = { navigator.navigate(AccountManagePageDestination) },
                            modifier = Modifier.size(40.dp).clip(CircleShape),
                        ) {
                            Icon(
                                Icons.Outlined.ManageAccounts,
                                stringResource(R.string.title_account_manage),
                                Modifier.size(22.dp),
                                tint = colors.text.copy(alpha = 0.82f),
                            )
                        }
                    }
                }
                if (waitingForAccount) {
                    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(156.dp).clip(RoundedCornerShape(28.dp)).placeholder(true, color = colors.card))
                } else {
                    PersonalIdentityCard(account, onLogin = { navigator.navigate(LoginPageDestination) }, onProfile = {
                        account?.uid?.toLongOrNull()?.let { navigator.navigate(UserProfilePageDestination(it)) }
                    })
                }
                account?.let {
                    PersonalStats(it, onFollow = { navigator.navigate(FollowListPageDestination()) }, onPosts = { navigator.navigate(UserProfilePageDestination(it.uid.toLong())) })
                }
                SectionLabel(stringResource(R.string.my_content_title))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PersonalShortcut(Icons.Rounded.CollectionsBookmark, stringResource(R.string.title_my_collect), { navigator.navigate(ThreadStorePageDestination) })
                    PersonalShortcut(Icons.Rounded.History, stringResource(R.string.title_history), { navigator.navigate(HistoryPageDestination) }, secondary = true)
                    PersonalShortcut(Icons.Rounded.OfflinePin, stringResource(R.string.offline_thread_title), { navigator.navigate(OfflineThreadListPageDestination) })
                }
                if (account != null) {
                    SectionLabel(stringResource(R.string.my_service_title))
                    AppearanceCard {
                        PersonalNavigationRow(Icons.Rounded.SupportAgent, stringResource(R.string.my_info_service_center), openServiceCenter)
                    }
                }
                SectionLabel(stringResource(R.string.my_app_title))
                AppearanceCard {
                    PersonalNavigationRow(Icons.Rounded.Settings, stringResource(R.string.title_settings)) { navigator.navigate(SettingsPageDestination()) }
                    Divider(
                        thickness = 0.5.dp,
                        color = colors.divider.copy(alpha = if (colors.isNightMode) 0.24f else 0.30f),
                        modifier = Modifier.padding(start = 64.dp, end = 16.dp),
                    )
                    PersonalNavigationRow(Icons.Rounded.Info, stringResource(R.string.title_about)) { navigator.navigate(AboutPageDestination) }
                }
            }
        }
        PullRefreshLogoIndicator(isLoading, pullRefreshState, Modifier.align(Alignment.TopCenter), backgroundColor = colors.pullRefreshIndicator, contentColor = colors.onPrimary)
    }
}

@Composable
private fun PersonalSectionHeading(title: String) {
    Text(
        text = title,
        color = ExtendedTheme.colors.primary,
        style = MaterialTheme.typography.caption,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun PersonalCardGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ExtendedTheme.colors.card),
    ) {
        content()
    }
}

@Composable
internal fun PersonalIdentityCard(
    account: Account?,
    onLogin: () -> Unit,
    onProfile: () -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    val colors = ExtendedTheme.colors
    val loggedIn = account != null
    Column(
        Modifier.padding(horizontal = horizontalPadding).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.primaryContainer)
            .then(if (loggedIn) Modifier.clickable(role = Role.Button, onClick = onProfile) else Modifier).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(account?.let { it.nameShow ?: it.name } ?: stringResource(R.string.title_empty_login), color = colors.onPrimaryContainer, style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (account != null) account.intro?.takeIf(String::isNotBlank) ?: stringResource(R.string.tip_no_intro) else stringResource(R.string.settings_login_summary), color = colors.onPrimaryContainer.copy(alpha = 0.8f), style = MaterialTheme.typography.body2, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (account != null) {
                Avatar(StringUtil.getAvatarUrl(account.portrait), 64.dp, stringResource(R.string.desc_user_avatar), shape = RoundedCornerShape(20.dp))
            } else PersonalIdentityPlaceholder()
        }
        if (!loggedIn) Button(onClick = onLogin) { Text(stringResource(R.string.button_login)) }
    }
}

@Composable
internal fun PersonalIdentityPlaceholder(modifier: Modifier = Modifier) {
    Box(modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(ExtendedTheme.colors.onPrimaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Person, null, Modifier.size(26.dp), tint = ExtendedTheme.colors.primaryContainer)
        }
    }
}

@Composable
private fun PersonalStats(
    account: Account,
    onFollow: () -> Unit,
    onPosts: () -> Unit,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 12.dp,
) {
    Row(Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding).clip(RoundedCornerShape(24.dp)).background(ExtendedTheme.colors.card).padding(vertical = 12.dp)) {
        PersonalStat(account.concernNum?.toIntOrNull() ?: 0, stringResource(R.string.text_stat_follow), onFollow)
        PersonalStat(account.fansNum?.toIntOrNull() ?: 0, stringResource(R.string.text_stat_fans))
        PersonalStat(account.postNum?.toIntOrNull() ?: 0, stringResource(R.string.title_stat_posts_num), onPosts)
    }
}

@Composable
private fun RowScope.PersonalStat(value: Int, label: String, onClick: (() -> Unit)? = null) {
    val reducedMotion = LocalReducedMotion.current
    val count by animateIntAsState(value, if (reducedMotion) snap() else tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard), label = "PersonalStat")
    Column(
        Modifier.weight(1f).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(count.toString(), color = ExtendedTheme.colors.text, style = MaterialTheme.typography.h5, fontWeight = FontWeight.SemiBold)
        Text(label, color = ExtendedTheme.colors.textSecondary, style = MaterialTheme.typography.caption)
    }
}

@Composable
private fun RowScope.PersonalShortcut(icon: ImageVector, title: String, onClick: () -> Unit, secondary: Boolean = false) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(ExtendedTheme.colors.card).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        PageIconBadge(icon, size = 36.dp, secondary = secondary)
        Text(title, color = ExtendedTheme.colors.text, style = MaterialTheme.typography.body2, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PersonalNavigationRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PageIconBadge(icon, size = 36.dp)
        Text(title, Modifier.weight(1f), color = ExtendedTheme.colors.text, style = MaterialTheme.typography.subtitle1)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = ExtendedTheme.colors.textSecondary)
    }
}
