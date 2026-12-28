package com.huanchengfly.tieba.post.diagnostics

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DiagnosticsUiEvent {
    data object ExportSucceeded : DiagnosticsUiEvent
    data object ExportFailed : DiagnosticsUiEvent
    data object NoExportableData : DiagnosticsUiEvent
    data object Cleared : DiagnosticsUiEvent
}

class DiagnosticsViewModel : ViewModel() {
    val state: StateFlow<DiagnosticsUiState> = DiagnosticsRuntime.state

    private val mutableEvents = MutableSharedFlow<DiagnosticsUiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<DiagnosticsUiEvent> = mutableEvents.asSharedFlow()

    fun setEnabled(enabled: Boolean) {
        DiagnosticsRuntime.setEnabled(enabled)
    }

    fun setLevel(level: DiagnosticsLevel) {
        DiagnosticsRuntime.setLevel(level)
    }

    fun clear() {
        DiagnosticsRuntime.clearDiagnostics()
        viewModelScope.launch {
            mutableEvents.emit(DiagnosticsUiEvent.Cleared)
        }
    }

    fun suggestedExportFileName(): String =
        DiagnosticsRuntime.defaultExportFileName()

    fun export(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            val exportResult = withContext(Dispatchers.IO) {
                runCatching { DiagnosticsRuntime.buildExportText() }
            }
            if (exportResult.isFailure) {
                mutableEvents.emit(DiagnosticsUiEvent.ExportFailed)
                return@launch
            }
            val exportText = exportResult.getOrNull()
            if (exportText == null) {
                mutableEvents.emit(DiagnosticsUiEvent.NoExportableData)
                return@launch
            }

            val writeResult = withContext(Dispatchers.IO) {
                runCatching {
                    val output = contentResolver.openOutputStream(uri, "w")
                        ?: error("Unable to open export destination")
                    output.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(exportText)
                        writer.flush()
                    }
                }
            }
            if (writeResult.isSuccess) {
                DiagnosticsRuntime.onExportSucceeded()
                mutableEvents.emit(DiagnosticsUiEvent.ExportSucceeded)
            } else {
                mutableEvents.emit(DiagnosticsUiEvent.ExportFailed)
            }
        }
    }
}
