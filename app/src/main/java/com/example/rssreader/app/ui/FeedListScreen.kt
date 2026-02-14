package com.example.rssreader.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.rssreader.app.util.ShowErrorSnackbar
import com.example.rssreader.app.viewmodel.FeedListUiState
import com.example.rssreader.app.viewmodel.FeedListViewModel
import com.example.rssreader.domain.model.Feed
import java.text.SimpleDateFormat
import java.util.*

/**
 * Feed list screen displaying all RSS feed subscriptions.
 * 
 * Features:
 * - Display list of feeds with title, description, and last updated time
 * - Pull-to-refresh to reload feeds
 * - Delete feeds with swipe or menu action
 * - Add new feeds via FAB
 * - Loading and error states
 * 
 * Requirements: 1.2, 2.1
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedListScreen(
    onFeedClick: (String) -> Unit,
    onAddFeedClick: () -> Unit,
    viewModel: FeedListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddFeedDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RSS订阅源") },
                actions = {
                    IconButton(onClick = { viewModel.loadFeeds() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddFeedDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "添加订阅源")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is FeedListUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                
                is FeedListUiState.Success -> {
                    if (state.feeds.isEmpty()) {
                        EmptyFeedListMessage(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        FeedList(
                            feeds = state.feeds,
                            onFeedClick = onFeedClick,
                            onRefreshFeed = { feedId -> viewModel.refreshFeed(feedId) },
                            onDeleteFeed = { feedId -> viewModel.deleteFeed(feedId) }
                        )
                    }
                }
                
                is FeedListUiState.Error -> {
                    // Show previous feeds if available, otherwise show error message
                    if (state.previousFeeds != null && state.previousFeeds.isNotEmpty()) {
                        FeedList(
                            feeds = state.previousFeeds,
                            onFeedClick = onFeedClick,
                            onRefreshFeed = { feedId -> viewModel.refreshFeed(feedId) },
                            onDeleteFeed = { feedId -> viewModel.deleteFeed(feedId) }
                        )
                    } else {
                        ErrorMessage(
                            message = state.message,
                            onRetry = { viewModel.loadFeeds() },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    
                    // Show error snackbar
                    ShowErrorSnackbar(
                        error = state.error,
                        snackbarHostState = snackbarHostState,
                        onRetry = if (state.isRetryable) {
                            { viewModel.loadFeeds() }
                        } else null,
                        onErrorShown = { viewModel.clearError() }
                    )
                }
            }
        }
    }
    
    if (showAddFeedDialog) {
        AddFeedDialog(
            onDismiss = { showAddFeedDialog = false },
            onFeedAdded = {
                showAddFeedDialog = false
                viewModel.loadFeeds()
            }
        )
    }
}

@Composable
private fun FeedList(
    feeds: List<Feed>,
    onFeedClick: (String) -> Unit,
    onRefreshFeed: (String) -> Unit,
    onDeleteFeed: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(feeds, key = { it.id }) { feed ->
            FeedListItem(
                feed = feed,
                onClick = { onFeedClick(feed.id) },
                onRefresh = { onRefreshFeed(feed.id) },
                onDelete = { onDeleteFeed(feed.id) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedListItem(
    feed: Feed,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = feed.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = feed.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = "最后更新: ${formatTimestamp(feed.lastUpdated)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "更多选项"
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("刷新") },
                            onClick = {
                                showMenu = false
                                onRefresh()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("删除") },
                            onClick = {
                                showMenu = false
                                onDelete()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFeedListMessage(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "暂无订阅源",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "点击右下角的 + 按钮添加订阅源",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorMessage(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "加载失败",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("重试")
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
