package com.arkai.aria.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusBlockSheet(
    onDismiss: () -> Unit,
    onStartFocus: (Int) -> Unit
) {
    var minutes by remember { mutableIntStateOf(25) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Start Focus Block",
                style = AriaTypography.displayLG,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                "Silence notifications and focus.",
                style = AriaTypography.bodyMD,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(32.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(onClick = { if (minutes > 5) minutes -= 5 }) { Text("-") }
                Spacer(modifier = Modifier.width(24.dp))
                Text("$minutes min", style = AriaTypography.displayXL, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.width(24.dp))
                Button(onClick = { minutes += 5 }) { Text("+") }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    onStartFocus(minutes)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Start Focusing", style = AriaTypography.labelSM)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
