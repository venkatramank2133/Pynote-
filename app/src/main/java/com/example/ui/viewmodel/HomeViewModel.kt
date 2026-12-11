package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NoteEntity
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
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class HomeUiState(
  val searchQuery: String = "",
  val newNoteTitle: String = "",
  val newNoteType: NoteType = NoteType.CODE,
  val currentPage: Int = 1,
  val totalPages: Int = 1,
  val totalFilteredCount: Int = 0,
  val totalAllNotesCount: Int = 0,
  val pagedNotes: List<NoteEntity> = emptyList(),
  val pageNumbers: List<Int> = listOf(1),
  val pythonEngineState: PythonEngineState = PythonEngineState.Loading,
)

class HomeViewModel(
  private val repository: NoteRepository,
  private val pyodideRunner: PyodideRunner,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val currentPage = MutableStateFlow(1)
  private val newNoteTitle = MutableStateFlow("")
  private val newNoteType = MutableStateFlow(NoteType.CODE)

  val uiState: StateFlow<HomeUiState> =
    combine(
        repository.allNotes,
        searchQuery,
        currentPage,
        newNoteTitle,
        newNoteType,
        pyodideRunner.engineState,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allNotes = values[0] as List<NoteEntity>
        val query = values[1] as String
        val requestedPage = values[2] as Int
        val draftTitle = values[3] as String
        val draftType = values[4] as NoteType
        val pyState = values[5] as PythonEngineState

        val trimmed = query.trim()
        val filtered =
          if (trimmed.isEmpty()) {
            allNotes
          } else {
            allNotes.filter { it.title.contains(trimmed, ignoreCase = true) }
          }

        val totalPages = max(1, ceil(filtered.size / PAGE_SIZE.toDouble()).toInt())
        val safePage = requestedPage.coerceIn(1, totalPages)
        val startIdx = (safePage - 1) * PAGE_SIZE
        val pageItems =
          if (startIdx < filtered.size) {
            filtered.subList(startIdx, min(startIdx + PAGE_SIZE, filtered.size))
          } else {
            emptyList()
          }

        val startPageBtn = max(1, safePage - 2)
        val endPageBtn = min(totalPages, safePage + 2)
        val pageNumbers = (startPageBtn..endPageBtn).toList()

        HomeUiState(
          searchQuery = query,
          newNoteTitle = draftTitle,
          newNoteType = draftType,
          currentPage = safePage,
          totalPages = totalPages,
          totalFilteredCount = filtered.size,
          totalAllNotesCount = allNotes.size,
          pagedNotes = pageItems,
          pageNumbers = pageNumbers,
          pythonEngineState = pyState,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
      )

  fun onSearchQueryChange(query: String) {
    searchQuery.value = query
    currentPage.value = 1
  }

  fun onNewNoteTitleChange(title: String) {
    newNoteTitle.value = title
  }

  fun onNewNoteTypeChange(type: NoteType) {
    newNoteType.value = type
  }

  fun goToPage(page: Int) {
    currentPage.value = max(1, page)
  }

  fun nextPage() {
    val state = uiState.value
    if (state.currentPage < state.totalPages) {
      currentPage.value = state.currentPage + 1
    }
  }

  fun prevPage() {
    val state = uiState.value
    if (state.currentPage > 1) {
      currentPage.value = state.currentPage - 1
    }
  }

  fun createNewNote(onSuccess: (Long) -> Unit, onEmptyTitle: () -> Unit) {
    val rawTitle = newNoteTitle.value.trim()
    if (rawTitle.isEmpty()) {
      onEmptyTitle()
      return
    }
    val type = newNoteType.value
    val finalTitle =
      if (type == NoteType.CODE && !rawTitle.contains('.')) {
        "$rawTitle.py"
      } else {
        rawTitle
      }

    viewModelScope.launch {
      val id = repository.createNote(title = finalTitle, type = type)
      newNoteTitle.value = ""
      searchQuery.value = ""
      currentPage.value = 1
      onSuccess(id)
    }
  }

  fun createStarterSample(onSuccess: (Long) -> Unit) {
    viewModelScope.launch {
      val starterCode =
        """
        # Welcome to PyNotes Studio!
        def greet(name):
            return f"Hello, {name}! Python is running on Android."

        for i in range(1, 4):
            print(f"{i}. {greet('Developer')}")
        """
          .trimIndent()
      val id =
        repository.createNote(
          title = "hello_pynotes.py",
          type = NoteType.CODE,
          initialContent = starterCode,
        )
      currentPage.value = 1
      onSuccess(id)
    }
  }

  fun deleteNote(noteId: Long) {
    viewModelScope.launch { repository.deleteNote(noteId) }
  }

  fun reloadPython() {
    pyodideRunner.reload()
  }

  companion object {
    const val PAGE_SIZE = 10
  }
}
