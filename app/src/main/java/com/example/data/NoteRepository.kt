package com.example.data

import kotlinx.coroutines.flow.Flow

class NoteRepository(private val noteDao: NoteDao) {
  val allNotes: Flow<List<NoteEntity>> = noteDao.observeAllNotes()

  fun observeNote(id: Long): Flow<NoteEntity?> = noteDao.observeNoteById(id)

  suspend fun getNote(id: Long): NoteEntity? = noteDao.getNoteById(id)

  suspend fun createNote(title: String, type: NoteType, initialContent: String = ""): Long {
    val now = System.currentTimeMillis()
    return noteDao.insertNote(
      NoteEntity(
        title = title.trim(),
        content = initialContent,
        type = type.storageValue,
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun saveNote(id: Long, title: String, content: String, type: NoteType) {
    val existing = noteDao.getNoteById(id) ?: return
    noteDao.updateNote(
      existing.copy(
        title = title.trim().ifEmpty { existing.title },
        content = content,
        type = type.storageValue,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteNote(id: Long) {
    noteDao.deleteNoteById(id)
  }
}
