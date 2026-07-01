package com.arkai.aria.ui.checkin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arkai.aria.data.events.LifeEventPublisher
import com.arkai.aria.data.events.LifeEventType
import kotlinx.coroutines.launch

/**
 * CheckInSheet — Composable that displays the evening check-in flow inside a Bottom Sheet.
 *
 * Design guidelines:
 *   1. Conversational framing: "Before today ends... how did it go?"
 *   2. Minimal friction: One tap mood selection.
 *   3. Optional quick-chips for obstacles (no free text typing to keep it fast).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInSheet(
    onComplete: (moodValue: Int, moodLabel: String, obstacles: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedMood by remember { mutableStateOf<Int?>(null) }
    val selectedObstacles = remember { mutableStateListOf<String>() }
    var isSaving by remember { mutableStateOf(false) }

    val moods = listOf(
        Triple(4, "😍", "Great"),
        Triple(3, "🙂", "Good"),
        Triple(2, "😕", "Difficult"),
        Triple(1, "😫", "Bad")
    )

    val obstacleChips = listOf(
        "Too busy",
        "Low energy",
        "Unexpected work",
        "Family",
        "Health",
        "Other"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Before today ends…",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "How did it go?",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Mood Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            moods.forEach { (value, emoji, label) ->
                val isSelected = selectedMood == value
                Card(
                    modifier = Modifier
                        .size(80.dp)
                        .clickable { selectedMood = value },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(text = emoji, fontSize = 28.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // Show obstacles only if mood is selected
        if (selectedMood != null) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "What got in the way? (Optional)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Obstacle Chips FlowRow equivalent using Row/Column
            Column(modifier = Modifier.fillMaxWidth()) {
                val chunks = obstacleChips.chunked(3)
                chunks.forEach { rowChips ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowChips.forEach { chip ->
                            val isChipSelected = selectedObstacles.contains(chip)
                            FilterChip(
                                selected = isChipSelected,
                                onClick = {
                                    if (isChipSelected) {
                                        selectedObstacles.remove(chip)
                                    } else {
                                        selectedObstacles.add(chip)
                                    }
                                },
                                label = { Text(chip) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        // Fill extra spaces for alignment if chunk size < 3
                        repeat(3 - rowChips.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Save / Complete Button
        Button(
            onClick = {
                val mood = selectedMood ?: return@Button
                val moodLabel = moods.find { it.first == mood }?.third ?: "Unknown"
                onComplete(mood, moodLabel, selectedObstacles.toList())
                onDismiss()
            },
            enabled = selectedMood != null,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Complete Check-in",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}
