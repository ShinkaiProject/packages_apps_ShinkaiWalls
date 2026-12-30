package com.shinkai.wallpapers.ui.screens.home.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shinkai.wallpapers.data.model.Wallpaper
import com.shinkai.wallpapers.ui.components.AsyncImage
import com.shinkai.wallpapers.ui.components.LocalCardCornerDp
import com.shinkai.wallpapers.ui.components.RevealSeenState
import com.shinkai.wallpapers.ui.components.bouncyClickable
import com.shinkai.wallpapers.ui.components.revealOnAppear

/**
 * Clean MobileDev-style uniform wallpaper card with Auriya Modifier.Node spring press feedback
 * and staggered draw-phase reveal animation.
 */
@Composable
fun PinterestWallpaperCard(
    wallpaper: Wallpaper,
    aspectRatio: Float = 0.72f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    context: Context? = null,
    revealState: RevealSeenState? = null,
) {
    val cardCorner = LocalCardCornerDp.current
    val imageCorner = (cardCorner - 2.dp).coerceAtLeast(10.dp)
    val tagText = wallpaper.category?.takeIf { it.isNotBlank() } ?: wallpaper.folder
    val revealMod =
        if (revealState != null) {
            Modifier.revealOnAppear(key = wallpaper.assetPath, seenState = revealState)
        } else {
            Modifier
        }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .then(revealMod)
                .bouncyClickable(scaleDown = 0.96f, onClick = onClick),
        shape = RoundedCornerShape(cardCorner),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
    ) {
        Column {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .clip(RoundedCornerShape(imageCorner)),
            ) {
                AsyncImage(
                    model = wallpaper.assetPath,
                    contentDescription = wallpaper.name,
                    contentScale = ContentScale.Crop,
                    context = context,
                    modifier = Modifier.fillMaxSize(),
                )

                if (!wallpaper.folder.isNullOrBlank() && wallpaper.folder != tagText) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp),
                    ) {
                        Text(
                            text = wallpaper.folder,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = wallpaper.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!tagText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    ) {
                        Text(
                            text = tagText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
