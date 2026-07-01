package com.arkai.aria.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.theme.AriaShapes
import com.arkai.aria.ui.theme.AriaTypography
import kotlinx.coroutines.launch

@Composable
fun ApiKeySetupScreen(
    onBack: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val apiKey by viewModel.geminiApiKey.collectAsState()
    var inputText by remember { mutableStateOf(apiKey) }
    var isTesting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AriaTopAppBar(title = "Gemini API Setup", showBackButton = true, onBack = onBack)

        Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
            Text(
                "API Key Configuration",
                style = AriaTypography.displayLG,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "KEDai uses Google's Gemini AI to power its conversations and reasoning. Since KEDai is a personal app running locally, you must provide your own Gemini API key.",
                style = AriaTypography.bodyMD,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Gemini API Key") },
                leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = AriaShapes.buttonShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    viewModel.setGeminiApiKey(inputText)
                    isTesting = true
                    // Simulate a simple connection test by waiting and returning success
                    scope.launch {
                        kotlinx.coroutines.delay(1000)
                        isTesting = false
                        android.widget.Toast.makeText(context, "API Key Saved", android.widget.Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = AriaShapes.buttonShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                enabled = !isTesting && inputText.isNotBlank(),
            ) {
                if (isTesting) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                } else {
                    Text("Save & Connect", style = AriaTypography.bodyLG)
                }
            }

            Spacer(Modifier.height(16.dp))

            TextButton(
                onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                        data = android.net.Uri.parse("https://aistudio.google.com/app/apikey")
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Get a free Gemini API key", color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}
