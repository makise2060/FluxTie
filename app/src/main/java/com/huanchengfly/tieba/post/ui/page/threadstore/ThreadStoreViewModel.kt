package com.huanchengfly.tieba.post.ui.page.threadstore

import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.ThreadStoreBean
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorCode
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.arch.wrapImmutable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@Stable
@HiltViewModel
class ThreadStoreViewModel @Inject constructor() :
    BaseViewModel<ThreadStoreUiIntent, ThreadStorePartialChange, ThreadStoreUiState, ThreadStoreUiEvent>() {
    override fun createInitialState(): ThreadStoreUiState = ThreadStoreUiState()

    private val folderRepository = FavoriteFolderRepository(App.INSTANCE)

    override fun createPartialChangeProducer(): PartialChangeProducer<ThreadStoreUiIntent, ThreadStorePartialChange, ThreadStoreUiState> =
        ThreadStorePartialChangeProducer

    override fun dispatchEvent(partialChange: ThreadStorePartialChange): UiEvent? {
        return when (partialChange) {
            is ThreadStorePartialChange.Delete.Success -> ThreadStoreUiEvent.Delete.Success
            is ThreadStorePartialChange.Delete.Failure -> ThreadStoreUiEvent.Delete.Failure(
                partialChange.error.getErrorCode(),
                partialChange.error.getErrorMessage()
            )

            else -> null
        }
    }

    private val _folderState = MutableStateFlow(FavoriteFolderUiState())
    val folderState: StateFlow<FavoriteFolderUiState> = _folderState.asStateFlow()

    private val _folderMessages = MutableSharedFlow<FavoriteFolderMessage>(extraBufferCapacity = 4)
    val folderMessages: SharedFlow<FavoriteFolderMessage> = _folderMessages.asSharedFlow()

    private var boundAccountUid: String? = null
    private var hasBoundAccount = false
    private var folderCollectionJob: Job? = null

    fun bindAccount(uid: String?) {
        if (hasBoundAccount && boundAccountUid == uid) return
        hasBoundAccount = true
        boundAccountUid = uid
        folderCollectionJob?.cancel()
        _folderState.value = FavoriteFolderUiState(accountUid = uid)
        folderCollectionJob = viewModelScope.launch {
            folderRepository.dataFlow(uid).collect { data ->
                _folderState.update { state ->
                    if (state.accountUid != uid) state
                    else state.copy(
                        data = data,
                        selectedFolderId = state.selectedFolderId?.takeIf { selected ->
                            data.folders.any { it.id == selected }
                        },
                        loaded = true,
                    )
                }
            }
        }
    }

    fun selectFolder(folderId: String?) {
        _folderState.update { it.copy(selectedFolderId = folderId) }
    }

    fun setQuery(query: String) {
        _folderState.update { it.copy(query = query) }
    }

    fun createFolder(rawName: String) {
        mutateFolders({ data, now ->
            FavoriteFolders.createFolder(data, rawName, now, id = UUID.randomUUID().toString())
        })
    }

    fun renameFolder(folderId: String, rawName: String) {
        mutateFolders({ data, now ->
            FavoriteFolders.renameFolder(data, folderId, rawName, now)
        })
    }

    fun deleteFolder(folderId: String) {
        mutateFolders({ data, _ ->
            FavoriteFolders.deleteFolder(data, folderId)
        })
    }

    fun setFolderPinned(folderId: String, pinned: Boolean) {
        mutateFolders({ data, now ->
            FavoriteFolders.setFolderPinned(data, folderId, pinned, now)
        })
    }

    fun moveFolder(folderId: String, targetIndex: Int) {
        mutateFolders({ data, now ->
            FavoriteFolders.moveFolder(data, folderId, targetIndex, now)
        })
    }

    fun assignThread(threadId: String, folderId: String?) {
        mutateFolders(
            transform = { data, now ->
                FavoriteFolders.assignThread(data, threadId, folderId, now, entryId = UUID.randomUUID().toString())
            },
            onSuccess = { data ->
                if (folderId == null) {
                    FavoriteFolderMessage(R.string.favorite_folders_unassigned)
                } else {
                    val name = data.folders.firstOrNull { it.id == folderId }?.name.orEmpty()
                    FavoriteFolderMessage(R.string.favorite_folders_assigned, listOf(name))
                }
            },
        )
    }

    fun importFolders(incoming: FavoriteFolderData) {
        val uid = _folderState.value.accountUid ?: return
        viewModelScope.launch {
            var message: FavoriteFolderMessage? = null
            folderRepository.edit(uid) { current ->
                val merged = FavoriteFolders.merge(current, incoming, System.currentTimeMillis())
                message = if (merged.addedFolders == 0 && merged.addedEntries == 0) {
                    FavoriteFolderMessage(R.string.favorite_folders_import_empty)
                } else {
                    FavoriteFolderMessage(
                        R.string.favorite_folders_imported,
                        listOf(merged.addedFolders, merged.addedEntries),
                    )
                }
                merged.data
            }
            message?.let { _folderMessages.emit(it) }
        }
    }

    suspend fun exportBackup(uri: Uri): Boolean =
        folderRepository.writeBackup(uri, _folderState.value.data)

    suspend fun readImportBackup(uri: Uri): FavoriteFolders.FolderResult =
        folderRepository.readBackup(uri)

    private fun mutateFolders(
        transform: (FavoriteFolderData, Long) -> FavoriteFolders.FolderResult,
        onSuccess: ((FavoriteFolderData) -> FavoriteFolderMessage?)? = null,
    ) {
        val uid = _folderState.value.accountUid ?: return
        viewModelScope.launch {
            var message: FavoriteFolderMessage? = null
            folderRepository.edit(uid) { current ->
                val now = System.currentTimeMillis()
                when (val result = transform(current, now)) {
                    is FavoriteFolders.FolderResult.Success -> {
                        message = onSuccess?.invoke(result.data)
                        result.data
                    }
                    is FavoriteFolders.FolderResult.Failure -> {
                        message = folderErrorMessage(result.error)
                        null
                    }
                }
            }
            message?.let { _folderMessages.emit(it) }
        }
    }

    private fun folderErrorMessage(error: FavoriteFolders.Error): FavoriteFolderMessage = when (error) {
        FavoriteFolders.Error.EMPTY_NAME -> FavoriteFolderMessage(R.string.favorite_folders_error_empty_name)
        FavoriteFolders.Error.NAME_TOO_LONG -> FavoriteFolderMessage(R.string.favorite_folders_error_name_too_long)
        FavoriteFolders.Error.DUPLICATE_NAME -> FavoriteFolderMessage(R.string.favorite_folders_error_duplicate_name)
        FavoriteFolders.Error.FOLDER_NOT_FOUND -> FavoriteFolderMessage(R.string.favorite_folders_error_folder_not_found)
        FavoriteFolders.Error.FOLDER_LIMIT -> FavoriteFolderMessage(R.string.favorite_folders_error_folder_limit)
        FavoriteFolders.Error.ENTRY_LIMIT -> FavoriteFolderMessage(R.string.favorite_folders_error_entry_limit)
        FavoriteFolders.Error.INVALID_THREAD_ID -> FavoriteFolderMessage(R.string.favorite_folders_error_invalid_thread)
        FavoriteFolders.Error.INVALID_BACKUP -> FavoriteFolderMessage(R.string.favorite_folders_error_invalid_backup)
    }

    private object ThreadStorePartialChangeProducer :
        PartialChangeProducer<ThreadStoreUiIntent, ThreadStorePartialChange, ThreadStoreUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<ThreadStoreUiIntent>): Flow<ThreadStorePartialChange> =
            merge(
                intentFlow.filterIsInstance<ThreadStoreUiIntent.Refresh>()
                    .flatMapConcat { produceRefreshPartialChange() },
                intentFlow.filterIsInstance<ThreadStoreUiIntent.LoadMore>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadStoreUiIntent.Delete>()
                    .flatMapConcat { it.producePartialChange() },
            )

        private fun produceRefreshPartialChange() =
            TiebaApi.getInstance()
                .threadStoreFlow()
                .map {
                    if (it.storeThread != null) ThreadStorePartialChange.Refresh.Success(
                        it.storeThread,
                        it.storeThread.isNotEmpty()
                    )
                    else ThreadStorePartialChange.Refresh.Failure(NullPointerException("未知错误"))
                }
                .onStart { emit(ThreadStorePartialChange.Refresh.Start) }
                .catch { emit(ThreadStorePartialChange.Refresh.Failure(it)) }

        private fun ThreadStoreUiIntent.LoadMore.producePartialChange() =
            TiebaApi.getInstance()
                .threadStoreFlow(page)
                .map {
                    if (it.storeThread != null) ThreadStorePartialChange.LoadMore.Success(
                        it.storeThread,
                        it.storeThread.isNotEmpty(),
                        page
                    )
                    else ThreadStorePartialChange.LoadMore.Failure(NullPointerException("未知错误"))
                }
                .onStart { emit(ThreadStorePartialChange.LoadMore.Start) }
                .catch { emit(ThreadStorePartialChange.LoadMore.Failure(it)) }

        private fun ThreadStoreUiIntent.Delete.producePartialChange() =
            TiebaApi.getInstance()
                .removeStoreFlow(threadId)
                .map<CommonResponse, ThreadStorePartialChange.Delete> {
                    ThreadStorePartialChange.Delete.Success(threadId)
                }
                .catch { emit(ThreadStorePartialChange.Delete.Failure(it)) }
    }
}

sealed interface ThreadStoreUiIntent : UiIntent {
    object Refresh : ThreadStoreUiIntent

    data class LoadMore(val page: Int) : ThreadStoreUiIntent

    data class Delete(val threadId: String) : ThreadStoreUiIntent
}

sealed interface ThreadStorePartialChange : PartialChange<ThreadStoreUiState> {
    sealed class Refresh : ThreadStorePartialChange {
        override fun reduce(oldState: ThreadStoreUiState): ThreadStoreUiState = when (this) {
            is Failure -> oldState.copy(isRefreshing = false, error = wrapImmutable(error))
            Start -> oldState.copy(isRefreshing = true)
            is Success -> oldState.copy(
                isRefreshing = false,
                data = data,
                currentPage = 0,
                hasMore = hasMore,
                error = null
            )
        }

        object Start : Refresh()

        data class Success(
            val data: List<ThreadStoreBean.ThreadStoreInfo>,
            val hasMore: Boolean
        ) : Refresh()

        data class Failure(
            val error: Throwable
        ) : Refresh()
    }

    sealed class LoadMore : ThreadStorePartialChange {
        override fun reduce(oldState: ThreadStoreUiState): ThreadStoreUiState = when (this) {
            is Failure -> oldState.copy(isLoadingMore = false)
            Start -> oldState.copy(isLoadingMore = true)
            is Success -> oldState.copy(
                isLoadingMore = false,
                data = oldState.data + data,
                currentPage = currentPage,
                hasMore = hasMore
            )
        }

        object Start : LoadMore()

        data class Success(
            val data: List<ThreadStoreBean.ThreadStoreInfo>,
            val hasMore: Boolean,
            val currentPage: Int
        ) : LoadMore()

        data class Failure(
            val error: Throwable
        ) : LoadMore()
    }

    sealed class Delete : ThreadStorePartialChange {
        override fun reduce(oldState: ThreadStoreUiState): ThreadStoreUiState = when (this) {
            is Failure -> oldState
            is Success -> oldState.copy(data = oldState.data.filterNot { it.threadId == threadId })
        }

        data class Success(
            val threadId: String
        ) : Delete()

        data class Failure(
            val error: Throwable
        ) : Delete()
    }
}

data class ThreadStoreUiState(
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val currentPage: Int = 1,
    val data: List<ThreadStoreBean.ThreadStoreInfo> = emptyList(),
    val error: ImmutableHolder<Throwable>? = null
) : UiState

sealed interface ThreadStoreUiEvent : UiEvent {
    sealed interface Delete : ThreadStoreUiEvent {
        object Success : Delete

        data class Failure(
            val errorCode: Int,
            val errorMsg: String
        ) : Delete
    }
}

data class FavoriteFolderUiState(
    val accountUid: String? = null,
    val data: FavoriteFolderData = FavoriteFolderData(),
    val selectedFolderId: String? = null,
    val query: String = "",
    val loaded: Boolean = false,
)

data class FavoriteFolderMessage(
    val resId: Int,
    val args: List<Any> = emptyList(),
)
