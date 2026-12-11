package com.example.ui.viewmodel

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NoteRepository
import com.example.data.NoteType
import com.example.python.PyodideRunner
import com.example.python.PythonEngineState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EditorUiState(
  val noteId: Long = 0L,
  val isLoaded: Boolean = false,
  val isMissing: Boolean = false,
  val title: String = "",
  val noteType: NoteType = NoteType.CODE,
  val contentField: TextFieldValue = TextFieldValue(""),
  val hasUnsavedChanges: Boolean = false,
  val isFindPanelVisible: Boolean = false,
  val findInCodeQuery: String = "",
  val findTarget: String = "",
  val replaceWith: String = "",
  val matchRanges: List<IntRange> = emptyList(),
  val activeMatchIndex: Int = -1,
  val isRunning: Boolean = false,
  val hasExecutedOnce: Boolean = false,
  val executionOutput: String = "",
  val executionIsError: Boolean = false,
  val executionDurationMs: Long = 0L,
  val pythonEngineState: PythonEngineState = PythonEngineState.Loading,
)

class EditorViewModel(
  private val noteId: Long,
  private val repository: NoteRepository,
  private val pyodideRunner: PyodideRunner,
) : ViewModel() {

  private val titleState = MutableStateFlow("")
  private val noteTypeState = MutableStateFlow(NoteType.CODE)
  private val contentFieldState = MutableStateFlow(TextFieldValue(""))
  private val isLoadedState = MutableStateFlow(false)
  private val isMissingState = MutableStateFlow(false)
  private val hasUnsavedState = MutableStateFlow(false)
  private val isFindPanelVisibleState = MutableStateFlow(false)
  private val findInCodeQueryState = MutableStateFlow("")
  private val findTargetState = MutableStateFlow("")
  private val replaceWithState = MutableStateFlow("")
  private val matchRangesState = MutableStateFlow<List<IntRange>>(emptyList())
  private val activeMatchIndexState = MutableStateFlow(-1)
  private val isRunningState = MutableStateFlow(false)
  private val hasExecutedOnceState = MutableStateFlow(false)
  private val executionOutputState = MutableStateFlow("")
  private val executionIsErrorState = MutableStateFlow(false)
  private val executionDurationState = MutableStateFlow(0L)

  val uiState: StateFlow<EditorUiState> =
    combine(
        titleState,
        noteTypeState,
        contentFieldState,
        isLoadedState,
        isMissingState,
        hasUnsavedState,
        isFindPanelVisibleState,
        findInCodeQueryState,
        findTargetState,
        replaceWithState,
        matchRangesState,
        activeMatchIndexState,
        isRunningState,
        hasExecutedOnceState,
        executionOutputState,
        executionIsErrorState,
        executionDurationState,
        pyodideRunner.engineState,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        EditorUiState(
          noteId = noteId,
          title = values[0] as String,
          noteType = values[1] as NoteType,
          contentField = values[2] as TextFieldValue,
          isLoaded = values[3] as Boolean,
          isMissing = values[4] as Boolean,
          hasUnsavedChanges = values[5] as Boolean,
          isFindPanelVisible = values[6] as Boolean,
          findInCodeQuery = values[7] as String,
          findTarget = values[8] as String,
          replaceWith = values[9] as String,
          matchRanges = values[10] as List<IntRange>,
          activeMatchIndex = values[11] as Int,
          isRunning = values[12] as Boolean,
          hasExecutedOnce = values[13] as Boolean,
          executionOutput = values[14] as String,
          executionIsError = values[15] as Boolean,
          executionDurationMs = values[16] as Long,
          pythonEngineState = values[17] as PythonEngineState,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EditorUiState(noteId = noteId),
      )

  init {
    viewModelScope.launch {
      val note = repository.getNote(noteId)
      if (note == null) {
        isMissingState.value = true
        isLoadedState.value = true
      } else {
        titleState.value = note.title
        noteTypeState.value = note.noteType
        contentFieldState.value =
          TextFieldValue(text = note.content, selection = TextRange(note.content.length))
        isLoadedState.value = true
      }
    }
  }

  fun onTitleChange(newTitle: String) {
    titleState.value = newTitle
    hasUnsavedState.value = true
  }

  fun onNoteTypeChange(newType: NoteType) {
    noteTypeState.value = newType
    hasUnsavedState.value = true
  }

  fun onContentChange(newValue: TextFieldValue) {
    val textChanged = newValue.text != contentFieldState.value.text
    contentFieldState.value = newValue
    if (textChanged) {
      hasUnsavedState.value = true
      recomputeMatches(newValue.text, findInCodeQueryState.value, resetIndex = false)
    }
  }

  fun toggleFindPanel() {
    isFindPanelVisibleState.value = !isFindPanelVisibleState.value
  }

  fun onFindInCodeQueryChange(query: String) {
    findInCodeQueryState.value = query
    recomputeMatches(contentFieldState.value.text, query, resetIndex = true)
  }

  fun onFindTargetChange(target: String) {
    findTargetState.value = target
  }

  fun onReplaceWithChange(replacement: String) {
    replaceWithState.value = replacement
  }

  fun findNext(): IntRange? {
    val matches = matchRangesState.value
    if (matches.isEmpty()) return null
    val nextIdx = (activeMatchIndexState.value + 1) % matches.size
    activeMatchIndexState.value = nextIdx
    val range = matches[nextIdx]
    selectRange(range)
    return range
  }

  fun findPrev(): IntRange? {
    val matches = matchRangesState.value
    if (matches.isEmpty()) return null
    val prevIdx =
      if (activeMatchIndexState.value <= 0) matches.size - 1 else activeMatchIndexState.value - 1
    activeMatchIndexState.value = prevIdx
    val range = matches[prevIdx]
    selectRange(range)
    return range
  }

  private fun selectRange(range: IntRange) {
    val current = contentFieldState.value
    contentFieldState.value =
      current.copy(selection = TextRange(range.first, range.last + 1))
  }

  private fun recomputeMatches(text: String, query: String, resetIndex: Boolean) {
    if (query.isEmpty()) {
      matchRangesState.value = emptyList()
      activeMatchIndexState.value = -1
      return
    }
    val matches = mutableListOf<IntRange>()
    var index = text.indexOf(query, startIndex = 0, ignoreCase = true)
    while (index >= 0) {
      matches.add(index until (index + query.length))
      index = text.indexOf(query, startIndex = index + 1, ignoreCase = true)
    }
    matchRangesState.value = matches
    activeMatchIndexState.value =
      when {
        matches.isEmpty() -> -1
        resetIndex -> 0
        else -> activeMatchIndexState.value.coerceIn(0, matches.size - 1)
      }
    if (resetIndex && matches.isNotEmpty()) {
      selectRange(matches[0])
    }
  }

  fun replaceAll(): Int {
    val target = findTargetState.value
    if (target.isEmpty()) return 0
    val currentText = contentFieldState.value.text
    var count = 0
    var startIndex = currentText.indexOf(target, ignoreCase = false)
    if (startIndex < 0) return 0

    val builder = StringBuilder()
    var cursor = 0
    val replacement = replaceWithState.value
    while (startIndex >= 0) {
      builder.append(currentText, cursor, startIndex)
      builder.append(replacement)
      cursor = startIndex + target.length
      count++
      startIndex = currentText.indexOf(target, startIndex = cursor, ignoreCase = false)
    }
    builder.append(currentText, cursor, currentText.length)

    val updatedText = builder.toString()
    contentFieldState.value =
      TextFieldValue(text = updatedText, selection = TextRange(updatedText.length))
    recomputeMatches(updatedText, findInCodeQueryState.value, resetIndex = true)
    hasUnsavedState.value = true
    saveNote(onSaved = {})
    return count
  }

  fun saveNote(onSaved: (() -> Unit)? = null) {
    if (!isLoadedState.value || isMissingState.value) return
    val currentTitle = titleState.value.trim()
    val currentContent = contentFieldState.value.text
    val currentType = noteTypeState.value
    viewModelScope.launch {
      repository.saveNote(
        id = noteId,
        title = currentTitle,
        content = currentContent,
        type = currentType,
      )
      hasUnsavedState.value = false
      onSaved?.invoke()
    }
  }

  fun runPythonCode(onEngineNotReady: () -> Unit) {
    if (pyodideRunner.engineState.value !is PythonEngineState.Ready) {
      onEngineNotReady()
      return
    }
    saveNote()
    val code = contentFieldState.value.text
    viewModelScope.launch {
      isRunningState.value = true
      val result = pyodideRunner.runPython(code)
      executionOutputState.value = result.output
      executionIsErrorState.value = result.isError
      executionDurationState.value = result.durationMs
      hasExecutedOnceState.value = true
      isRunningState.value = false
    }
  }

  fun clearOutput() {
    hasExecutedOnceState.value = false
    executionOutputState.value = ""
    executionIsErrorState.value = false
    executionDurationMsReset()
  }

  private fun executionDurationMsReset() {
    executionDurationState.value = 0L
  }

  fun reloadPython() {
    pyodideRunner.reload()
  }

  fun deleteNote(onDeleted: () -> Unit) {
    viewModelScope.launch {
      repository.deleteNote(noteId)
      onDeleted()
    }
  }

  fun suggestedExportFilename(): String {
    val cleanTitle =
      titleState.value
        .trim()
        .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        .ifEmpty { "note" }
    return when (noteTypeState.value) {
      NoteType.CODE -> if (cleanTitle.endsWith(".py", ignoreCase = true)) cleanTitle else "$cleanTitle.py"
      NoteType.TEXT -> if (cleanTitle.endsWith(".txt", ignoreCase = true)) cleanTitle else "$cleanTitle.txt"
    }
  }
}
