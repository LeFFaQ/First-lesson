package ru.top.first_lesson

import android.content.Context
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateListOf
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
import kotlinx.coroutines.launch
import ru.top.first_lesson.ui.theme.FirstlessonTheme

data class Note(val id: Int, val title: String, val text: String)


class MainActivity : ComponentActivity() {



    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)



        Log.d("MainActivity", "Activity is created")

        enableEdgeToEdge()
        setContent {
            val context = applicationContext

            FirstlessonTheme {
                NotesAppNavigation()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesAppNavigation(
    // Compose сам создаст ИЛИ вернет существующую ViewModel
    notesViewModel: NotesViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by notesViewModel.uiState.collectAsState()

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
            startDestination = "notes_list",
            Modifier.padding(innerPadding)
        ) {
            composable("notes_list") {
                // Список всех заметок
                NotesListScreen(
                    notes = uiState.filteredNotes,
                    isLoading = uiState.isLoading,
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChanged = { notesViewModel.onSearchQueryChanged(it) },
                    onCardClick = { id ->
                        Log.d("MainActivity", "Нажатие на карточку $id}")
                        navController.navigate("note_detail/$id")
                    },
                    onDialogConfirm = { title, text ->
                        notesViewModel.addNote(title, text)
                    }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    note: Note?,
    onBackClick: () -> Unit,
    onSaveClick: (Note) -> Unit,
    onDeleteClick: (Note) -> Unit
) {

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование") },
                navigationIcon = {
                    IconButton(onBackClick) {
                        Icon(
                            painterResource(R.drawable.baseline_arrow_back_24),
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton({ onDeleteClick(note!!) }) {
                        Icon(
                            painterResource(R.drawable.baseline_delete_24),
                            contentDescription = "Удалить"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->

        if (note == null) {
            Text("Заметка не найдена")
            return@Scaffold
        }

        var title by remember { mutableStateOf(note.title) }
        var text by remember { mutableStateOf(note.text) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Заголовок") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Текст заметки") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Button(
                onClick = {
                    if (title.isNotBlank()) onSaveClick(note.copy(title = title, text = text))
                }
            ) {
                Text("Сохранить")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    notes: List<Note>,
    isLoading : Boolean,
    searchQuery : String,
    onSearchQueryChanged: (String) -> Unit,
    onCardClick: (Int) -> Unit,
    onDialogConfirm: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {

    var showDialog by remember { mutableStateOf(false) }


    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(
                    painterResource(R.drawable.round_add_24),
                    "Add"
                )
            }
        },
        topBar = {
            TopAppBar(
                title = { Text("TODO app") }
            )
        }
    ) { innerPadding ->

        if (isLoading) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    label = { Text("Поиск") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(items = notes, key = { note -> note.id }) { note ->
                NoteCard(
                    note,
                    onCardClick,
                    Modifier.animateItem()
                )
            }
            item {
                Text("Количество элементов = ${notes.size}")
            }
        }
    }

    if (showDialog) {
        AddNoteDialog(
            { showDialog = false },
            { title, text ->
                onDialogConfirm(title, text)
                showDialog = false
            }
        )
    }

}


@Composable
fun NoteCard(note: Note, onClick: (Int) -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClick = { onClick(note.id) }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = note.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = note.text, color = Color.DarkGray)
            }
        }
    }
}

@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая заметка") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название задачи") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Описание задачи") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, text) },
                enabled = title.isNotBlank()
            ) { Text("Добавить") }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
            ) { Text("Отмена") }
        }
    )
}

@Preview
@Composable
fun DialogPreview() {
    AddNoteDialog(
        {}, { _, _1 -> Unit }
    )
}

@Preview
@Composable
fun NoteCardPreview() {
    NoteCard(
        Note(0, "Тестовая карточка", "Тестовое описание"),
        {},
        Modifier
    )
}
