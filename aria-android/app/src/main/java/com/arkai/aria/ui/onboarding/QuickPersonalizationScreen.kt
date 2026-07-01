package com.arkai.aria.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import com.arkai.aria.ui.theme.*
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Screen 4: Quick Personalization
 * Wired to OnboardingViewModel — persists interests and completes onboarding.
 */
@Composable
fun QuickPersonalizationScreen(
    onDone: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val selectedSet by viewModel.selectedInterests.collectAsState()
    val isComplete by viewModel.isComplete.collectAsState()

    // Navigate when onboarding completes
    LaunchedEffect(isComplete) {
        if (isComplete) onDone()
    }

    val interests = listOf(
        Interest(Icons.Outlined.School, "Study & Exams"),
        Interest(Icons.Outlined.Work, "Work & Productivity"),
        Interest(Icons.Outlined.FitnessCenter, "Health & Fitness"),
        Interest(Icons.Outlined.Chat, "Messaging & Social"),
        Interest(Icons.Outlined.SmartToy, "Automations & Routines"),
        Interest(Icons.Outlined.Brush, "Content Creation"),
        Interest(Icons.Outlined.Psychology, "Deep Focus & Learning"),
    )

    val selectedInterests = remember { mutableStateListOf<String>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(80.dp))

        Text(
            text = "What should I\nfocus on first?",
            style = AriaTypography.displayXL,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Select the areas where KEDai can help you most. You can change this anytime.",
            style = AriaTypography.bodyLG,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        val primaryIntent by viewModel.primaryIntent.collectAsState()

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = primaryIntent,
            onValueChange = { viewModel.updatePrimaryIntent(it) },
            label = { Text("What are you working toward right now?") },
            placeholder = { Text("e.g. Preparing for GATE, lose 8 kg...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            shape = AriaShapes.cardShape
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Interest chips grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(interests) { interest ->
                val isSelected = interest.label in selectedInterests

                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.surfaceContainer,
                    label = "chipBg",
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    label = "chipBorder",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AriaShapes.cardShape)
                        .background(bgColor)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = borderColor,
                            shape = AriaShapes.cardShape,
                        )
                        .clickable {
                            if (isSelected) selectedInterests.remove(interest.label)
                            else selectedInterests.add(interest.label)
                        }
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            interest.icon, 
                            contentDescription = null, 
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = interest.label,
                            style = AriaTypography.bodyMD,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Done button — enabled only when ≥1 selected
        Button(
            onClick = {
                // Save selections and complete onboarding via ViewModel
                viewModel.updateInterests(selectedInterests.toSet())
                viewModel.advanceStep()
            },
            enabled = selectedInterests.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            shape = AriaShapes.buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("Done", style = AriaTypography.bodyLG)
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}

private data class Interest(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
)
