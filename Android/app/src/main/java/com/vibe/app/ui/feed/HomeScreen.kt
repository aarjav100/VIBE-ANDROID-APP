package com.vibe.app.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibe.app.ui.components.BottomNavBar
import com.vibe.app.ui.components.PostCardSkeleton
import com.vibe.app.ui.stories.StoriesBar
import com.vibe.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToPost: (String) -> Unit,
    onNavigateToUser: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToMessages: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    var selectedNavItem by remember { mutableIntStateOf(0) }

    // Load more when reaching end
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastVisibleIndex ->
                if (lastVisibleIndex != null && lastVisibleIndex >= uiState.posts.size - 3) {
                    viewModel.loadMore()
                }
            }
    }

    // Pull to Refresh state
    val pullToRefreshState = rememberPullToRefreshState()
    if (pullToRefreshState.isRefreshing) {
        LaunchedEffect(true) {
            viewModel.refresh()
        }
    }
    LaunchedEffect(uiState.isRefreshing) {
        if (uiState.isRefreshing) {
            pullToRefreshState.startRefresh()
        } else {
            pullToRefreshState.endRefresh()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "vibe",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1).sp
                        ),
                        color = AccentPurple
                    )
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToMessages,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Messages",
                                tint = TextPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(AccentPink, CircleShape)
                                    .align(Alignment.TopEnd)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground
                )
            )
        },
        bottomBar = {
            BottomNavBar(
                selectedIndex = selectedNavItem,
                onItemSelected = { index ->
                    selectedNavItem = index
                    when (index) {
                        0 -> { /* Home - already here */ }
                        1 -> onNavigateToSearch()
                        2 -> onNavigateToCreate()
                        3 -> onNavigateToNotifications()
                        4 -> onNavigateToProfile()
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreate,
                containerColor = AccentPurple,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Post",
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(pullToRefreshState.nestedScrollConnection)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Stories bar
                item {
                    StoriesBar(
                        onStoryClick = { /* View story */ },
                        onAddStory = { /* Add story */ }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Feed tabs
                item {
                    FeedTabs(
                        selectedTab = uiState.selectedTab,
                        onTabSelected = viewModel::setTab
                    )
                }

                // Initial loading skeleton state
                if (uiState.isLoading && uiState.posts.isEmpty()) {
                    items(4) {
                        PostCardSkeleton(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
                
                // Error state (when feed fails to load and list is empty)
                else if (uiState.error != null && uiState.posts.isEmpty()) {
                    item {
                        ErrorFeedState(
                            errorMessage = uiState.error ?: "Unable to load feed",
                            onRetry = { viewModel.retry() }
                        )
                    }
                }

                // Empty feed placeholder state
                else if (uiState.posts.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyFeedState()
                    }
                }

                // Feed List
                else {
                    items(uiState.posts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            onLike = { viewModel.toggleLike(post.id) },
                            onSave = { viewModel.toggleSave(post.id) },
                            onRepost = { viewModel.repost(post.id) },
                            onClick = { onNavigateToPost(post.id) },
                            onUserClick = onNavigateToUser,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // Loading more indicator at bottom of feed
                    if (uiState.isLoading && uiState.posts.isNotEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = AccentPurple
                                )
                            }
                        }
                    }
                }
            }

            // Pull to Refresh indicator
            PullToRefreshContainer(
                state = pullToRefreshState,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = DarkSurface,
                contentColor = AccentPurple
            )
        }
    }
}

@Composable
private fun FeedTabs(
    selectedTab: FeedTab,
    onTabSelected: (FeedTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        TabRow(
            selectedTabIndex = if (selectedTab == FeedTab.FOR_YOU) 0 else 1,
            containerColor = Color.Transparent,
            contentColor = AccentPurple,
            modifier = Modifier.width(220.dp),
            divider = {},
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[if (selectedTab == FeedTab.FOR_YOU) 0 else 1]),
                    color = AccentPurple,
                    height = 3.dp
                )
            }
        ) {
            Tab(
                selected = selectedTab == FeedTab.FOR_YOU,
                onClick = { onTabSelected(FeedTab.FOR_YOU) },
                selectedContentColor = AccentPurple,
                unselectedContentColor = TextSecondary,
                text = {
                    Text(
                        "For You",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selectedTab == FeedTab.FOR_YOU) FontWeight.Bold else FontWeight.Normal
                    )
                }
            )
            Tab(
                selected = selectedTab == FeedTab.FOLLOWING,
                onClick = { onTabSelected(FeedTab.FOLLOWING) },
                selectedContentColor = AccentPurple,
                unselectedContentColor = TextSecondary,
                text = {
                    Text(
                        "Following",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selectedTab == FeedTab.FOLLOWING) FontWeight.Bold else FontWeight.Normal
                    )
                }
            )
        }
    }
}

@Composable
private fun EmptyFeedState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 80.dp, horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Explore,
            contentDescription = "Explore feed",
            modifier = Modifier.size(64.dp),
            tint = TextMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No posts yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Follow creators or search to see content in your feed.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ErrorFeedState(
    errorMessage: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 80.dp, horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CloudOff,
            contentDescription = "Error icon",
            modifier = Modifier.size(64.dp),
            tint = AccentRed.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Couldn't retrieve content",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentPurple,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Retry",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Try Again", fontWeight = FontWeight.SemiBold)
        }
    }
}
