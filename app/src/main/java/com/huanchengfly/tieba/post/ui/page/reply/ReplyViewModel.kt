package com.huanchengfly.tieba.post.ui.page.reply

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickerRepository
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.UploadPictureResultBean
import com.huanchengfly.tieba.post.api.models.protos.addPost.AddPostResponse
import com.huanchengfly.tieba.post.api.models.protos.addThread.AddThreadResponse
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaUnknownException
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorCode
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.components.ImageUploader
import com.huanchengfly.tieba.post.repository.AddPostRepository
import com.huanchengfly.tieba.post.utils.FileUtil
import com.huanchengfly.tieba.post.utils.WriteGuard
import com.huanchengfly.tieba.post.utils.WriteGuardBlockReason
import com.huanchengfly.tieba.post.utils.appPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

enum class ReplyPanelType {
    NONE,
    EMOJI,
    MENTION,
    IMAGE,
    VOICE
}

enum class ReplyType {
    NONE, //回贴
    TOPIC_THREAD, //发主题贴
}


@Stable
@HiltViewModel
class ReplyViewModel @Inject constructor() :
    BaseViewModel<ReplyUiIntent, ReplyPartialChange, ReplyUiState, ReplyUiEvent>() {
    override fun createInitialState() = ReplyUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<ReplyUiIntent, ReplyPartialChange, ReplyUiState> =
        ReplyPartialChangeProducer

    override fun dispatchEvent(partialChange: ReplyPartialChange): UiEvent? = when (partialChange) {
        is ReplyPartialChange.Send.Success  -> ReplyUiEvent.ReplySuccess(
            partialChange.threadId,
            partialChange.postId,
            partialChange.expInc
        )

        is ReplyPartialChange.Send.Guarded -> CommonUiEvent.Toast(
            when (partialChange.reason) {
                WriteGuardBlockReason.DAILY_LIMIT ->
                    App.INSTANCE.getString(R.string.toast_write_guard_daily_limit)

                WriteGuardBlockReason.DUPLICATE ->
                    App.INSTANCE.getString(
                        R.string.toast_write_guard_duplicate,
                        partialChange.remainingSeconds
                    )

                WriteGuardBlockReason.INTERVAL ->
                    App.INSTANCE.getString(
                        R.string.toast_write_guard_interval,
                        partialChange.remainingSeconds
                    )

                WriteGuardBlockReason.RISK_COOLDOWN ->
                    App.INSTANCE.getString(
                        R.string.toast_write_guard_risk_cooldown,
                        partialChange.remainingSeconds
                    )
            }
        )

        is ReplyPartialChange.UploadImages.Success -> ReplyUiEvent.UploadSuccess(partialChange.resultList)

        is ReplyPartialChange.Send.Failure -> CommonUiEvent.Toast(
            App.INSTANCE.getString(
                R.string.toast_reply_failed,
                partialChange.errorCode,
                partialChange.errorMessage
            )
        )

        is ReplyPartialChange.UploadImages.Failure -> CommonUiEvent.Toast(
            App.INSTANCE.getString(
                R.string.toast_upload_image_failed,
                partialChange.errorMessage
            )
        )

        else -> null
    }

    private object ReplyPartialChangeProducer :
        PartialChangeProducer<ReplyUiIntent, ReplyPartialChange, ReplyUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<ReplyUiIntent>): Flow<ReplyPartialChange> =
            merge(
                intentFlow.filterIsInstance<ReplyUiIntent.UploadImages>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ReplyUiIntent.Send>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ReplyUiIntent.SwitchPanel>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ReplyUiIntent.AddImage>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ReplyUiIntent.RemoveImage>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ReplyUiIntent.ToggleIsOriginImage>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ReplyUiIntent.SwitchReplyType>()
                    .flatMapConcat { it.producePartialChange() },
            )

        private fun ReplyUiIntent.Send.producePartialChange(): Flow<ReplyPartialChange.Send> = flow {
            when (val decision = WriteGuard.checkAndRecord(
                content = content,
                intervalSeconds = App.INSTANCE.appPreferences.readReplySendIntervalSeconds(),
            )) {
                is com.huanchengfly.tieba.post.utils.WriteGuardDecision.Blocked -> {
                    emit(
                        ReplyPartialChange.Send.Guarded(
                            reason = decision.reason,
                            remainingSeconds = decision.remainingSeconds,
                        )
                    )
                }

                com.huanchengfly.tieba.post.utils.WriteGuardDecision.Allowed -> {
                    emitAll(produceNetworkPartialChange())
                }
            }
        }

        private fun ReplyUiIntent.Send.produceNetworkPartialChange(): Flow<ReplyPartialChange.Send> {
            if (forumId != 0L && threadId == 0L ) {
                val threadTitle = title.orEmpty()
                return AddPostRepository
                    .addThread(
                        content,
                        forumId,
                        forumName,
                        title = threadTitle,
                        isHide = 1,
                        isTitle = if (threadTitle.isBlank()) 1 else 0,
                    )
                    .map<AddThreadResponse, ReplyPartialChange.Send> {
                        if (it.data_ == null) throw TiebaUnknownException
                        WriteGuard.recordSuccess()
                        ReplyPartialChange.Send.Success(
                            threadId = it.data_.tid,
                            postId = it.data_.pid,
                            expInc = it.data_.exp?.inc.orEmpty()
                        )
                    }
                    .onStart { emit(ReplyPartialChange.Send.Start) }
                    .catch {
                        Log.i("ReplyViewModel", "failure: ${it.message}")
                        it.printStackTrace()
                        val errorMessage = it.getErrorMessage()
                        WriteGuard.recordRiskFailure(errorMessage)
                        emit(
                            ReplyPartialChange.Send.Failure(
                                it.getErrorCode(),
                                errorMessage
                            )
                        )
                    }
            }
            return AddPostRepository
                .addPost(
                    content,
                    forumId,
                    forumName,
                    threadId,
                    tbs,
                    postId = postId,
                    subPostId = subPostId,
                    replyUserId = replyUserId
                )
                .map<AddPostResponse, ReplyPartialChange.Send> {
                    if (it.data_ == null) throw TiebaUnknownException
                    WriteGuard.recordSuccess()
                    ReplyPartialChange.Send.Success(
                        threadId = it.data_.tid,
                        postId = it.data_.pid,
                        expInc = it.data_.exp?.inc.orEmpty()
                    )
                }
                .onStart { emit(ReplyPartialChange.Send.Start) }
                .catch {
                    Log.i("ReplyViewModel", "failure: ${it.message}")
                    it.printStackTrace()
                    val errorMessage = it.getErrorMessage()
                    WriteGuard.recordRiskFailure(errorMessage)
                    emit(ReplyPartialChange.Send.Failure(it.getErrorCode(), errorMessage))
                }
        }

        private fun ReplyUiIntent.UploadImages.producePartialChange() =
            kotlinx.coroutines.flow.flow {
                val paths = imageUris.map {
                        val uri = Uri.parse(it)
                        if (uri.scheme == "file") {
                            val uid = com.huanchengfly.tieba.post.utils.AccountUtil.getUid()
                            checkNotNull(uid?.let { owner -> LocalStickerRepository(App.INSTANCE).replyImagePath(owner, uri) })
                        } else FileUtil.getRealPathFromUri(App.INSTANCE, uri)
                }
                ImageUploader(forumName).uploadImages(paths, isOriginImage).collect { emit(it) }
            }
                .map<List<UploadPictureResultBean>, ReplyPartialChange.UploadImages> {
                    ReplyPartialChange.UploadImages.Success(it)
                }
                .onStart { emit(ReplyPartialChange.UploadImages.Start) }
                .catch {
                    it.printStackTrace()
                    emit(
                        ReplyPartialChange.UploadImages.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        private fun ReplyUiIntent.SwitchPanel.producePartialChange() =
            flowOf(ReplyPartialChange.SwitchPanel(panelType))


        private fun ReplyUiIntent.SwitchReplyType.producePartialChange() =
            flowOf(ReplyPartialChange.SwitchReplyType(replyType))

        private fun ReplyUiIntent.AddImage.producePartialChange() =
            flowOf(ReplyPartialChange.AddImage(imageUris))

        private fun ReplyUiIntent.RemoveImage.producePartialChange() =
            flowOf(ReplyPartialChange.RemoveImage(imageIndex))

        private fun ReplyUiIntent.ToggleIsOriginImage.producePartialChange() =
            flowOf(ReplyPartialChange.ToggleIsOriginImage(isOriginImage))
    }
}

sealed interface ReplyUiIntent : UiIntent {
    data class UploadImages(
        val forumName: String,
        val imageUris: List<String>,
        val isOriginImage: Boolean
    ) : ReplyUiIntent

    data class Send(
        val content: String,
        val forumId: Long,
        val forumName: String,
        val threadId: Long,
        val tbs: String,
        val title: String? = null,
        val postId: Long? = null,
        val subPostId: Long? = null,
        val replyUserId: Long? = null,
    ) : ReplyUiIntent


    data class SwitchPanel(val panelType: ReplyPanelType) : ReplyUiIntent

    data class SwitchReplyType(val replyType: ReplyType) : ReplyUiIntent

    data class AddImage(val imageUris: List<String>) : ReplyUiIntent

    data class RemoveImage(val imageIndex: Int) : ReplyUiIntent

    data class ToggleIsOriginImage(val isOriginImage: Boolean) : ReplyUiIntent
}

sealed interface ReplyPartialChange : PartialChange<ReplyUiState> {
    sealed class UploadImages : ReplyPartialChange {
        override fun reduce(oldState: ReplyUiState): ReplyUiState = when (this) {
            is Start -> oldState.copy(isUploading = true)
            is Success -> oldState.copy(
                isUploading = false,
                uploadImageResultList = resultList.toImmutableList()
            )

            is Failure -> oldState.copy(isUploading = false)
        }

        object Start : UploadImages()

        data class Success(val resultList: List<UploadPictureResultBean>) : UploadImages()

        data class Failure(
            val errorCode: Int,
            val errorMessage: String
        ) : UploadImages()
    }

    sealed class Send : ReplyPartialChange {
        override fun reduce(oldState: ReplyUiState): ReplyUiState {
            return when (this) {
                is Start -> oldState.copy(isSending = true)
                is Success -> oldState.copy(isSending = false, replySuccess = true)
                is Failure -> oldState.copy(isSending = false, replySuccess = false)
                is Guarded -> oldState.copy(isSending = false)
            }
        }

        object Start : Send()

        data class Guarded(
            val reason: WriteGuardBlockReason,
            val remainingSeconds: Int,
        ) : Send()

        data class Success(
            val threadId: String,
            val postId: String,
            val expInc: String
        ) : Send()

        data class Failure(
            val errorCode: Int,
            val errorMessage: String
        ) : Send()
    }

    data class SwitchPanel(val panelType: ReplyPanelType) : ReplyPartialChange {
        override fun reduce(oldState: ReplyUiState): ReplyUiState =
            oldState.copy(replyPanelType = panelType)
    }

    data class SwitchReplyType(val replyType: ReplyType) : ReplyPartialChange {
        override fun reduce(oldState: ReplyUiState): ReplyUiState =
            oldState.copy(replyType = replyType)
    }

    data class AddImage(val imageUris: List<String>) : ReplyPartialChange {
        override fun reduce(oldState: ReplyUiState): ReplyUiState =
            oldState.copy(selectedImageList = (oldState.selectedImageList + imageUris).toImmutableList())
    }

    data class RemoveImage(val imageIndex: Int) : ReplyPartialChange {
        override fun reduce(oldState: ReplyUiState): ReplyUiState = if (imageIndex in oldState.selectedImageList.indices) {
            oldState.copy(selectedImageList = oldState.selectedImageList.filterIndexed { index, _ -> index != imageIndex }.toImmutableList())
        } else oldState
    }

    data class ToggleIsOriginImage(val isOriginImage: Boolean) : ReplyPartialChange {
        override fun reduce(oldState: ReplyUiState): ReplyUiState =
            oldState.copy(isOriginImage = isOriginImage)
    }
}

data class ReplyUiState(
    val isSending: Boolean = false,
    val replySuccess: Boolean = false,
    val replyPanelType: ReplyPanelType = ReplyPanelType.NONE,
    val replyType: ReplyType = ReplyType.NONE,
    val isUploading: Boolean = false,
    val isOriginImage: Boolean = false,
    val selectedImageList: ImmutableList<String> = persistentListOf(),
    val uploadImageResultList: ImmutableList<UploadPictureResultBean> = persistentListOf(),
) : UiState

sealed interface ReplyUiEvent : UiEvent {
    data class UploadSuccess(val resultList: List<UploadPictureResultBean>) : ReplyUiEvent

    data class ReplySuccess(
        val threadId: String,
        val postId: String,
        val expInc: String
    ) : ReplyUiEvent
}
