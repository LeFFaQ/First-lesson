package ru.top.first_lesson

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.runtime.State
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.top.first_lesson.SettingsManager.Companion.DEFAULT_USERNAME
import ru.top.first_lesson.db.AppDatabase
import ru.top.first_lesson.db.Note

data class NotesUiState(
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = ""
)

class NotesViewModel(application: Application) : AndroidViewModel(application) {

    private val noteDao = AppDatabase.getDatabase(application).noteDao()
    private val settingsManager = SettingsManager(application)

    private val _searchQuery = MutableStateFlow("")

    val username: StateFlow<String> = settingsManager.username
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DEFAULT_USERNAME
        )
    val uiState: StateFlow<NotesUiState> = combine(
        noteDao.getAllNotes(username.value),
        _searchQuery
    ) { notes, query ->
        val filtered = if (query.isBlank()) {
            notes
        } else {
            notes.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.title.contains(query, ignoreCase = true)
            }
        }

        NotesUiState(notes = filtered, searchQuery = query, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NotesUiState(isLoading = true)
    )



    val isDarkTheme: StateFlow<Boolean> = settingsManager.isDarkThemeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    init {
        Log.d("NotesViewModel", "ViewModel создана")
    }

    fun addNote(title: String, text: String) {

        viewModelScope.launch {
            noteDao.insertNote(Note(title = title, text = text, username = username.value))
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            noteDao.deleteNote(note)
        }
    }

    fun updateNote(updatedNote: Note) {

        viewModelScope.launch {
            noteDao.updateNote(updatedNote)
        }
    }

    fun toggleTheme(isDark: Boolean) {
        viewModelScope.launch {
            settingsManager.saveTheme(isDark)
        }
    }

    fun saveUser(username: String) {
        viewModelScope.launch {
            settingsManager.saveUsername(username)
        }
    }

    fun onSearchQueryChanged(newQuery : String) {
        _searchQuery.value = newQuery
    }


}