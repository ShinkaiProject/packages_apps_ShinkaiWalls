package com.shinkai.wallpapers.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shinkai.wallpapers.R
import com.shinkai.wallpapers.data.theme.DarkThemeMode
import com.shinkai.wallpapers.data.theme.HapticStrength
import com.shinkai.wallpapers.data.theme.MotionSpeed
import com.shinkai.wallpapers.ui.components.ExpressiveSelectableCard
import com.shinkai.wallpapers.ui.screens.settings.components.SettingsSubsection
import com.shinkai.wallpapers.ui.screens.settings.components.itemShapeFor
import com.shinkai.wallpapers.ui.theme.ExpTitleTypography
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val themePrefs by viewModel.themePrefs.collectAsStateWithLifecycle()

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        // --- 1. TOP PINNED HEADER AREA ---
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledIconButton(
                onClick = onBack,
                shape = CircleShape,
                colors =
                    IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            AnimatedContent(
                targetState = themePrefs.darkThemeMode,
                transitionSpec = {
                    (fadeIn(tween(220, easing = EaseOutCubic)) +
                            slideInVertically(initialOffsetY = { -it / 3 }))
                        .togetherWith(
                            fadeOut(tween(160, easing = EaseInCubic)) +
                                slideOutVertically(targetOffsetY = { it / 3 })
                        )
                },
                label = "AppearanceHeaderTransition",
            ) { _ ->
                Column {
                    Text(
                        text = stringResource(R.string.appearance_title),
                        style = ExpTitleTypography.titleLarge.copy(fontSize = 27.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.appearance_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // --- 2. FOREGROUND STACKED CARD SHEET ---
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 20.dp,
                        bottom = 40.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // --- 1. THEME MODE (Auriya ExpressiveSelectableCard stack) ---
                item(key = "theme_mode", contentType = "subsection") {
                    SettingsSubsection(
                        title = stringResource(R.string.settings_theme_mode),
                    ) {
                        ExpressiveSelectableCard(
                            selected = themePrefs.darkThemeMode == DarkThemeMode.FOLLOW_SYSTEM,
                            onClick = { viewModel.setDarkThemeMode(DarkThemeMode.FOLLOW_SYSTEM) },
                            title = stringResource(R.string.settings_theme_system),
                            subtitle = stringResource(R.string.appearance_follow_system_desc),
                            leadingIcon = Icons.Rounded.BrightnessAuto,
                            shape = itemShapeFor(0, 3),
                        )
                        ExpressiveSelectableCard(
                            selected = themePrefs.darkThemeMode == DarkThemeMode.LIGHT,
                            onClick = { viewModel.setDarkThemeMode(DarkThemeMode.LIGHT) },
                            title = stringResource(R.string.settings_theme_light),
                            subtitle = stringResource(R.string.appearance_light_desc),
                            leadingIcon = Icons.Rounded.LightMode,
                            shape = itemShapeFor(1, 3),
                        )
                        ExpressiveSelectableCard(
                            selected = themePrefs.darkThemeMode == DarkThemeMode.DARK,
                            onClick = { viewModel.setDarkThemeMode(DarkThemeMode.DARK) },
                            title = stringResource(R.string.settings_theme_dark),
                            subtitle = stringResource(R.string.appearance_dark_desc),
                            leadingIcon = Icons.Rounded.DarkMode,
                            shape = itemShapeFor(2, 3),
                        )
                    }
                }

                // --- 2. MOTION, GLASS & FEEL (Auriya customizations) ---
                item(key = "expressive_feel", contentType = "subsection") {
                    SettingsSubsection(title = stringResource(R.string.appearance_expressive_feel)) {
                        SliderSettingItem(
                            icon = Icons.Rounded.BlurOn,
                            title = stringResource(R.string.appearance_blur_title),
                            subtitle = stringResource(R.string.appearance_blur_desc),
                            valueLabel =
                                if (themePrefs.blurRadiusDp == 0) {
                                    stringResource(R.string.appearance_off)
                                } else {
                                    "${themePrefs.blurRadiusDp} dp"
                                },
                            value = themePrefs.blurRadiusDp.toFloat(),
                            valueRange = 0f..28f,
                            onValueChange = { viewModel.setBlurRadiusDp(it.roundToInt()) },
                            shape = itemShapeFor(0, 4),
                        )

                        val speeds = MotionSpeed.entries
                        val speedIdx = speeds.indexOf(themePrefs.motionSpeed).coerceAtLeast(0)
                        SliderSettingItem(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.appearance_motion_title),
                            subtitle = stringResource(R.string.appearance_motion_desc),
                            valueLabel =
                                if (themePrefs.motionSpeed == MotionSpeed.OFF) {
                                    stringResource(R.string.appearance_off)
                                } else {
                                    themePrefs.motionSpeed.label
                                },
                            value = speedIdx.toFloat(),
                            valueRange = 0f..speeds.lastIndex.toFloat(),
                            steps = speeds.size - 2,
                            onValueChange = {
                                speeds.getOrNull(it.roundToInt())?.let(viewModel::setMotionSpeed)
                            },
                            shape = itemShapeFor(1, 4),
                        )

                        SliderSettingItem(
                            icon = Icons.Rounded.RoundedCorner,
                            title = stringResource(R.string.appearance_corners_title),
                            subtitle = stringResource(R.string.appearance_corners_desc),
                            valueLabel = "${themePrefs.cardCornerDp} dp",
                            value = themePrefs.cardCornerDp.toFloat(),
                            valueRange = 14f..32f,
                            onValueChange = { viewModel.setCardCornerDp(it.roundToInt()) },
                            shape = itemShapeFor(2, 4),
                        )

                        val strengths = HapticStrength.entries
                        val hapticIdx = strengths.indexOf(themePrefs.hapticStrength).coerceAtLeast(0)
                        val hapticLabel =
                            when (themePrefs.hapticStrength) {
                                HapticStrength.OFF -> stringResource(R.string.appearance_off)
                                HapticStrength.SOFT -> stringResource(R.string.appearance_haptic_soft)
                                HapticStrength.CRISP -> stringResource(R.string.appearance_haptic_crisp)
                            }
                        SliderSettingItem(
                            icon = Icons.Rounded.Vibration,
                            title = stringResource(R.string.appearance_haptics_title),
                            subtitle = stringResource(R.string.appearance_haptics_desc),
                            valueLabel = hapticLabel,
                            value = hapticIdx.toFloat(),
                            valueRange = 0f..strengths.lastIndex.toFloat(),
                            steps = strengths.size - 2,
                            onValueChange = {
                                strengths.getOrNull(it.roundToInt())?.let(viewModel::setHapticStrength)
                            },
                            shape = itemShapeFor(3, 4),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderSettingItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    shape: Shape,
    steps: Int = 0,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = valueLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
