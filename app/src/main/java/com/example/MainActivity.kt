package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppDatabase
import com.example.data.NoteRepository
import com.example.python.PyodideRunner
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.PyNotesTheme
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.HomeViewModel

object Routes {
  const val HOME = "home"
  const val EDITOR = "editor/{noteId}"

  fun editorRoute(noteId: Long): String = "editor/$noteId"
}

class MainActivity : ComponentActivity() {
  private lateinit var repository: NoteRepository
  private lateinit var pyodideRunner: PyodideRunner

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    val database = AppDatabase.getInstance(applicationContext)
    repository = NoteRepository(database.noteDao())
    pyodideRunner = PyodideRunner(applicationContext)

    setContent {
      PyNotesTheme {
        PyNotesNavHost(
          repository = repository,
          pyodideRunner = pyodideRunner,
        )
      }
    }
  }

  override fun onDestroy() {
    if (::pyodideRunner.isInitialized) {
      pyodideRunner.destroy()
    }
    super.onDestroy()
  }
}

@Composable
fun PyNotesNavHost(
  repository: NoteRepository,
  pyodideRunner: PyodideRunner,
) {
  val navController = rememberNavController()

  NavHost(navController = navController, startDestination = Routes.HOME) {
    composable(Routes.HOME) {
      val homeViewModel: HomeViewModel =
        viewModel(
          factory =
            viewModelFactory {
              initializer { HomeViewModel(repository = repository, pyodideRunner = pyodideRunner) }
            }
        )
      HomeScreen(
        viewModel = homeViewModel,
        onOpenNote = { noteId ->
          navController.navigate(Routes.editorRoute(noteId))
        },
      )
    }

    composable(
      route = Routes.EDITOR,
      arguments = listOf(navArgument("noteId") { type = NavType.LongType }),
    ) { backStackEntry ->
      val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
      val editorViewModel: EditorViewModel =
        viewModel(
          key = "editor_$noteId",
          factory =
            viewModelFactory {
              initializer {
                EditorViewModel(
                  noteId = noteId,
                  repository = repository,
                  pyodideRunner = pyodideRunner,
                )
              }
            },
        )
      EditorScreen(
        viewModel = editorViewModel,
        onNavigateBack = { navController.popBackStack() },
      )
    }
  }
}
