package com.example.calzone.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.importer.ICalImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface ImportState {
    data object Idle    : ImportState
    data object Parsing : ImportState
    data class  Preview(
        val fileName  : String,
        val eventCount: Int,
        val warnings  : List<String>
    ) : ImportState
    data class  Importing(val done: Int, val total: Int) : ImportState
    data class  Done(
        val imported : Int,
        val skipped  : Int,
        val warnings : List<String>
    ) : ImportState
    data class  Error(val message: String) : ImportState
}

@HiltViewModel
class BatchImportViewModel @Inject constructor(
    private val dao     : CalzoneDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow<ImportState>(ImportState.Idle)
    val state: StateFlow<ImportState> = _state.asStateFlow()

    // Cached parse result, waiting for user confirmation
    private var pendingResult: ICalImporter.ParseResult? = null
    private var pendingFileName: String = ""

    /** User picked a file — parse & show preview. */
    fun onFilePicked(uri: Uri) {
        pendingResult = null
        _state.value  = ImportState.Parsing

        viewModelScope.launch {
            try {
                val (fileName, result) = withContext(Dispatchers.IO) {
                    val name = resolveFileName(uri)
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: error("Cannot open file")
                    val r = ICalImporter.parse(stream)
                    stream.close()
                    name to r
                }
                pendingResult   = result
                pendingFileName = fileName
                _state.value = ImportState.Preview(
                    fileName   = fileName,
                    eventCount = result.events.size,
                    warnings   = result.warnings
                )
            } catch (e: Exception) {
                _state.value = ImportState.Error(e.message ?: "Parse failed")
            }
        }
    }

    /** User confirmed import — write to database. */
    fun confirmImport() {
        val result = pendingResult ?: return
        if (result.events.isEmpty()) {
            _state.value = ImportState.Done(0, result.skipped, result.warnings)
            return
        }

        viewModelScope.launch {
            _state.value = ImportState.Importing(0, result.events.size)
            withContext(Dispatchers.IO) {
                // Chunk in batches of 100 so we can update progress
                val chunks = result.events.chunked(100)
                var done   = 0
                for (chunk in chunks) {
                    dao.upsertEvents(chunk)
                    done += chunk.size
                    _state.value = ImportState.Importing(done, result.events.size)
                }
            }
            _state.value = ImportState.Done(result.events.size, result.skipped, result.warnings)
            pendingResult = null
        }
    }

    /** User cancelled — go back to idle. */
    fun cancel() {
        pendingResult = null
        _state.value  = ImportState.Idle
    }

    fun reset() {
        _state.value = ImportState.Idle
    }

    private fun resolveFileName(uri: Uri): String {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                cursor.moveToFirst()
                if (idx >= 0) cursor.getString(idx) else uri.lastPathSegment ?: "file"
            } ?: uri.lastPathSegment ?: "file"
        } catch (e: Exception) {
            uri.lastPathSegment ?: "file"
        }
    }
}
