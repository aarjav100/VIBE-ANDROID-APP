package com.vibe.app.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibe.app.data.model.PostIntent
import com.vibe.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    onBack: () -> Unit,
    onNavigateHome: () -> Unit,
    viewModel: CreatePostViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showIntentMenu by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onNavigateHome()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Post", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = viewModel::createPost,
                        enabled = uiState.content.isNotBlank() && !uiState.isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Post")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.error != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.error ?: "",
                            color = AccentRed,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::clearError) {
                            Text("Dismiss", color = AccentRed)
                        }
                    }
                }
            }

            // Intent Dropdown Selector
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showIntentMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text(
                        text = when (uiState.intent) {
                            PostIntent.ASK -> "Intent: Ask Help ❓"
                            PostIntent.TEACH -> "Intent: Teach/Share 💡"
                            PostIntent.VENT -> "Intent: Vent/Rant 😤"
                            PostIntent.CELEBRATE -> "Intent: Celebrate 🎉"
                            null -> "Select Post Intent (Optional)"
                        }
                    )
                }

                DropdownMenu(
                    expanded = showIntentMenu,
                    onDismissRequest = { showIntentMenu = false },
                    modifier = Modifier.fillMaxWidth().background(DarkSurface)
                ) {
                    DropdownMenuItem(
                        text = { Text("None", color = TextPrimary) },
                        onClick = {
                            viewModel.updateIntent(null)
                            showIntentMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Ask Help ❓", color = TextPrimary) },
                        onClick = {
                            viewModel.updateIntent(PostIntent.ASK)
                            showIntentMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Teach/Share 💡", color = TextPrimary) },
                        onClick = {
                            viewModel.updateIntent(PostIntent.TEACH)
                            showIntentMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Vent/Rant 😤", color = TextPrimary) },
                        onClick = {
                            viewModel.updateIntent(PostIntent.VENT)
                            showIntentMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Celebrate 🎉", color = TextPrimary) },
                        onClick = {
                            viewModel.updateIntent(PostIntent.CELEBRATE)
                            showIntentMenu = false
                        }
                    )
                }
            }

            OutlinedTextField(
                value = uiState.content,
                onValueChange = viewModel::updateContent,
                placeholder = {
                    Text(
                        text = when (uiState.intent) {
                            PostIntent.ASK -> "What do you need help with?"
                            PostIntent.TEACH -> "Share your knowledge..."
                            PostIntent.VENT -> "Get it off your chest..."
                            PostIntent.CELEBRATE -> "Share your win! 🎉"
                            null -> "What's on your mind?"
                        },
                        color = TextSecondary
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentPurple,
                    unfocusedBorderColor = DarkSurface,
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                maxLines = 15
            )
        }
    }
}
