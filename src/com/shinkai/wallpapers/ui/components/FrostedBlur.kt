package com.shinkai.wallpapers.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onLayoutRectChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shinkai.wallpapers.data.theme.HapticStrength
import com.shinkai.wallpapers.data.theme.MotionSpeed

val LocalBlurIntensityDp = compositionLocalOf { 18.dp }
val LocalCardCornerDp = compositionLocalOf { 24.dp }
val LocalMotionSpeed = compositionLocalOf { MotionSpeed.SMOOTH }
val LocalHapticStrength = compositionLocalOf { HapticStrength.CRISP }

/**
 * Records a subtree into [backdropLayer] during the draw pass so sibling chrome
 * can sample and blur what scrolls behind it without re-triggering composition.
 */
fun Modifier.recordBackdrop(backdropLayer: GraphicsLayer): Modifier =
    drawWithContent {
        backdropLayer.record {
            this@drawWithContent.drawContent()
        }
        drawLayer(backdropLayer)
    }

@Stable
private class BackdropOriginState {
    var positionInRoot by mutableStateOf(IntOffset.Zero)
}

/**
 * Soft progressive frosted blur feather at the bottom edge behind the floating navigation bar
 * using Compose 1.13 BlurRadiusSpec.verticalGradient (ported from Auriya).
 */
@Composable
fun ProgressiveBottomBackdropScrim(
    backdropLayer: GraphicsLayer?,
    scrimColor: Color,
    modifier: Modifier = Modifier,
    maxBlurRadius: Dp = 20.dp,
) {
    val effectiveBlur = minOf(maxBlurRadius, LocalBlurIntensityDp.current)
    if (backdropLayer == null || effectiveBlur <= 0.dp) return
    val origin = remember { BackdropOriginState() }

    Box(
        modifier =
            modifier
                .onLayoutRectChanged(debounceMillis = 0L, throttleMillis = 0L) { bounds ->
                    val next = bounds.positionInRoot
                    if (origin.positionInRoot != next) {
                        origin.positionInRoot = next
                    }
                }
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.32f to Color.Black,
                                1f to Color.Black,
                            ),
                        blendMode = BlendMode.DstIn,
                    )
                },
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .blur {
                        blurRadiusSpec =
                            BlurRadiusSpec.verticalGradient(
                                startRadius = 0.dp,
                                endRadius = effectiveBlur,
                            )
                        edgeTreatment = BlurredEdgeTreatment.Rectangle
                    }
                    .drawBehind {
                        clipRect {
                            val offset = origin.positionInRoot
                            translate(left = -offset.x.toFloat(), top = -offset.y.toFloat()) {
                                drawLayer(backdropLayer)
                            }
                        }
                        drawRect(
                            brush =
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.48f to scrimColor.copy(alpha = 0.38f),
                                    1f to scrimColor.copy(alpha = 0.76f),
                                ),
                        )
                    },
        )
    }
}

/**
 * Ref-counted state controlling background frosted blur behind active modal bottom sheets
 * (ported from Auriya).
 */
@Stable
class ModalBlurState {
    private var activeCount by mutableIntStateOf(0)

    val isBlurred: Boolean
        get() = activeCount > 0

    fun acquire() {
        activeCount += 1
    }

    fun release() {
        activeCount = (activeCount - 1).coerceAtLeast(0)
    }
}

val LocalModalBlurState = compositionLocalOf<ModalBlurState?> { null }

private val ModalBlurSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)

/**
 * Applies Compose 1.13 uniform blur and subtle depth recede when a modal sheet is open.
 */
@Composable
fun Modifier.modalBackdropBlur(
    state: ModalBlurState,
    maxBlur: Dp = 18.dp,
): Modifier {
    val targetBlur = (LocalBlurIntensityDp.current * 0.85f).coerceAtMost(maxBlur)
    val progressState =
        animateFloatAsState(
            targetValue = if (state.isBlurred) 1f else 0f,
            animationSpec = ModalBlurSpring,
            label = "modal-backdrop-blur",
        )
    return graphicsLayer {
        val s = 1f - progressState.value * 0.03f
        scaleX = s
        scaleY = s
    }.blur {
        val radius = targetBlur * progressState.value
        blurRadiusSpec = BlurRadiusSpec.uniform(if (radius > 0.5.dp) radius else 0.dp)
        edgeTreatment = BlurredEdgeTreatment.Rectangle
    }
}

@Composable
fun ProvideModalBlurState(
    state: ModalBlurState = remember { ModalBlurState() },
    content: @Composable (ModalBlurState) -> Unit,
) {
    CompositionLocalProvider(LocalModalBlurState provides state) {
        content(state)
    }
}

/**
 * Frosted ModalBottomSheet that blurs the backdrop cleanly on Android 12+ (ported from Auriya).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrostedModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle: (@Composable () -> Unit)? = { BottomSheetDefaults.DragHandle() },
    content: @Composable ColumnScope.() -> Unit,
) {
    val modalBlur = LocalModalBlurState.current
    val shouldBlur =
        sheetState.targetValue != SheetValue.Hidden || sheetState.currentValue != SheetValue.Hidden
    DisposableEffect(modalBlur, shouldBlur) {
        if (modalBlur != null && shouldBlur) {
            modalBlur.acquire()
            onDispose { modalBlur.release() }
        } else {
            onDispose {}
        }
    }

    val blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocalBlurIntensityDp.current > 0.dp
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = shape,
        containerColor =
            if (blurEnabled) {
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.80f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        scrimColor =
            if (blurEnabled) {
                MaterialTheme.colorScheme.scrim.copy(alpha = 0.24f)
            } else {
                MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f)
            },
        dragHandle = dragHandle,
        content = content,
    )
}
