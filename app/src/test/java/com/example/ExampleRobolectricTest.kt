package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.NoteRepository
import com.example.data.NoteType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: AppDatabase
  private lateinit var repository: NoteRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    repository = NoteRepository(db.noteDao())
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("PyNotes", appName)
  }

  @Test
  fun `create save and delete note in Room`() = runTest {
    val id = repository.createNote(title = "demo.py", type = NoteType.CODE, initialContent = "print(1)")
    val loaded = repository.getNote(id)
    assertEquals("demo.py", loaded?.title)
    assertEquals("print(1)", loaded?.content)
    assertEquals(NoteType.CODE, loaded?.noteType)

    repository.saveNote(id = id, title = "demo_v2.py", content = "print(42)", type = NoteType.CODE)
    val allNotes = repository.allNotes.first()
    assertEquals(1, allNotes.size)
    assertEquals("demo_v2.py", allNotes.first().title)
    assertEquals("print(42)", allNotes.first().content)

    repository.deleteNote(id)
    assertNull(repository.getNote(id))
  }
}
