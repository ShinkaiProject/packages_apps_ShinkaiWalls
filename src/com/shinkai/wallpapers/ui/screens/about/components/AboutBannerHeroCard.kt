package com.shinkai.wallpapers.ui.screens.about.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shinkai.wallpapers.R
import com.shinkai.wallpapers.ui.theme.ExpTitleTypography

/**
 * PixelOS / Shinkai Settings-style hero banner card with diagonal soft-light Monet gradient,
 * centered Shinkai logo vector, and "Shinkai Project" title.
 */
@Composable
fun AboutBannerHeroCard(
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val surfaceDeep = Color(0xFF0F1410)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(206.dp)
                .clip(RoundedCornerShape(28.dp))
                .drawWithCache {
                    val baseBrush =
                        Brush.linearGradient(
                            colorStops =
                                arrayOf(
                                    0.0f to surfaceDeep,
                                    0.42f to Color(0xFF1E2620),
                                    0.74f to primary.copy(alpha = 0.42f),
                                    1.0f to primaryContainer.copy(alpha = 0.55f),
                                ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                        )
                    val beamBrush =
                        Brush.linearGradient(
                            colorStops =
                                arrayOf(
                                    0.0f to Color.Transparent,
                                    0.38f to Color.White.copy(alpha = 0.14f),
                                    0.54f to Color.White.copy(alpha = 0.32f),
                                    0.72f to Color.White.copy(alpha = 0.10f),
                                    1.0f to Color.Transparent,
                                ),
                            start = Offset(size.width * 0.12f, size.height * 0.95f),
                            end = Offset(size.width * 0.92f, size.height * 0.05f),
                        )
                    val softGlow =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                            center = Offset(size.width * 0.78f, size.height * 0.32f),
                            radius = size.width * 0.65f,
                        )
                    onDrawBehind {
                        drawRect(brush = baseBrush)
                        drawRect(brush = beamBrush)
                        drawRect(brush = softGlow)
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_shinkai_logo),
                contentDescription = "Shinkai Project",
                tint = Color.White,
                modifier = Modifier.size(width = 44.dp, height = 64.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Shinkai Project",
                style = ExpTitleTypography.titleLarge.copy(fontSize = 28.sp),
                color = Color.White,
            )
        }
    }
}
