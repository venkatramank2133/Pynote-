package com.example.data

enum class NoteType(val storageValue: String, val label: String) {
  TEXT("text", "Text"),
  CODE("code", "Python");

  companion object {
    fun fromStorage(value: String): NoteType {
      return entries.firstOrNull { it.storageValue == value } ?: TEXT
    }
  }
}
