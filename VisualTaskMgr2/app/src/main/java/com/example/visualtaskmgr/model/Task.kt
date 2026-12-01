package com.example.visualtaskmgr.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.firestore.DocumentSnapshot
import java.time.LocalDateTime
import java.util.UUID

enum class Priority {
    LOW, MEDIUM, HIGH
}

enum class SortOption(val displayName: String) {
    DEFAULT("ברירת מחדל"),
    PRIORITY_HIGH_TO_LOW("עדיפות (גבוהה לנמוכה)"),
    ALPHABETICAL("לפי א'-ב'"),
    COMPLETED_LAST("לא הושלמו תחילה")
}

enum class ThemeOption(val displayName: String) {
    SYSTEM("מערכת"),
    LIGHT("בהיר"),
    DARK("כהה")
}

class Task(
    val id: String = UUID.randomUUID().toString(),
    title: String,
    description: String = "",
    isCompleted: Boolean = false,
    priority: Priority = Priority.MEDIUM,
    targetDateTime: LocalDateTime = LocalDateTime.now().plusDays(1),
    imageUrl: String? = null
) {
    var title by mutableStateOf(title)
    var description by mutableStateOf(description)
    var isCompleted by mutableStateOf(isCompleted)
    var priority by mutableStateOf(priority)
    var targetDateTime by mutableStateOf(targetDateTime)
    var imageUrl by mutableStateOf(imageUrl)

    /**
     * Secondary constructor that constructs a Task directly from a Firestore DocumentSnapshot.
     */
    constructor(doc: DocumentSnapshot) : this(
        id = doc.id,
        title = doc.getString("title") ?: "",
        description = doc.getString("description") ?: "",
        isCompleted = doc.getBoolean("isCompleted") ?: false,
        priority = doc.getString("priority")?.let {
            try {
                Priority.valueOf(it)
            } catch (e: Exception) {
                Priority.MEDIUM
            }
        } ?: Priority.MEDIUM,
        targetDateTime = doc.getString("targetDateTime")?.let {
            try {
                LocalDateTime.parse(it)
            } catch (e: Exception) {
                LocalDateTime.now().plusDays(1)
            }
        } ?: LocalDateTime.now().plusDays(1),
        imageUrl = doc.getString("imageUrl")
    )

    /**
     * Converts the Task fields into a Map for Firestore persistence.
     */
    fun toMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "title" to title,
            "description" to description,
            "isCompleted" to isCompleted,
            "priority" to priority.name,
            "targetDateTime" to targetDateTime.toString()
        )
        imageUrl?.let { map["imageUrl"] = it }
        return map
    }
}
