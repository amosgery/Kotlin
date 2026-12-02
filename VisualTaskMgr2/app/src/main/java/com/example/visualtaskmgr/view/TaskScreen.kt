package com.example.visualtaskmgr.view

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.visualtaskmgr.model.Priority
import com.example.visualtaskmgr.model.Task
import com.example.visualtaskmgr.view.theme.VisualTaskMgrTheme
import com.example.visualtaskmgr.viewmodel.TaskViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun AutoResizedText(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textDecoration: TextDecoration? = null
) {
    var resizedTextStyle by remember(text, style) { mutableStateOf(style) }
    var shouldDraw by remember(text, style) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        textDecoration = textDecoration,
        modifier = modifier.drawWithContent {
            if (shouldDraw) {
                drawContent()
            }
        },
        softWrap = false,
        maxLines = 1,
        style = resizedTextStyle,
        onTextLayout = { result ->
            if (result.didOverflowWidth) {
                if (resizedTextStyle.fontSize.isSp && resizedTextStyle.fontSize.value > 8f) {
                    resizedTextStyle = resizedTextStyle.copy(
                        fontSize = (resizedTextStyle.fontSize.value * 0.9f).sp
                    )
                } else {
                    shouldDraw = true
                }
            } else {
                shouldDraw = true
            }
        }
    )
}

@Composable
fun TaskScreen(viewModel: TaskViewModel = viewModel()) {
    val context = LocalContext.current
    TaskScreenContent(
        tasks = viewModel.sortedTasks,
        isGeneratingSubtasks = viewModel.isGeneratingSubtasks,
        aiErrorMessage = viewModel.aiErrorMessage,
        onAddTask = { title, priority, targetDateTime -> viewModel.addTask(context, title, priority = priority, targetDateTime = targetDateTime) },
        onToggleTask = { viewModel.toggleTaskCompletion(it) },
        onDeleteTask = { viewModel.removeTask(it) },
        onEditTask = { task, newTitle, newDescription, newPriority, newTargetDateTime, newImageUrl ->
            viewModel.updateTask(context, task, newTitle, newDescription, newPriority, newTargetDateTime, newImageUrl)
        },
        onDecomposeWithAI = { task, onSuccess, onError ->
            viewModel.generateSubtasksWithAI(context, task, onSuccess, onError)
        },
        onParseImageModel = { imageUrl -> viewModel.parseImageModel(context, imageUrl) }
    )
}

@Composable
fun TaskScreenContent(
    tasks: List<Task>,
    isGeneratingSubtasks: Boolean = false,
    aiErrorMessage: String? = null,
    onAddTask: (String, Priority, LocalDateTime) -> Unit = { _, _, _ -> },
    onToggleTask: (Task) -> Unit = {},
    onDeleteTask: (Task) -> Unit = {},
    onEditTask: (Task, String, String, Priority, LocalDateTime, String?) -> Unit = { _, _, _, _, _, _ -> },
    onDecomposeWithAI: (Task, (List<String>) -> Unit, (String) -> Unit) -> Unit = { _, _, _ -> },
    onParseImageModel: (String?) -> ImageBitmap? = { null }
) {
    val context = LocalContext.current
    val dateTimeFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    var taskTitle by remember { mutableStateOf("") }
    var newTaskPriority by remember { mutableStateOf(Priority.MEDIUM) }
    var newTaskTargetDateTime by remember { mutableStateOf(LocalDateTime.now().plusDays(1)) }

    var taskToDelete by remember { mutableStateOf<Task?>(null) }
    var taskToEdit by remember { mutableStateOf<Task?>(null) }

    // Edit Task Dialog
    val task = taskToEdit
    if (task != null) {
        var editedTitle by remember(task) { mutableStateOf(task.title) }
        var editedDescription by remember(task) { mutableStateOf(task.description) }
        var editedPriority by remember(task) { mutableStateOf(task.priority) }
        var editedTargetDateTime by remember(task) { mutableStateOf(task.targetDateTime) }
        var editedImageUrl by remember(task) { mutableStateOf(task.imageUrl) }
        var successMsg by remember(task) { mutableStateOf("") }

        // Photo Picker Launcher (passes selected Uri string directly)
        val imagePickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            uri?.let {
                editedImageUrl = it.toString()
            }
        }

        Dialog(
            onDismissRequest = { taskToEdit = null }
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AutoResizedText(
                        text = "Edit Task Details",
                        style = MaterialTheme.typography.titleLarge
                    )

                    OutlinedTextField(
                        value = editedTitle,
                        onValueChange = { editedTitle = it },
                        label = { AutoResizedText(text = "Task Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editedDescription,
                        onValueChange = { editedDescription = it },
                        label = { AutoResizedText(text = "Description / Notes") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AutoResizedText(
                            text = "Priority",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Priority.entries.forEach { priority ->
                                FilterChip(
                                    modifier = Modifier.wrapContentWidth(),
                                    selected = editedPriority == priority,
                                    onClick = { editedPriority = priority },
                                    label = {
                                        AutoResizedText(
                                            text = priority.name.lowercase()
                                                .replaceFirstChar { it.uppercase() }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AutoResizedText(
                            text = "Target Completion Date & Time",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            val newDate = LocalDate.of(year, month + 1, dayOfMonth)
                                            editedTargetDateTime = LocalDateTime.of(
                                                newDate,
                                                editedTargetDateTime.toLocalTime()
                                            )
                                        },
                                        editedTargetDateTime.year,
                                        editedTargetDateTime.monthValue - 1,
                                        editedTargetDateTime.dayOfMonth
                                    ).show()
                                },
                                modifier = Modifier.wrapContentWidth()
                            ) {
                                AutoResizedText(text = editedTargetDateTime.format(dateFormatter))
                            }

                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            val newTime = LocalTime.of(hourOfDay, minute)
                                            editedTargetDateTime = LocalDateTime.of(
                                                editedTargetDateTime.toLocalDate(),
                                                newTime,
                                            )
                                        },
                                        editedTargetDateTime.hour,
                                        editedTargetDateTime.minute,
                                        true,
                                    ).show()
                                },
                                modifier = Modifier.wrapContentWidth()
                            ) {
                                AutoResizedText(text = editedTargetDateTime.format(timeFormatter))
                            }
                        }
                    }

                    // Attached Image Section
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AutoResizedText(
                            text = "תמונה מצורפת",
                            style = MaterialTheme.typography.labelLarge
                        )

                        val imageBitmap = onParseImageModel(editedImageUrl)
                        if (imageBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        imagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {

                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = "Task Image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "לחץ להחלפת תמונה",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { editedImageUrl = null },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove Image",
                                        tint = Color.White
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                AutoResizedText(text = "בחר תמונה מהמכשיר")
                            }
                        }
                    }

                    // Gemini AI Decomposition Button
                    Button(
                        onClick = {
                            onDecomposeWithAI(
                                task,
                                { successMsg = "תת-משימות נוצרו בהצלחה!" },
                                { }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isGeneratingSubtasks) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AutoResizedText(text = "יוצר משימות משנה ב-AI...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            AutoResizedText(text = "🪄 פרק למשימות משנה (Gemini AI)")
                        }
                    }

                    if (aiErrorMessage != null) {
                        Text(
                            text = aiErrorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else if (successMsg.isNotBlank()) {
                        Text(
                            text = successMsg,
                            color = Color(0xFF2E7D32), // Green color for success
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { taskToEdit = null }) {
                            AutoResizedText(text = "Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (editedTitle.isNotBlank()) {
                                    onEditTask(
                                        task,
                                        editedTitle.trim(),
                                        editedDescription.trim(),
                                        editedPriority,
                                        editedTargetDateTime,
                                        editedImageUrl
                                    )
                                    Toast.makeText(context, "Task updated", Toast.LENGTH_SHORT)
                                        .show()
                                    taskToEdit = null
                                }
                            }
                        ) {
                            AutoResizedText(text = "Save")
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    taskToDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = {
                AutoResizedText(text = "Delete Task")
            },
            text = { Text(text = "Are you sure you want to delete \"${task.title}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(task)
                        Toast.makeText(context, "Task deleted", Toast.LENGTH_LONG).show()
                        taskToDelete = null
                    }
                ) {
                    AutoResizedText(text = "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    Toast.makeText(context, "Delete cancelled", Toast.LENGTH_LONG).show()
                    taskToDelete = null
                }) {
                    AutoResizedText(text = "Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        AutoResizedText(
            text = "Task Manager",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedTextField(
            value = taskTitle,
            onValueChange = { taskTitle = it },
            label = {
                AutoResizedText(text = "New Task Title")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Priority.entries.forEach { priority ->
                    FilterChip(
                        selected = newTaskPriority == priority,
                        onClick = { newTaskPriority = priority },
                        label = {
                            AutoResizedText(
                                text = priority.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        }
                    )
                }
            }

            Button(onClick = {
                if (taskTitle.isNotBlank()) {
                    onAddTask(taskTitle.trim(), newTaskPriority, newTaskTargetDateTime)
                    taskTitle = ""
                    newTaskPriority = Priority.MEDIUM
                    newTaskTargetDateTime = LocalDateTime.now().plusDays(1)
                }
            }) {
                AutoResizedText(text = "Add")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tasks, key = { it.id }) { task ->
                TaskItem(
                    task = task,
                    dateTimeFormatter = dateTimeFormatter,
                    onParseImageModel = onParseImageModel,
                    onToggle = { onToggleTask(task) },
                    onDelete = { taskToDelete = task },
                    onClick = { taskToEdit = task }
                )
            }
        }
    }
}

@Composable
fun TaskItem(
    task: Task,
    dateTimeFormatter: DateTimeFormatter,
    onParseImageModel: (String?) -> ImageBitmap? = { null },
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() }
            )

            val imageBitmap = onParseImageModel(task.imageUrl)
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Task thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                AutoResizedText(
                    text = task.title,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (task.description.isNotBlank()) {
                    AutoResizedText(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AutoResizedText(
                    text = "Target: ${task.targetDateTime.format(dateTimeFormatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PriorityBadge(priority = task.priority)
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Task")
            }
        }
    }
}

@Composable
fun PriorityBadge(priority: Priority) {
    val (bgColor, contentColor) = when (priority) {
        Priority.HIGH -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        Priority.MEDIUM -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        Priority.LOW -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        color = bgColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.small
    ) {
        AutoResizedText(
            text = priority.name.lowercase().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TaskScreenPreview() {
    val sampleTasks = listOf(
        Task(title = "Buy groceries", isCompleted = false, priority = Priority.HIGH),
        Task(title = "Finish project", isCompleted = true, priority = Priority.MEDIUM),
        Task(title = "Go for a run", isCompleted = false, priority = Priority.LOW)
    )
    VisualTaskMgrTheme {
        Surface {
            TaskScreenContent(
                tasks = sampleTasks,
                onAddTask = { _, _, _ -> },
                onToggleTask = {},
                onDeleteTask = {}
            )
        }
    }
}
