package com.arkai.aria.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arkai.aria.ui.theme.AriaTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Screen 1: Animated Splash Screen
 *
 * Premium entrance animation:
 * - Pulsing glow rings behind the logo
 * - Logo scales up with bounce + fade in
 * - Tagline slides up with delay
 * - Gradient progress bar at bottom
 * - Auto-navigates after animation completes
 */
@Composable
fun SplashScreen(
    onNavigateToOnboarding: () -> Unit,
    onNavigateToHome: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val isOnboardingComplete by viewModel.isOnboardingComplete.collectAsState()
    val progress = remember { Animatable(0f) }

    // Logo animations
    val logoScale = remember { Animatable(0.3f) }
    val logoAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val taglineOffset = remember { Animatable(20f) }

    // Pulsing glow ring
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowScale",
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowAlpha",
    )

    LaunchedEffect(Unit) {
        // Orchestrate entrance animations
        launch {
            logoScale.animateTo(1.1f, tween(600, easing = FastOutSlowInEasing))
            logoScale.animateTo(1f, tween(200)) // Bounce settle
        }
        launch {
            logoAlpha.animateTo(1f, tween(500))
        }
        launch {
            delay(400) // Stagger tagline
            taglineAlpha.animateTo(1f, tween(500))
            taglineOffset.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
        }
        launch {
            delay(300)
            progress.animateTo(1f, tween(1800, easing = LinearEasing))
            delay(200)
        }
    }

    // Navigate once DataStore has loaded and animation completes
    LaunchedEffect(isOnboardingComplete, progress.value) {
        if (isOnboardingComplete != null && progress.value >= 1f) {
            if (isOnboardingComplete == true) onNavigateToHome() else onNavigateToOnboarding()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        // Pulsing glow rings
        Box(
            modifier = Modifier
                .size(180.dp)
                .scale(glowScale)
                .alpha(glowAlpha)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0f),
                        ),
                    )
                ),
        )

        // Second glow ring (offset timing)
        Box(
            modifier = Modifier
                .size(240.dp)
                .scale(glowScale * 0.9f)
                .alpha(glowAlpha * 0.5f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0f),
                        ),
                    )
                ),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Animated Wordmark
            Text(
                text = "KEDai",
                style = AriaTypography.displayXL.copy(fontSize = 44.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Animated Tagline
            Text(
                text = "Your AI Life Manager",
                style = AriaTypography.bodyLG,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .alpha(taglineAlpha.value)
                    .offset(y = taglineOffset.value.dp),
            )
        }

        // Gradient progress bar at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 80.dp, vertical = 120.dp)
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = progress.value)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                            ),
                        )
                    ),
            )
        }
    }
}
