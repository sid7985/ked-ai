package com.arkai.aria.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.arkai.aria.R
import com.arkai.aria.agent.AgentLoop.AgentState

@Composable
fun AnimatedAvatar(
    agentState: AgentState,
    modifier: Modifier = Modifier
) {
    val imageRes = when (agentState) {
        is AgentState.Idle -> R.drawable.avatar_idle
        is AgentState.Thinking -> R.drawable.avatar_thinking
        is AgentState.Executing -> R.drawable.avatar_pointing
        is AgentState.WaitingConfirmation -> R.drawable.avatar_confused
        is AgentState.Responding -> R.drawable.avatar_happy
        is AgentState.Error -> R.drawable.avatar_sad
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Crossfade(targetState = imageRes, label = "avatar_animation") { res ->
            Image(
                painter = painterResource(id = res),
                contentDescription = "KEDai Avatar",
                modifier = Modifier.size(160.dp)
            )
        }
    }
}
