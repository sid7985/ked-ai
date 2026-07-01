package com.arkai.aria.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailTriageSheet(
    onDismiss: () -> Unit,
    onDelegateToAgent: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    "Email Triage",
                    style = AriaTypography.displayLG,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                "You have 12 unread emails.",
                style = AriaTypography.bodyLG,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Fake Email 1
            EmailItem("Sarah Jenkins", "Project Alpha Launch Update", "We need to sync on the final deliverables before tomorrow's meeting...")
            Spacer(modifier = Modifier.height(12.dp))
            
            // Fake Email 2
            EmailItem("Marketing Team", "Q3 Campaign Review", "Attached are the slides for the Q3 campaign review. Please add your thoughts...")
            
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    onDelegateToAgent()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Let KEDai Triage Everything", style = AriaTypography.labelSM)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EmailItem(sender: String, subject: String, snippet: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, AriaShapes.cardShape)
            .padding(16.dp)
    ) {
        Column {
            Text(sender, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subject, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(4.dp))
            Text(snippet, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}
