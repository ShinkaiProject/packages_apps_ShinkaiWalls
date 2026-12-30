package com.shinkai.wallpapers.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shinkai.wallpapers.data.theme.HapticStrength
import com.shinkai.wallpapers.ui.components.glass.GlassAppearance
import com.shinkai.wallpapers.ui.components.glass.GlassScope
import com.shinkai.wallpapers.ui.navigation.TopLevelDestination
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private val SelectionLeadingSpec = spring<Float>(dampingRatio = 0.7f, stiffness = 700f)
private val SelectionTrailingSpec = spring<Float>(dampingRatio = 0.8f, stiffness = 300f)
private val NavGlassAppearance =
    GlassAppearance(
        bevelWidth = 14.dp,
        extrusion = 4.dp,
        strength = 72f,
        aberration = 18f,
        blurRadius = 12.dp,
    )

@Stable
private class GlassNavSelectionState {
    var rowCoordinates: LayoutCoordinates? = null
    var target by mutableStateOf<Rect?>(null)
    var shown by mutableStateOf(false)
    var rightward = true
    val left = Animatable(0f)
    val right = Animatable(0f)
    val itemBounds = mutableMapOf<TopLevelDestination, Rect>()

    fun destinationAt(x: Float, current: TopLevelDestination?): TopLevelDestination? =
        itemBounds.entries.firstOrNull { (_, r) -> x >= r.left && x < r.right }?.key ?: current

    fun boundsOf(item: LayoutCoordinates): Rect? {
        val row = rowCoordinates ?: return null
        if (!row.isAttached || !item.isAttached) return null
        return row.localBoundingBoxOf(item, clipBounds = false)
    }
}

private suspend fun PointerInputScope.sweepSelectTab(
    state: GlassNavSelectionState,
    haptics: HapticFeedback,
    hapticStrength: HapticStrength,
    onSelect: (TopLevelDestination) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var current = state.destinationAt(down.position.x, null) ?: return@awaitEachGesture
        var sweeping = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (sweeping) change.consume()
                break
            }
            val hit = state.destinationAt(change.position.x, current)
            if (hit != null && hit != current) {
                sweeping = true
                current = hit
                onSelect(hit)
                if (hapticStrength != HapticStrength.OFF) {
                    haptics.performHapticFeedback(
                        if (hapticStrength == HapticStrength.CRISP) HapticFeedbackType.TextHandleMove
                        else HapticFeedbackType.LongPress,
                    )
                }
            }
            if (sweeping) change.consume()
        }
    }
}

/**
 * MaterialGlass-powered Floating Navigation Bar (inspired by Rahkeen/MaterialGlass):
 * - Real AGSL refractive frosted glass pill over the scrolling wallpaper grid (API 33+)
 * - Stretchy dual-spring liquid selection indicator pill
 * - Touch-and-drag sweep selection across tabs with haptic feedback
 */
@Composable
fun GlassScope.FloatingNavBar(
    currentDestination: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selection = remember { GlassNavSelectionState() }
    val haptics = LocalHapticFeedback.current
    val hapticStrength = LocalHapticStrength.current
    val blurIntensity = LocalBlurIntensityDp.current
    val navGlassAppearance =
        remember(blurIntensity) {
            NavGlassAppearance.copy(
                blurRadius = (blurIntensity * 0.65f).coerceAtMost(18.dp),
            )
        }
    val pillColor =
        if (blurIntensity > 0.dp) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
    val pillRimColor =
        lerp(MaterialTheme.colorScheme.primary, Color.White, 0.45f).copy(alpha = 0.34f)
    val selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    val monetGlassBase =
        lerp(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.primaryContainer,
            0.48f,
        )
    val glassTint =
        if (blurIntensity > 0.dp) {
            monetGlassBase.copy(alpha = 0.52f)
        } else {
            monetGlassBase.copy(alpha = 0.94f)
        }

    var lastSelected by remember { mutableStateOf(currentDestination) }
    if (lastSelected != currentDestination) {
        val targetRect = selection.itemBounds[currentDestination]
        if (targetRect != null && selection.shown) {
            selection.rightward = targetRect.center.x > (selection.left.value + selection.right.value) / 2f
            selection.target = targetRect
        }
        lastSelected = currentDestination
    }

    LaunchedEffect(selection) {
        snapshotFlow { selection.target }.filterNotNull().collect { target ->
            if (!selection.shown) {
                selection.left.snapTo(target.left)
                selection.right.snapTo(target.right)
                selection.shown = true
                return@collect
            }
            val rightward = selection.rightward
            launch {
                selection.left.animateTo(
                    target.left,
                    if (rightward) SelectionTrailingSpec else SelectionLeadingSpec,
                )
            }
            launch {
                selection.right.animateTo(
                    target.right,
                    if (rightward) SelectionLeadingSpec else SelectionTrailingSpec,
                )
            }
        }
    }

    Box(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .height(64.dp)
                    .glass(
                        cornerRadius = 32.dp,
                        tint = glassTint,
                        appearance = navGlassAppearance,
                    )
                    .graphicsLayer {
                        shape = CircleShape
                        clip = true
                    },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier =
                    Modifier
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .onPlaced { selection.rowCoordinates = it }
                        .pointerInput(selection, hapticStrength, onSelect) {
                            sweepSelectTab(selection, haptics, hapticStrength, onSelect)
                        }
                        .drawBehind {
                            val target = selection.target
                            if (!selection.shown || target == null) return@drawBehind
                            val left = selection.left.value
                            val width = selection.right.value - left
                            if (width <= 0f) return@drawBehind
                            val radius = CornerRadius(target.height / 2f)
                            drawRoundRect(
                                color = pillColor,
                                topLeft = Offset(left, target.top),
                                size = Size(width, target.height),
                                cornerRadius = radius,
                            )
                            drawRoundRect(
                                color = pillRimColor,
                                topLeft = Offset(left, target.top),
                                size = Size(width, target.height),
                                cornerRadius = radius,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = destination == currentDestination
                    val iconScale =
                        animateFloatAsState(
                            targetValue = if (selected) 1.10f else 1.0f,
                            animationSpec =
                                spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            label = "glass_nav_icon_scale",
                        )

                    val bounds = selection.itemBounds[destination]
                    val coverage =
                        if (!selection.shown || bounds == null || bounds.width <= 0f) {
                            if (selected) 1f else 0f
                        } else {
                            val overlap =
                                minOf(bounds.right, selection.right.value) -
                                    maxOf(bounds.left, selection.left.value)
                            (overlap / bounds.width).coerceIn(0f, 1f)
                        }
                    val itemColor = lerp(unselectedContentColor, selectedContentColor, coverage)

                    Row(
                        modifier =
                            Modifier
                                .height(52.dp)
                                .onPlaced { coords ->
                                    val b = selection.boundsOf(coords) ?: return@onPlaced
                                    selection.itemBounds[destination] = b
                                    if (selected) {
                                        selection.target = b
                                    }
                                }
                                .clip(CircleShape)
                                .selectable(
                                    selected = selected,
                                    onClick = { onSelect(destination) },
                                    role = Role.Tab,
                                    interactionSource = null,
                                    indication = ripple(),
                                )
                                .padding(horizontal = if (selected) 18.dp else 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = stringResource(destination.titleRes),
                            tint = itemColor,
                            modifier =
                                Modifier.size(23.dp).graphicsLayer {
                                    val s = iconScale.value
                                    scaleX = s
                                    scaleY = s
                                },
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter =
                                fadeIn(animationSpec = tween(160, delayMillis = 40)) +
                                    expandHorizontally(
                                        animationSpec =
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        expandFrom = Alignment.Start,
                                    ),
                            exit =
                                fadeOut(animationSpec = tween(120)) +
                                    shrinkHorizontally(
                                        animationSpec =
                                            spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        shrinkTowards = Alignment.Start,
                                    ),
                        ) {
                            Text(
                                text = stringResource(destination.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = selectedContentColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
