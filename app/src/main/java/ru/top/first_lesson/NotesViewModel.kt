package ru.top.first_lesson

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotesUiState(
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = ""
) {
    val filteredNotes : List<Note>
        get() = if (searchQuery.isBlank()){
            notes
        } else {
            notes.filter { note ->
                note.title.contains(searchQuery, ignoreCase = true) ||
                note.text.contains(searchQuery, ignoreCase = true)
            }
        }
}

class NotesViewModel : ViewModel() {

    init {
        Log.d("NotesViewModel", "ViewModel создана")
    }

    private val _uiState = MutableStateFlow(NotesUiState())
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    init {
        loadNote()
    }

    fun loadNote() {
        // Долгое получение данных
        viewModelScope.launch {

            // Включена загрузка -> Выведем крутилку загрузки
            _uiState.update { it.copy(isLoading = true) }
            //_isLoading.value = true

            delay(10000L)
            _uiState.update {
                it.copy(notes =
                    listOf(
                        Note(0, "Купить продукты", "Молоко, хлеб"),
                        Note(1, "Посмотреть скучную лекцию", "Разобраться с LazyColumn"),
                        Note(2, "Сделать домашку", "Построить космический шаттл")
                    ))
            }
            _uiState.update { it.copy(isLoading = false) }
            //_isLoading.value = false
        }
    }
    /**
    IEnumerator <Название> {
        yeild return WaitForSeconds()
    }
    */
    fun addNote(title: String, text: String) {

        // Нету проверки на предыдущее состояние
        _uiState.update { uiState ->
            val newId = (uiState.notes.maxOfOrNull { it.id } ?: 0) + 1
            val newNote = Note(id = newId, title, text)
            uiState.copy(
                notes = uiState.notes + newNote
            )
        }
    }

    fun deleteNote(note: Note) {
        _uiState.update { uiState ->
            uiState.copy(
                notes = uiState.notes - note
            )
        }
    }

    fun updateNote(updatedNote: Note) {

        _uiState.update { uiState ->
            uiState.copy(
                notes = uiState.notes.map { if (it.id == updatedNote.id) updatedNote else it }
            )
        }
    }

    fun onSearchQueryChanged(newQuery : String) {
        _uiState.update { it.copy(searchQuery = newQuery) }
    }
}