package com.shinkai.wallpapers.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val PressSquishSpring =
    spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1600f,
    )

private val ReleaseBounceSpring =
    spring<Float>(
        dampingRatio = 0.45f,
        stiffness = 520f,
    )

object ShinkaiMotion {
    const val RECEDE_SCALE = 0.92f
    const val AOSP_TRANSITION_DURATION = 350
    val M3EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.2f, 0.85f, 0.7f, 1f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val RevealEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val TabSlideSpring = spring<IntOffset>(dampingRatio = 0.88f, stiffness = 420f)
}

fun aospSharedAxisEnter(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { it / 3 },
        animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
    ) +
        fadeIn(
            animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
        )

fun aospSharedAxisExit(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { -it / 3 },
        animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
    ) +
        scaleOut(
            targetScale = ShinkaiMotion.RECEDE_SCALE,
            animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
        ) +
        fadeOut(
            animationSpec = tween(200, easing = ShinkaiMotion.EmphasizedAccelerateEasing),
        )

fun aospSharedAxisPopEnter(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { -it / 3 },
        animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
    ) +
        scaleIn(
            initialScale = ShinkaiMotion.RECEDE_SCALE,
            transformOrigin = TransformOrigin(0.5f, 0.5f),
            animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
        ) +
        fadeIn(
            animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
        )

fun aospSharedAxisPopExit(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec =
            tween(
                durationMillis = ShinkaiMotion.AOSP_TRANSITION_DURATION,
                easing = { f -> f * f * f },
            ),
    ) +
        scaleOut(
            targetScale = 0.88f,
            animationSpec = tween(ShinkaiMotion.AOSP_TRANSITION_DURATION, easing = ShinkaiMotion.M3EmphasizedEasing),
        ) +
        fadeOut(
            animationSpec = tween(200, easing = ShinkaiMotion.EmphasizedAccelerateEasing),
        )

/**
 * Responsive spring bouncy scale effect on click/press backed by Modifier.Node
 * (ported from Auriya) to avoid per-item subcomposition overhead.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.96f,
    onClick: () -> Unit,
): Modifier = this then BouncyClickableElement(enabled = enabled, scaleDown = scaleDown, onClick = onClick)

private data class BouncyClickableElement(
    val enabled: Boolean,
    val scaleDown: Float,
    val onClick: () -> Unit,
) : ModifierNodeElement<BouncyClickableNode>() {
    override fun create(): BouncyClickableNode =
        BouncyClickableNode(enabled = enabled, scaleDown = scaleDown, onClick = onClick)

    override fun update(node: BouncyClickableNode) {
        node.update(enabled = enabled, scaleDown = scaleDown, onClick = onClick)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "bouncyClickable"
        properties["enabled"] = enabled
        properties["scaleDown"] = scaleDown
    }
}

private class BouncyClickableNode(
    private var enabled: Boolean,
    private var scaleDown: Float,
    private var onClick: () -> Unit,
) : DelegatingNode(),
    DrawModifierNode,
    SemanticsModifierNode {
    override val shouldAutoInvalidate: Boolean = false

    private val scale = Animatable(1f)

    @Suppress("unused")
    private val pointerInputNode =
        delegate(
            SuspendingPointerInputModifierNode {
                detectTapGestures(
                    onPress = {
                        if (!enabled) return@detectTapGestures
                        coroutineScope.launch {
                            scale.animateTo(scaleDown, PressSquishSpring)
                        }
                        tryAwaitRelease()
                        coroutineScope.launch {
                            if (scale.value > scaleDown + 0.02f) {
                                scale.animateTo(scaleDown, tween(65))
                            }
                            scale.animateTo(1f, ReleaseBounceSpring)
                        }
                    },
                    onTap = {
                        if (enabled) onClick()
                    },
                )
            },
        )

    fun update(
        enabled: Boolean,
        scaleDown: Float,
        onClick: () -> Unit,
    ) {
        val enabledChanged = this.enabled != enabled
        this.enabled = enabled
        this.scaleDown = scaleDown
        this.onClick = onClick
        if (enabledChanged && !enabled && isAttached) {
            coroutineScope.launch { scale.animateTo(1f, ReleaseBounceSpring) }
        }
    }

    override fun onReset() {
        if (isAttached) {
            coroutineScope.launch { scale.snapTo(1f) }
        }
    }

    override fun ContentDrawScope.draw() {
        val currentScale = scale.value
        if (currentScale == 1f) {
            drawContent()
        } else {
            scale(scaleX = currentScale, scaleY = currentScale, pivot = center) {
                this@draw.drawContent()
            }
        }
        if (scale.isRunning) {
            invalidateDraw()
        }
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        role = Role.Button
        if (!enabled) disabled()
        onClick {
            if (enabled) {
                onClick()
                true
            } else {
                false
            }
        }
    }
}

private const val REVEAL_FADE_MS = 320
private const val REVEAL_CASCADE_STEP_MS = 45
private const val REVEAL_MAX_CASCADE_STEPS = 6
private val RevealSlideDistance = 16.dp

/**
 * Tracks which reveal keys have already animated and computes monotonic
 * stagger offsets across items appearing in the same burst (ported from Auriya).
 */
@Stable
class RevealSeenState {
    private val seen = HashSet<String>()
    private var burstDepth = 0

    fun hasSeen(key: String): Boolean = key in seen

    fun markSeen(key: String) {
        seen.add(key)
    }

    fun nextBurstDelay(stepMs: Int = REVEAL_CASCADE_STEP_MS): Int {
        val delay = (burstDepth.coerceAtMost(REVEAL_MAX_CASCADE_STEPS)) * stepMs
        burstDepth += 1
        return delay
    }

    fun resetBurst() {
        burstDepth = 0
    }
}

@Composable
fun rememberRevealSeenState(): RevealSeenState = remember { RevealSeenState() }

/**
 * Fades and slides a card up once per [key] strictly inside the draw phase.
 */
@Composable
fun Modifier.revealOnAppear(
    key: String,
    seenState: RevealSeenState,
    cascade: Boolean = true,
): Modifier {
    val motionSpeed = LocalMotionSpeed.current
    if (motionSpeed.speedMultiplier <= 0f) return this
    val alreadySeen = remember(key) { seenState.hasSeen(key) }
    if (alreadySeen) return this

    val progress = remember(key) { Animatable(0f) }
    val durationMs = (REVEAL_FADE_MS / motionSpeed.speedMultiplier).toInt().coerceAtLeast(80)
    LaunchedEffect(key, durationMs) {
        seenState.markSeen(key)
        val wait = if (cascade) (seenState.nextBurstDelay() / motionSpeed.speedMultiplier).toInt() else 0
        progress.animateTo(1f, tween(durationMs, delayMillis = wait, easing = ShinkaiMotion.RevealEasing))
    }

    val slidePx = with(LocalDensity.current) { RevealSlideDistance.toPx() }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * slidePx
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}
