package com.shinkai.wallpapers.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage as CoilAsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest

/**
 * Coil-backed asynchronous image loader.
 * Uses Coil's non-subcomposing AsyncImage so lazy grids/lists stay free of SubcomposeLayout
 * overhead while automatically downsampling to the exact measured layout bounds.
 */
@Composable
fun AsyncImage(
    model: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallbackModel: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    @Suppress("UNUSED_PARAMETER") targetMaxDim: Int = 0,
    indicatorSize: Dp = 0.dp,
    context: Context? = null,
) {
    val resolvedContext = context ?: LocalContext.current
    var useFallback by remember(model, fallbackModel) { mutableStateOf(false) }
    val activeUrl = if (useFallback && !fallbackModel.isNullOrBlank()) fallbackModel else model

    val request =
        remember(resolvedContext, activeUrl) {
            ImageRequest.Builder(resolvedContext)
                .data(activeUrl)
                .crossfade(180)
                .build()
        }

    if (indicatorSize > 0.dp) {
        var isLoading by remember(activeUrl) { mutableStateOf(!activeUrl.isNullOrBlank()) }
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            CoilAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onState = { state ->
                    when (state) {
                        is AsyncImagePainter.State.Loading -> isLoading = true
                        is AsyncImagePainter.State.Success -> isLoading = false
                        is AsyncImagePainter.State.Error -> {
                            if (!useFallback && !fallbackModel.isNullOrBlank() && fallbackModel != model) {
                                useFallback = true
                            } else {
                                isLoading = false
                            }
                        }
                        AsyncImagePainter.State.Empty -> isLoading = false
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (isLoading) {
                if (indicatorSize <= 24.dp) {
                    ShinkaiLoadingIndicator(size = indicatorSize, contained = false)
                } else {
                    ShinkaiCircularWavyProgressIndicator(
                        size = indicatorSize,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                    )
                }
            }
        }
    } else {
        CoilAsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onError = {
                if (!useFallback && !fallbackModel.isNullOrBlank() && fallbackModel != model) {
                    useFallback = true
                }
            },
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}
