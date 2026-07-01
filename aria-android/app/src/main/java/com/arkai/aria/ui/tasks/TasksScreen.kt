package com.arkai.aria.ui.tasks

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arkai.aria.data.db.entities.HabitEntity
import com.arkai.aria.data.db.entities.TaskEntity
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.components.MenuItem
import com.arkai.aria.ui.theme.*
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Screen: Tasks & Habits — two-tab view.
 *
 * Tasks tab: priority-sorted list with checkboxes.
 * Habits tab: grid of habit cards with streak flames.
 */
@Composable
fun TasksScreen(
    onNavigateToSettings: () -> Unit = {},
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val activeTasks by viewModel.activeTasks.collectAsState()
    val completedTasks by viewModel.completedTasks.collectAsState()
    val habits by viewModel.habits.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tasks (${activeTasks.size})", "Habits (${habits.size})")

    // Add dialogs
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            AriaTopAppBar(
                title = "KEDai",
                menuItems = listOf(
                    MenuItem("Settings", Icons.Outlined.Settings) { onNavigateToSettings() },
                ),
            )

            // Tab bar
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {},
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                style = AriaTypography.labelSM,
                                color = if (selectedTab == index) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                0 -> TasksTab(
                    modifier = Modifier.weight(1f),
                    activeTasks = activeTasks,
                    completedTasks = completedTasks,
                    onToggleComplete = { viewModel.toggleTaskComplete(it) },
                    onDelete = { viewModel.deleteTask(it) },
                )
                1 -> HabitsTab(
                    modifier = Modifier.weight(1f),
                    habits = habits,
                    onComplete = { viewModel.completeHabit(it) },
                    onDelete = { viewModel.deleteHabit(it) },
                )
            }
        }

        // FAB
        FloatingActionButton(
            onClick = {
                if (selectedTab == 0) showAddTaskDialog = true
                else showAddHabitDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add")
        }
    }

    // ── Add Task Dialog ──
    if (showAddTaskDialog) {
        AddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, priority ->
                viewModel.createTask(title = title, priority = priority)
                showAddTaskDialog = false
            },
        )
    }

    // ── Add Habit Dialog ──
    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onConfirm = { name, emoji ->
                viewModel.createHabit(name = name, emoji = emoji)
                showAddHabitDialog = false
            },
        )
    }
}

@Composable
private fun TasksTab(
    modifier: Modifier = Modifier,
    activeTasks: List<TaskEntity>,
    completedTasks: List<TaskEntity>,
    onToggleComplete: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        if (activeTasks.isEmpty() && completedTasks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AriaShapes.cardShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Outlined.TaskAlt, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("No tasks yet", style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
                    Text("Tap + to create your first task", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (activeTasks.isNotEmpty()) {
            item {
                Text("Active", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(activeTasks, key = { it.id }) { task ->
                TaskCard(task = task, onToggle = { onToggleComplete(task) }, onDelete = { onDelete(task) })
            }
        }

        if (completedTasks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Completed", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(completedTasks.take(5), key = { it.id }) { task ->
                TaskCard(task = task, onToggle = { onToggleComplete(task) }, onDelete = { onDelete(task) })
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val priorityColor = when (task.priority) {
        "high" -> MaterialTheme.colorScheme.error
        "medium" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AriaShapes.cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Checkbox
        IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
            if (task.isCompleted) {
                Icon(
                    Icons.Filled.Check, "Complete",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(2.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        // Task text
        Column(modifier = Modifier.weight(1f)) {
            Text(
                task.title,
                style = AriaTypography.bodyLG,
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (task.description != null) {
                Text(
                    task.description,
                    style = AriaTypography.labelSM,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Priority badge
        Box(
            modifier = Modifier
                .clip(AriaShapes.pillShape)
                .background(priorityColor.copy(alpha = 0.15f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                task.priority.replaceFirstChar { it.uppercase() },
                style = AriaTypography.labelSM,
                color = priorityColor,
            )
        }
    }
}

@Composable
private fun HabitsTab(
    modifier: Modifier = Modifier,
    habits: List<HabitEntity>,
    onComplete: (HabitEntity) -> Unit,
    onDelete: (HabitEntity) -> Unit,
) {
    if (habits.isEmpty()) {
        Box(
            modifier = modifier.padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Outlined.FitnessCenter, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text("No habits yet", style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
                Text("Tap + to start building habits", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
        ) {
            items(habits, key = { it.id }) { habit ->
                HabitCard(habit = habit, onComplete = { onComplete(habit) })
            }
        }
    }
}

@Composable
private fun HabitCard(
    habit: HabitEntity,
    onComplete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AriaShapes.cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onComplete() }
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(habit.emoji, style = AriaTypography.displayXL)
        Spacer(Modifier.height(8.dp))
        Text(
            habit.name,
            style = AriaTypography.bodyLG,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))

        // Streak
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (habit.currentStreak > 0) {
                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                "${habit.currentStreak} day streak",
                style = AriaTypography.labelSM,
                color = if (habit.currentStreak > 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))

        // Complete button
        FilledTonalButton(
            onClick = onComplete,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Done", style = AriaTypography.labelSM)
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// Dialogs
// ═══════════════════════════════════════════════════════════════

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, priority: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("medium") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Priority", style = AriaTypography.labelSM)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("low" to "Low", "medium" to "Medium", "high" to "High").forEach { (value, label) ->
                        FilterChip(
                            selected = priority == value,
                            onClick = { priority = value },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onConfirm(title, priority) },
                enabled = title.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("✅") }
    val emojiOptions = listOf("✅", "💪", "📚", "🧘", "💧", "🏃", "😴", "🎯", "🧠", "🍎")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Pick an emoji", style = AriaTypography.labelSM)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    emojiOptions.take(5).forEach { emoji ->
                        val isSelected = selectedEmoji == emoji
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                                .clickable { selectedEmoji = emoji },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    emojiOptions.drop(5).forEach { emoji ->
                        val isSelected = selectedEmoji == emoji
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                                .clickable { selectedEmoji = emoji },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name, selectedEmoji) },
                enabled = name.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
