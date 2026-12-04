package ru.top.first_lesson

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.top.first_lesson.ui.theme.FirstlessonTheme
import kotlinx.coroutines.launch
import ru.top.first_lesson.SettingsManager.Companion.DEFAULT_USERNAME
import ru.top.first_lesson.db.Note
import ru.top.first_lesson.ui.screen.AddNoteDialog
import ru.top.first_lesson.ui.screen.LoginScreen
import ru.top.first_lesson.ui.screen.NoteCard
import ru.top.first_lesson.ui.screen.NoteDetailScreen
import ru.top.first_lesson.ui.screen.NotesListScreen


class MainActivity : ComponentActivity() {



    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)



        Log.d("MainActivity", "Activity is created")

        enableEdgeToEdge()
        setContent {
            val context = applicationContext
            val notesViewModel: NotesViewModel = viewModel()

            val isDarkTheme by notesViewModel.isDarkTheme.collectAsState()

            FirstlessonTheme(darkTheme = isDarkTheme) {
                NotesAppNavigation(
                    notesViewModel = notesViewModel,
                    darkTheme = isDarkTheme,
                    onThemeChanged = {
                        notesViewModel.toggleTheme(!isDarkTheme)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesAppNavigation(
    // Compose сам создаст ИЛИ вернет существующую ViewModel
    notesViewModel: NotesViewModel,
    darkTheme: Boolean,
    onThemeChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by notesViewModel.uiState.collectAsState()
    val username by notesViewModel.username.collectAsState()

    val snackBarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val navController = rememberNavController()

    // NavController - Объект который управляет переходами
    // NavHost - Контейнер, который меняет экраны по командам
    // Route - строковый адрес экрана
    // "notes_list"
    // "note_detail/{id:int}"

    Scaffold(
        snackbarHost = { SnackbarHost(snackBarHostState) },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (username == DEFAULT_USERNAME) "login" else "notes_list",
            Modifier.padding(innerPadding)
        ) {
            composable("login") {

                LoginScreen(
                    { notesViewModel.saveUser(it) },
                )
            }

            composable("notes_list") {
                // Список всех заметок
                NotesListScreen(
                    notes = uiState.notes,
                    isLoading = uiState.isLoading,
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChanged = { notesViewModel.onSearchQueryChanged(it) },
                    onCardClick = { id ->
                        Log.d("MainActivity", "Нажатие на карточку $id}")
                        navController.navigate("note_detail/$id")
                    },
                    onDialogConfirm = { title, text ->
                        notesViewModel.addNote(title, text)
                    },
                    darkTheme = darkTheme,
                    onThemeChanged = onThemeChanged
                )
            }

            composable(
                "note_detail/{noteId}",
                arguments = listOf(navArgument("noteId") { type = NavType.IntType })
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getInt("noteId")
                val note = uiState.notes.find { it.id == noteId }

                NoteDetailScreen(
                    note,
                    onBackClick = { navController.popBackStack() },
                    onSaveClick = { updatedNote ->
                        notesViewModel.updateNote(updatedNote)
                        navController.popBackStack() //Возвращение к предыдущему экрану
                    },
                    onDeleteClick = { note ->
                        navController.popBackStack()

                        scope.launch {
                            snackBarHostState.currentSnackbarData?.dismiss()

                            val result = snackBarHostState.showSnackbar(
                                message = "Заметка ${note.id} удалена",
                                actionLabel = "Отменить",
                                duration = SnackbarDuration.Short
                            )


                            if (result == SnackbarResult.ActionPerformed) {
                                return@launch
                            }
                            notesViewModel.deleteNote(note)
                        }

                    }
                )
                // Информация о конкретной заметке по noteId (Int)
            }
        }
    }
}