package com.example.visualtaskmgr.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.visualtaskmgr.model.Priority
import com.example.visualtaskmgr.model.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime

class TaskRepository {
    private val db = FirebaseFirestore.getInstance()
    private val tasksCollection = db.collection("tasks")

    /**
     * Internal helper to convert an image Uri into a Base64 encoded JPEG string for storage.
     */
    private fun convertUriToBase64(context: Context, uri: Uri, maxDimension: Int = 400): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (originalBitmap == null) return null

            val width = originalBitmap.width
            val height = originalBitmap.height
            val aspectRatio = width.toFloat() / height.toFloat()

            val (newWidth, newHeight) = if (width > height) {
                val w = maxOf(width.coerceAtMost(maxDimension), 100)
                w to (w / aspectRatio).toInt()
            } else {
                val h = maxOf(height.coerceAtMost(maxDimension), 100)
                (h * aspectRatio).toInt() to h
            }

            val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            val byteArray = outputStream.toByteArray()
            val bitmap = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
            bitmap?.asImageBitmap()
            Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Processes a raw image input (content:// URI or Base64) into a format ready for Firestore storage.
     */
    fun processImageForStorage(context: Context, imageUrl: String?): String? {
        if (imageUrl.isNullOrBlank()) return null
        return if (imageUrl.startsWith("content://")) {
            convertUriToBase64(context, Uri.parse(imageUrl)) ?: imageUrl
        } else {
            imageUrl
        }
    }

    /**
     * Decodes an image model (Base64 string or content URI) into an ImageBitmap for display.
     */
    fun parseImageModel(context: Context? = null, imageUrl: String?): ImageBitmap? {
        if (imageUrl.isNullOrBlank()) return null
        return try {
            if (imageUrl.startsWith("content://")) {
                if (context != null) {
                    val inputStream = context.contentResolver.openInputStream(Uri.parse(imageUrl))
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()
                    bitmap?.asImageBitmap()
                } else null
            } else {
                val byteArray = Base64.decode(imageUrl, Base64.NO_WRAP)
                val bitmap = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
                bitmap?.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Attaches a real-time listener to the Firestore "tasks" collection.
     */
    fun listenToTasks(
        onSuccess: (List<Task>) -> Unit,
        onFailure: ((Exception) -> Unit)? = null
    ): ListenerRegistration {
        return tasksCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                onFailure?.invoke(error)
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener

            val tasksList = snapshot.documents.mapNotNull { doc ->
                if (doc.contains("title")) Task(doc) else null
            }

            onSuccess(tasksList)
        }
    }

    /**
     * One-time fetch of tasks from Firestore.
     */
    fun fetchTasks(onSuccess: (List<Task>) -> Unit, onFailure: ((Exception) -> Unit)? = null) {
        tasksCollection.get()
            .addOnSuccessListener { snapshot ->
                val tasksList = snapshot.documents.mapNotNull { doc ->
                    if (doc.contains("title")) Task(doc) else null
                }
                onSuccess(tasksList)
            }
            .addOnFailureListener { exception ->
                onFailure?.invoke(exception)
            }
    }

    /**
     * Adds a new task to Firestore using add() so Firestore generates the ID automatically.
     */
    fun addTask(
        context: Context,
        title: String,
        description: String = "",
        priority: Priority = Priority.MEDIUM,
        targetDateTime: LocalDateTime = LocalDateTime.now().plusDays(1),
        imageUrl: String? = null
    ) {
        val finalImage = processImageForStorage(context, imageUrl)
        val newTask = Task(
            title = title,
            description = description,
            priority = priority,
            targetDateTime = targetDateTime,
            imageUrl = finalImage
        )
        tasksCollection.add(newTask.toMap())
    }

    /**
     * Saves or updates an existing task in Firestore by document ID, converting any raw image URI if needed.
     */
    fun saveTask(context: Context, task: Task, imageUrl: String? = task.imageUrl) {
        val finalImage = processImageForStorage(context, imageUrl)
        task.imageUrl = finalImage
        tasksCollection.document(task.id).set(task.toMap())
    }

    /**
     * Saves a task without requiring context (used when image is already processed).
     */
    fun saveTask(task: Task) {
        tasksCollection.document(task.id).set(task.toMap())
    }

    /**
     * Deletes a task from Firestore by ID.
     */
    fun deleteTask(taskId: String) {
        tasksCollection.document(taskId).delete()
    }

    /**
     * Deletes all tasks from Firestore.
     */
    fun clearAllTasks() {
        tasksCollection.get().addOnSuccessListener { snapshot ->
            val batch = db.batch()
            for (doc in snapshot.documents) {
                batch.delete(doc.reference)
            }
            batch.commit()
        }
    }
}
