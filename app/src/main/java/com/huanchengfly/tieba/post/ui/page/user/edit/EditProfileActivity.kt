package com.huanchengfly.tieba.post.ui.page.user.edit

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.saveable.rememberSaveable
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.eygraber.compose.placeholder.material.placeholder
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.activities.BaseActivity
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalRootWindowSizeClass
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.collectIn
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.calculateWindowSizeClass
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.CounterTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.PageActionIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.PageIconBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.registerPickMediasLauncher
import com.huanchengfly.tieba.post.utils.requestPermission
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker
import com.stoyanvuchev.systemuibarstweaker.SystemBarStyle
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import com.yalantis.ucrop.UCrop
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach

@AndroidEntryPoint
class EditProfileActivity : BaseActivity<Nothing>() {
    private val uCropLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {
                viewModel.send(EditProfileIntent.UploadPortrait(File(cacheDir, "cropped_portrait")))
            } else if (it.resultCode == UCrop.RESULT_ERROR) {
                val cropError = UCrop.getError(it.data!!)
                cropError!!.printStackTrace()
            }
        }

    private val pickMediasLauncher =
        registerPickMediasLauncher { (_, uris) ->
            if (uris.isNotEmpty()) {
                val sourceUri = uris[0]
                Glide.with(this)
                    .asFile()
                    .load(sourceUri)
                    .into(object : CustomTarget<File>() {
                        override fun onLoadCleared(placeholder: Drawable?) {}

                        override fun onResourceReady(
                            resource: File,
                            transition: Transition<in File>?
                        ) {
                            val sourceFileUri = Uri.fromFile(resource)
                            val destUri = Uri.fromFile(File(cacheDir, "cropped_portrait"))
                            val intent = UCrop.of(sourceFileUri, destUri)
                                .withAspectRatio(1f, 1f)
                                .withOptions(UCrop.Options().apply {
                                    setShowCropFrame(true)
                                    setShowCropGrid(true)
                                    setToolbarColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorPrimary
                                        )
                                    )
                                    setToolbarWidgetColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorTextOnPrimary
                                        )
                                    )
                                    setActiveControlsWidgetColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorAccent
                                        )
                                    )
                                    setLogoColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorPrimary
                                        )
                                    )
                                    setCompressionFormat(Bitmap.CompressFormat.JPEG)
                                }
                                )
                                .getIntent(this@EditProfileActivity)
                            uCropLauncher.launch(intent)
                        }
                    })
            }
            }

    private val viewModel: EditProfileViewModel by viewModels()

    private val intents by lazy {
        merge(
            flowOf(EditProfileIntent.Init(AccountUtil.getUid() ?: "0"))
        )
    }
    private val handler = Handler(Looper.getMainLooper())
    override val isNeedImmersionBar: Boolean
        get() = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            TiebaLiteTheme {
                val systemUIBarsTweaker = rememberSystemUIBarsTweaker()
                SideEffect {
                    val statusBarDarkIcons = ThemeUtil.isStatusBarFontDark()
                    val navigationBarDarkIcons = ThemeUtil.isNavigationBarFontDark()

                    systemUIBarsTweaker.tweakStatusBarStyle(
                        SystemBarStyle(
                            color = Color.Transparent,
                            darkIcons = statusBarDarkIcons
                        )
                    )
                    systemUIBarsTweaker.tweakNavigationBarStyle(
                        SystemBarStyle(
                            color = Color.Transparent,
                            darkIcons = navigationBarDarkIcons
                        )
                    )
                }
                val windowSizeClass = calculateWindowSizeClass(activity = this)
                CompositionLocalProvider(
                    LocalRootWindowSizeClass provides windowSizeClass,
                    LocalWindowSizeClass provides windowSizeClass,
                ) {
                    PageEditProfile(viewModel, onBackPressed = { onBackPressed() })
                }
            }
        }
        handler.post {
            intents.onEach(viewModel::send).launchIn(lifecycleScope)
        }
        viewModel.uiEventFlow
            .filterIsInstance<EditProfileEvent>()
            .collectIn(this) { handleEvent(it) }
    }

    private fun handleEvent(event: EditProfileEvent) {
        when (event) {
            is EditProfileEvent.Init.Fail -> {
                toastShort(event.toast)
            }

            is EditProfileEvent.Submit.Result -> {
                if (event.success) {
                    if (event.changed) toastShort(R.string.toast_success)
                    finish()
                } else {
                    toastShort(event.message)
                }
            }

            EditProfileEvent.UploadPortrait.Pick -> {
                if (shouldUsePhotoPicker()) {
                    pickMediasLauncher.launch(PickMediasRequest(mediaType = PickMediasRequest.ImageOnly))
                } else {
                    requestPermission {
                        permissions = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                            listOf(
                                PermissionUtils.READ_EXTERNAL_STORAGE,
                                PermissionUtils.WRITE_EXTERNAL_STORAGE
                            )
                        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            listOf(
                                PermissionUtils.READ_EXTERNAL_STORAGE
                            )
                        } else {
                            listOf(PermissionUtils.READ_MEDIA_IMAGES)
                        }
                        description = context.getString(R.string.tip_permission_storage)
                        onGranted = {
                            pickMediasLauncher.launch(PickMediasRequest(mediaType = PickMediasRequest.ImageOnly))
                        }
                        onDenied = {
                            toastShort(R.string.toast_no_permission_upload_portrait)
                        }
                    }
                }
            }

            is EditProfileEvent.UploadPortrait.Fail -> toastShort(event.error)
            is EditProfileEvent.UploadPortrait.Success -> toastShort(event.message)
        }
    }
}

@Composable
fun EditProfileCard(
    portrait: String, name: String, nickName: String, sex: Int, intro: String, loading: Boolean,
    onNickNameChange: ((String) -> Unit)? = null, onIntroChange: ((String) -> Unit)? = null,
    onUploadPortrait: (() -> Unit)? = null, onModifySex: (() -> Unit)? = null,
    color: Color = ExtendedTheme.colors.card,
) {
    val colors = ExtendedTheme.colors
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(color).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.size(96.dp).align(Alignment.CenterHorizontally).placeholder(loading, color = colors.chip)) {
            Avatar(StringUtil.getAvatarUrl(portrait), 96.dp, stringResource(R.string.desc_user_avatar), shape = RoundedCornerShape(24.dp))
            PageActionIcon(Icons.Rounded.PhotoCamera, stringResource(R.string.upload_portrait), { onUploadPortrait?.invoke() }, Modifier.align(Alignment.BottomEnd), enabled = !loading && onUploadPortrait != null)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.title_username), color = colors.textSecondary, style = MaterialTheme.typography.body2)
            Text(name, color = colors.text, style = MaterialTheme.typography.subtitle1, modifier = Modifier.fillMaxWidth().placeholder(loading, color = colors.chip))
        }
        OutlinedTextField(
            value = nickName, onValueChange = { onNickNameChange?.invoke(it) }, singleLine = true,
            label = { Text(stringResource(R.string.title_nickname)) }, enabled = !loading && onNickNameChange != null,
            shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().placeholder(loading, color = colors.chip),
            colors = TextFieldDefaults.outlinedTextFieldColors(textColor = colors.text, backgroundColor = colors.card, focusedBorderColor = colors.primary, cursorColor = colors.primary, focusedLabelColor = colors.primary, unfocusedLabelColor = colors.textSecondary, unfocusedBorderColor = colors.divider),
        )
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.floorCard).clickable(enabled = !loading && onModifySex != null) { onModifySex?.invoke() }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PageIconBadge(Icons.Rounded.Wc)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.profile_sex), color = colors.textSecondary, style = MaterialTheme.typography.body2)
                Text(stringResource(when (sex) { 1 -> R.string.profile_sex_male; 2 -> R.string.profile_sex_female; else -> R.string.profile_sex_unset }), color = colors.text)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textSecondary)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.floorCard).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.title_intro), color = colors.textSecondary, style = MaterialTheme.typography.body2)
            CounterTextField(
                value = intro, onValueChange = { onIntroChange?.invoke(it) }, maxLength = 500, countWhitespace = false,
                enabled = !loading && onIntroChange != null,
                onLengthBeyondRestrict = { context.toastShort(R.string.toast_intro_length_beyond_restrict) },
                placeholder = { Text(stringResource(R.string.tip_no_intro)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp).placeholder(loading, color = colors.chip),
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PageEditProfile(
    viewModel: EditProfileViewModel,
    onBackPressed: () -> Unit,
) {
    val isLoading by viewModel.uiState.collectPartialAsState(
        EditProfileState::isLoading,
        initial = false
    )
    if (!isLoading) {
        val uiState by viewModel.uiState.collectAsState()
        var sex by rememberSaveable(uiState.sex) { mutableIntStateOf(uiState.sex) }
        val birthdayTime by rememberSaveable(uiState.birthdayTime) { mutableLongStateOf(uiState.birthdayTime) }
        val birthdayShowStatus by rememberSaveable(uiState.birthdayShowStatus) { mutableStateOf(uiState.birthdayShowStatus) }
        var intro by rememberSaveable(uiState.intro) { mutableStateOf(uiState.intro) }
        var nickName by rememberSaveable(uiState.nickName) { mutableStateOf(uiState.nickName) }
        Scaffold(
            backgroundColor = ExtendedTheme.colors.background,
            topBar = {
                Toolbar(
                    title = stringResource(id = R.string.title_activity_edit_profile),
                    navigationIcon = { BackNavigationIcon { onBackPressed() } },
                    actions = {
                        com.huanchengfly.tieba.post.ui.widgets.compose.Button(
                            enabled = !uiState.isSubmitting && nickName.isNotBlank(),
                            modifier = Modifier.padding(end = 12.dp),
                            onClick = {
                            if (sex != uiState.sex ||
                                birthdayTime != uiState.birthdayTime ||
                                birthdayShowStatus != uiState.birthdayShowStatus ||
                                intro != uiState.intro ||
                                nickName != uiState.nickName
                            ) {
                                if (nickName.isNotEmpty()) {
                                    viewModel.send(
                                        EditProfileIntent.Submit(
                                            sex,
                                            birthdayTime,
                                            birthdayShowStatus,
                                            intro ?: "",
                                            nickName
                                        )
                                    )
                                }
                            } else {
                                viewModel.send(EditProfileIntent.SubmitWithoutChange)
                            }
                            },
                        ) { Text(stringResource(if (uiState.isSubmitting) R.string.text_loading else R.string.button_save_profile)) }
                    }
                )
            },
        ) { contentPadding ->
            Box(
                modifier = Modifier
                    .padding(contentPadding)
                    .fillMaxSize()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = ContentWidth.Form)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = dimensionResource(id = R.dimen.card_margin))
                ) {
                    val dialogState = rememberDialogState()
                    Dialog(
                        dialogState = dialogState,
                        title = { Text(text = stringResource(id = R.string.title_modify_sex)) },
                        buttons = {
                            DialogNegativeButton(text = stringResource(id = R.string.button_cancel))
                        }
                    ) {
                        ListSinglePicker(
                            itemTitles = persistentListOf(
                                stringResource(id = R.string.profile_sex_male),
                                stringResource(id = R.string.profile_sex_female)
                            ),
                            itemValues = persistentListOf(1, 2),
                            selectedPosition = if (sex == 1) 0 else if (sex == 2) 1 else -1,
                            onItemSelected = { _, _, value, _ ->
                                sex = value
                                dismiss()
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.card_margin)))
                    EditProfileCard(
                        portrait = uiState.portrait,
                        name = uiState.name,
                        nickName = nickName,
                        sex = sex,
                        intro = intro ?: "",
                        loading = uiState.isLoading,
                        onNickNameChange = { nickName = it },
                        onIntroChange = { intro = it },
                        onUploadPortrait = { viewModel.send(EditProfileIntent.UploadPortraitStart) },
                        onModifySex = { dialogState.show = true }
                    )
                    Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.card_margin)))
                }
            }
        }
    } else {
        Scaffold(
            backgroundColor = ExtendedTheme.colors.background,
            topBar = {
                Toolbar(
                    title = stringResource(id = R.string.title_activity_edit_profile),
                    navigationIcon = { BackNavigationIcon { onBackPressed() } }
                )
            },
        ) { contentPadding ->
            Box(
                modifier = Modifier
                    .padding(contentPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = ContentWidth.Form)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = dimensionResource(id = R.dimen.card_margin))
                ) {
                    Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.card_margin)))
                    EditProfileCard(
                        portrait = "",
                        name = "",
                        nickName = "",
                        sex = 0,
                        intro = "",
                        loading = true
                    )
                    Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.card_margin)))
                }
            }
        }
    }
}

@Preview
@Composable
fun EditProfileCardPreview() {
    EditProfileCard(
        portrait = "",
        name = "test",
        nickName = "test",
        sex = 1,
        intro = "test",
        loading = false,
        color = Color.White
    )
}

@Preview
@Composable
fun EditProfileCardLoadingPreview() {
    EditProfileCard(
        portrait = "",
        name = "",
        nickName = "",
        sex = 0,
        intro = "",
        loading = true,
        color = Color.White
    )
}
