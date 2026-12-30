package com.shinkai.wallpapers.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinkai.wallpapers.data.model.WallCategory
import com.shinkai.wallpapers.data.model.Wallpaper
import com.shinkai.wallpapers.ui.components.ShinkaiLoadingIndicator
import com.shinkai.wallpapers.ui.components.rememberRevealSeenState
import com.shinkai.wallpapers.ui.screens.home.components.HomeHeader
import com.shinkai.wallpapers.ui.screens.home.components.PinterestWallpaperCard
import com.shinkai.wallpapers.ui.screens.home.components.StackedCardSheet
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onWallpaperClick: (Wallpaper) -> Unit,
    @Suppress("UNUSED_PARAMETER") onCategoryClick: (WallCategory) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onMoreWallpapersClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.ensureLoaded(context)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreenContent(
        uiState = uiState,
        onRefresh = { viewModel.refresh(context) },
        onWallpaperClick = onWallpaperClick,
        onSettingsClick = onSettingsClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    onRefresh: () -> Unit,
    onWallpaperClick: (Wallpaper) -> Unit,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val revealState = rememberRevealSeenState()
    val isRefreshing =
        (uiState as? HomeUiState.Success)?.isRefreshing ?: (uiState is HomeUiState.Loading)
    val pullRefreshState = rememberPullToRefreshState()
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        HomeHeader(onSettingsClick = onSettingsClick)

        StackedCardSheet(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize().weight(1f),
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    coroutineScope.launch {
                        gridState.animateScrollToItem(0)
                    }
                    onRefresh()
                },
                state = pullRefreshState,
                indicator = {
                    PullToRefreshDefaults.IndicatorBox(
                        state = pullRefreshState,
                        isRefreshing = isRefreshing,
                        elevation = 0.dp,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        ShinkaiLoadingIndicator(
                            size = 32.dp,
                            contained = false,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                when (uiState) {
                    is HomeUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            ShinkaiLoadingIndicator(size = 48.dp)
                        }
                    }

                    is HomeUiState.Success -> {
                        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(2),
                            contentPadding =
                                PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 16.dp,
                                    bottom = navBottom + 104.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                items = uiState.wallpapers,
                                key = { it.assetPath },
                                contentType = { "wallpaper_card" },
                            ) { wallpaper ->
                                PinterestWallpaperCard(
                                    wallpaper = wallpaper,
                                    onClick = { onWallpaperClick(wallpaper) },
                                    context = context,
                                    revealState = revealState,
                                )
                            }
                        }
                    }

                    is HomeUiState.Error -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = uiState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}
