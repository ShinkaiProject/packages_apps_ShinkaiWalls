package com.shinkai.wallpapers.ui.components.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

private const val MAX_GLASS_SHAPES = 8

@Immutable
data class GlassAppearance(
    val bevelWidth: Dp = 14.dp,
    val extrusion: Dp = 4.dp,
    val strength: Float = 68f,
    val aberration: Float = 16f,
    val blurRadius: Dp = 10.dp,
)

@Immutable
data class GlassCorners(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp,
) {
    constructor(all: Dp) : this(all, all, all, all)
}

internal data class GlassCornerRadii(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float,
)

internal fun GlassCorners.resolve(layoutDirection: LayoutDirection, toPx: (Dp) -> Float): GlassCornerRadii {
    val ltr = layoutDirection == LayoutDirection.Ltr
    return GlassCornerRadii(
        topLeft = toPx(if (ltr) topStart else topEnd),
        topRight = toPx(if (ltr) topEnd else topStart),
        bottomRight = toPx(if (ltr) bottomEnd else bottomStart),
        bottomLeft = toPx(if (ltr) bottomStart else bottomEnd),
    )
}

@Stable
sealed interface GlassScope {
    fun Modifier.glass(
        cornerRadius: Dp,
        tint: Color = Color.Transparent,
        appearance: GlassAppearance? = null,
    ): Modifier
}

/**
 * Hosts MaterialGlass (ported from Rahkeen/MaterialGlass): captures non-glass content as a
 * backdrop and renders registered glass elements above it with AGSL refraction, frosted blur,
 * chromatic aberration, and directional rim lighting on Android 13+.
 */
@Composable
fun GlassScope(
    modifier: Modifier = Modifier,
    appearance: GlassAppearance = GlassAppearance(),
    content: @Composable GlassScope.() -> Unit,
) {
    val scope = remember { GlassScopeImpl() }
    val hostModifier =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            modifier.then(GlassScopeElement(scope, appearance))
        } else {
            modifier
        }
    Box(modifier = hostModifier) {
        scope.content()
    }
}

internal class GlassScopeImpl : GlassScope {
    internal val elements = mutableListOf<GlassElementNode>()
    internal var root: GlassScopeNode? = null

    internal fun register(element: GlassElementNode) {
        if (element !in elements) elements += element
        invalidate()
    }

    internal fun unregister(element: GlassElementNode) {
        if (elements.remove(element)) invalidate()
    }

    internal fun invalidate() {
        root?.takeIf { it.isAttached }?.invalidateDraw()
    }

    override fun Modifier.glass(
        cornerRadius: Dp,
        tint: Color,
        appearance: GlassAppearance?,
    ): Modifier =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            this then GlassElement(this@GlassScopeImpl, GlassCorners(cornerRadius), tint, appearance)
        } else {
            val shape = RoundedCornerShape(cornerRadius)
            this
                .clip(shape)
                .background(tint.copy(alpha = tint.alpha.coerceAtLeast(0.88f)))
                .border(0.75.dp, Color.White.copy(alpha = 0.22f), shape)
        }
}

internal data class GlassBounds(
    val center: Offset,
    val halfSize: Size,
    val cornerRadii: GlassCornerRadii,
    val tint: Color = Color.Transparent,
)

private val GlassShaderSource = """
    uniform shader background;

    uniform int count;
    uniform float2 centers[$MAX_GLASS_SHAPES];
    uniform float2 halfSizes[$MAX_GLASS_SHAPES];
    uniform float4 cornerRadii[$MAX_GLASS_SHAPES];
    uniform float4 tints[$MAX_GLASS_SHAPES];

    uniform float extrusion;
    uniform float bevelWidth;
    uniform float strength;
    uniform float aberration;
    uniform float lightAngle;
    uniform float fresnelPower;
    uniform float rimSharpness;
    uniform float rimStrength;
    uniform float rimFloor;

    const int MAX_GLASS = $MAX_GLASS_SHAPES;
    const float eps = 2.0;

    float sdRoundedRect(float2 p, float2 halfSize, float4 radii) {
        float2 side = p.x > 0.0 ? radii.yz : radii.xw;
        float cornerRadius = p.y > 0.0 ? side.y : side.x;
        cornerRadius = clamp(cornerRadius, 0.0, min(halfSize.x, halfSize.y));
        float2 q = abs(p) - halfSize + cornerRadius;
        return -(length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - cornerRadius);
    }

    float sceneSDF(float2 point, out float4 tint) {
        float d = -1.0e5;
        tint = float4(0.0);
        for (int i = 0; i < MAX_GLASS; i++) {
            if (i >= count) break;
            float di = sdRoundedRect(point - centers[i], halfSizes[i], cornerRadii[i]);
            if (di > d) {
                d = di;
                tint = tints[i];
            }
        }
        return d;
    }

    float sceneHeight(float2 point) {
        float4 unusedTint;
        float d = sceneSDF(point, unusedTint);
        float t = clamp(d / bevelWidth, 0.0, 1.0);
        return extrusion * sqrt(1.0 - (1.0 - t) * (1.0 - t));
    }

    float3 sceneNormal(float2 point) {
        float hL = sceneHeight(point - float2(eps, 0.0));
        float hR = sceneHeight(point + float2(eps, 0.0));
        float hD = sceneHeight(point - float2(0.0, eps));
        float hU = sceneHeight(point + float2(0.0, eps));
        return normalize(float3(hL - hR, hD - hU, 2.0 * eps));
    }

    half4 main(float2 point) {
        float4 tint;
        float d = sceneSDF(point, tint);
        float mask = smoothstep(-1.0, 1.0, d);
        if (mask <= 0.0) {
            return half4(0.0);
        }

        if (d > bevelWidth + eps) {
            half3 seen = background.eval(point).rgb;
            return half4(mix(seen, half3(tint.rgb), tint.a), 1.0);
        }

        float3 n = sceneNormal(point);
        float3 viewDir = float3(0.0, 0.0, 1.0);
        float3 refracted = refract(viewDir, n, 1.0 / 1.5);

        float2 offset = refracted.xy * strength;
        float2 abOffset = refracted.xy * aberration;
        half r = background.eval(point + offset + abOffset).r;
        half g = background.eval(point + offset).g;
        half b = background.eval(point + offset - abOffset).b;
        half3 refractedColor = half3(r, g, b);
        half3 tinted = mix(refractedColor, half3(tint.rgb), tint.a);

        float fresnel = pow(1.0 - dot(n, viewDir), fresnelPower);
        float2 lightDir = float2(cos(lightAngle), sin(lightAngle));
        float2 rimDir = normalize(n.xy + float2(1e-5, 0.0));
        float directional = pow(abs(dot(rimDir, lightDir)), rimSharpness);
        float rim = fresnel * (rimFloor + (1.0 - rimFloor) * directional) * rimStrength;
        half3 lit = clamp(tinted + half3(rim), 0.0, 1.0);

        return mix(half4(0.0), half4(lit, 1.0), mask);
    }
""".trimIndent()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun RuntimeShader.setGlassUniforms(
    density: Density,
    appearance: GlassAppearance,
    shape: GlassBounds,
    origin: Offset,
) = with(density) {
    setFloatUniform("extrusion", appearance.extrusion.toPx())
    setFloatUniform("bevelWidth", appearance.bevelWidth.toPx())
    setFloatUniform("strength", appearance.strength)
    setFloatUniform("aberration", appearance.aberration)
    setFloatUniform("lightAngle", Math.toRadians(45.0).toFloat())
    setFloatUniform("fresnelPower", 1f)
    setFloatUniform("rimSharpness", 4f)
    setFloatUniform("rimStrength", 0.72f)
    setFloatUniform("rimFloor", 0.14f)

    val centers = FloatArray(MAX_GLASS_SHAPES * 2)
    val halfSizes = FloatArray(MAX_GLASS_SHAPES * 2)
    val radii = FloatArray(MAX_GLASS_SHAPES * 4)
    val tints = FloatArray(MAX_GLASS_SHAPES * 4)

    centers[0] = shape.center.x - origin.x
    centers[1] = shape.center.y - origin.y
    halfSizes[0] = shape.halfSize.width
    halfSizes[1] = shape.halfSize.height
    radii[0] = shape.cornerRadii.topLeft
    radii[1] = shape.cornerRadii.topRight
    radii[2] = shape.cornerRadii.bottomRight
    radii[3] = shape.cornerRadii.bottomLeft
    tints[0] = shape.tint.red
    tints[1] = shape.tint.green
    tints[2] = shape.tint.blue
    tints[3] = shape.tint.alpha

    setIntUniform("count", 1)
    setFloatUniform("centers", centers)
    setFloatUniform("halfSizes", halfSizes)
    setFloatUniform("cornerRadii", radii)
    setFloatUniform("tints", tints)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createGlassRenderEffect(shader: RuntimeShader, blurRadiusPx: Float): RenderEffect {
    val refraction = RenderEffect.createRuntimeShaderEffect(shader, "background")
    if (blurRadiusPx <= 0f) return refraction
    return RenderEffect.createChainEffect(
        refraction,
        RenderEffect.createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP),
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private data class GlassScopeElement(
    val scope: GlassScopeImpl,
    val appearance: GlassAppearance,
) : ModifierNodeElement<GlassScopeNode>() {
    override fun create() = GlassScopeNode(scope, appearance)

    override fun update(node: GlassScopeNode) = node.update(scope, appearance)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class GlassScopeNode(
    private var scope: GlassScopeImpl,
    private var appearance: GlassAppearance,
) : Modifier.Node(),
    DrawModifierNode,
    LayoutAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private var coordinates: LayoutCoordinates? = null
    private var contentLayer: GraphicsLayer? = null
    private val elementRenderers = mutableMapOf<GlassElementNode, GlassElementRenderer>()

    override fun onAttach() {
        scope.root = this
    }

    override fun onDetach() {
        if (scope.root === this) scope.root = null
        coordinates = null
        val gc = currentValueOf(LocalGraphicsContext)
        elementRenderers.values.forEach { it.release(gc) }
        elementRenderers.clear()
        contentLayer?.let { gc.releaseGraphicsLayer(it) }
        contentLayer = null
    }

    fun update(scope: GlassScopeImpl, appearance: GlassAppearance) {
        if (scope !== this.scope) {
            if (this.scope.root === this) this.scope.root = null
            this.scope = scope
            scope.root = this
        }
        this.appearance = appearance
        invalidateDraw()
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }

    override fun ContentDrawScope.draw() {
        val gc = currentValueOf(LocalGraphicsContext)
        val backdrop = contentLayer ?: gc.createGraphicsLayer().also { contentLayer = it }
        backdrop.record { this@draw.drawContent() }
        drawLayer(backdrop)

        val root = coordinates?.takeIf { it.isAttached } ?: return
        val scopeBounds = IntRect(0, 0, ceil(size.width).toInt(), ceil(size.height).toInt())

        val liveNodes = HashSet<GlassElementNode>(scope.elements.size)
        for (node in scope.elements) {
            val coords = node.coordinates?.takeIf { it.isAttached } ?: continue
            liveNodes += node
            val topLeft = root.localPositionOf(coords, Offset.Zero)
            val width = coords.size.width.toFloat()
            val height = coords.size.height.toFloat()
            if (width <= 0f || height <= 0f) continue

            val center = topLeft + Offset(width / 2f, height / 2f)
            val radii = node.corners.resolve(currentValueOf(LocalLayoutDirection)) { it.toPx() }
            val glassBounds =
                GlassBounds(
                    center = center,
                    halfSize = Size(width / 2f, height / 2f),
                    cornerRadii = radii,
                    tint = node.tint,
                )
            val effAppearance = node.appearance ?: appearance
            val renderer = elementRenderers.getOrPut(node) { GlassElementRenderer(gc.createGraphicsLayer()) }
            with(renderer) {
                draw(backdrop, glassBounds, effAppearance, scopeBounds)
            }
            val overlay = node.contentLayer ?: continue
            translate(topLeft.x, topLeft.y) { drawLayer(overlay) }
        }

        elementRenderers.entries.removeAll { (node, renderer) ->
            (node !in liveNodes).also { stale -> if (stale) renderer.release(gc) }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class GlassElementRenderer(private val surfaceLayer: GraphicsLayer) {
    private val shader = RuntimeShader(GlassShaderSource)

    fun DrawScope.draw(
        backdrop: GraphicsLayer,
        shape: GlassBounds,
        appearance: GlassAppearance,
        scopeBounds: IntRect,
    ) {
        val blurRadiusPx = appearance.blurRadius.toPx()
        val reach = appearance.strength + appearance.aberration + blurRadiusPx
        val rect =
            Rect(
                shape.center - Offset(shape.halfSize.width, shape.halfSize.height),
                shape.halfSize * 2f,
            ).inflate(reach)
        val bounds =
            IntRect(
                left = floor(rect.left).toInt(),
                top = floor(rect.top).toInt(),
                right = ceil(rect.right).toInt(),
                bottom = ceil(rect.bottom).toInt(),
            ).intersect(scopeBounds)
        if (bounds.isEmpty) return

        val left = bounds.left.toFloat()
        val top = bounds.top.toFloat()
        shader.setGlassUniforms(this, appearance, shape, Offset(left, top))
        surfaceLayer.record(size = bounds.size) {
            translate(-left, -top) { drawLayer(backdrop) }
        }
        surfaceLayer.renderEffect = createGlassRenderEffect(shader, blurRadiusPx).asComposeRenderEffect()
        translate(left, top) { drawLayer(surfaceLayer) }
    }

    fun release(graphicsContext: GraphicsContext) {
        graphicsContext.releaseGraphicsLayer(surfaceLayer)
    }
}

private data class GlassElement(
    val scope: GlassScopeImpl,
    val corners: GlassCorners,
    val tint: Color,
    val appearance: GlassAppearance?,
) : ModifierNodeElement<GlassElementNode>() {
    override fun create() = GlassElementNode(scope, corners, tint, appearance)

    override fun update(node: GlassElementNode) = node.update(scope, corners, tint, appearance)
}

internal class GlassElementNode(
    scope: GlassScopeImpl,
    corners: GlassCorners,
    tint: Color,
    appearance: GlassAppearance?,
) : Modifier.Node(),
    DrawModifierNode,
    LayoutAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    var scope: GlassScopeImpl = scope
        private set
    var corners: GlassCorners = corners
        private set
    var tint: Color = tint
        private set
    var appearance: GlassAppearance? = appearance
        private set

    var coordinates: LayoutCoordinates? = null
        private set
    var contentLayer: GraphicsLayer? = null
        private set

    override fun onAttach() {
        scope.register(this)
    }

    override fun onDetach() {
        scope.unregister(this)
        coordinates = null
        contentLayer?.let { currentValueOf(LocalGraphicsContext).releaseGraphicsLayer(it) }
        contentLayer = null
    }

    fun update(
        scope: GlassScopeImpl,
        corners: GlassCorners,
        tint: Color,
        appearance: GlassAppearance?,
    ) {
        if (scope !== this.scope) {
            this.scope.unregister(this)
            this.scope = scope
            scope.register(this)
        }
        this.corners = corners
        this.tint = tint
        this.appearance = appearance
        scope.invalidate()
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        scope.invalidate()
    }

    override fun ContentDrawScope.draw() {
        if (isAttached) {
            coordinates = requireLayoutCoordinates()
        }
        val layer = contentLayer
            ?: currentValueOf(LocalGraphicsContext).createGraphicsLayer().also { contentLayer = it }
        layer.record { this@draw.drawContent() }
    }
}
