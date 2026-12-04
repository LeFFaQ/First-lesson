package ru.top.first_lesson.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity("notes")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val username: String? = null,
    val title: String,
    val text: String
)