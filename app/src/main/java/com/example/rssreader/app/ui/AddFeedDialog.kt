package com.example.rssreader.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.rssreader.app.viewmodel.AddFeedUiState
import com.example.rssreader.app.viewmodel.AddFeedViewModel

/**
 * Dialog for adding a new RSS feed subscription.
 * 
 * Features:
 * - Input field for RSS feed URL
 * - URL format validation
 * - Loading indicator during addition
 * - Error message display
 * - Success callback on feed added
 * 
 * Requirements: 1.1, 1.4, 10.1, 10.4
 */
@Composable
fun AddFeedDialog(
    onDismiss: () -> Unit,
    onFeedAdded: () -> Unit,
    viewModel: AddFeedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var url by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    
    // Handle success state
    LaunchedEffect(uiState) {
        if (uiState is AddFeedUiState.Success) {
            onFeedAdded()
            viewModel.resetState()
        }
    }
    
    AlertDialog(
        onDismissRequest = {
            if (uiState !is AddFeedUiState.Loading) {
                viewModel.resetState()
                onDismiss()
            }
        },
        title = {
            Text("添加订阅源")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        urlError = null
                    },
                    label = { Text("RSS订阅源URL") },
                    placeholder = { Text("https://example.com/feed.xml") },
                    singleLine = true,
                    isError = urlError != null,
                    supportingText = {
                        if (urlError != null) {
                            Text(
                                text = urlError!!,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    enabled = uiState !is AddFeedUiState.Loading,
                    modifier = Modifier.fillMaxWidth()
                )
                
                // Show error message from state
                if (uiState is AddFeedUiState.Error) {
                    Text(
                        text = (uiState as AddFeedUiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                
                // Show loading indicator
                if (uiState is AddFeedUiState.Loading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "正在添加...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    // Validate URL
                    if (url.isBlank()) {
                        urlError = "请输入URL"
                        return@TextButton
                    }
                    
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        urlError = "URL必须以http://或https://开头"
                        return@TextButton
                    }
                    
                    // Add feed
                    viewModel.addFeed(url)
                },
                enabled = uiState !is AddFeedUiState.Loading
            ) {
                Text("添加")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    viewModel.resetState()
                    onDismiss()
                },
                enabled = uiState !is AddFeedUiState.Loading
            ) {
                Text("取消")
            }
        }
    )
}
