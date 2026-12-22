package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Points of the star every band but the first is drawn with (`DESIGN_SYSTEM.md` section 3.4). */
private const val STAR_POINTS = 8

/** The tips of the star are rounded by this share of its outer radius (section 3.4: about 13%). */
internal const val STAR_TIP_ROUNDING = 0.13f

/** Vertices of the circle, twice the star's points so a morph pairs each tip and valley with one. */
private const val CIRCLE_VERTICES = STAR_POINTS * 2

/** Inner-to-outer radius ratio of bands 1 to 5: 1.00 is the circle (section 3.4). */
internal val BandRatios = listOf(1f, 0.87f, 0.73f, 0.60f, 0.47f)

/** The last position a shape can have: band 5. */
internal const val SEVERITY_LAST_POSITION = 4

/** The least contrast a fill needs against its parent to go without a stroke (section 3.4). */
private const val GRAPHIC_CONTRAST = 3f

/** Contrast terms of WCAG's formula. */
private const val CONTRAST_OFFSET = 0.05f

/** Width of the edge of a shape whose fill is too close to its parent (section 3.4). */
internal val SeverityStrokeWidth = 1.5.dp

/** Width of the dashed circle that stands for no value. */
private val NoValueStrokeWidth = 2.dp

/** Dash and gap of the circle that stands for no value. */
private val NoValueDash = 8.dp

private val BandPolygons: List<RoundedPolygon> by lazy {
    BandRatios.map { ratio ->
        if (ratio >= 1f) {
            RoundedPolygon.circle(numVertices = CIRCLE_VERTICES)
        } else {
            RoundedPolygon.star(
                STAR_POINTS,
                radius = 1f,
                innerRadius = ratio,
                rounding = CornerRounding(STAR_TIP_ROUNDING),
                innerRounding = CornerRounding.Unrounded,
            )
        }
    }
}

/** How a polygon's points map into the unit box: `x * scale + offsetX`, the same scale for y. */
private class BoxFit(val scale: Float, val offsetX: Float, val offsetY: Float)

/**
 * Where each band's polygon sits in the unit box so its rounded tips, measured exactly, touch all four sides; without
 * it values 7 to 10 look smaller than 0 to 2 (`DESIGN_SYSTEM.md` section 3.4).
 */
private val BandFits: List<BoxFit> by lazy {
    BandPolygons.map { polygon ->
        val bounds = polygon.calculateBounds(approximate = false)
        val width = bounds[2] - bounds[0]
        val height = bounds[3] - bounds[1]
        val side = max(width, height)
        BoxFit(1f / side, ((side - width) / 2 - bounds[0]) / side, ((side - height) / 2 - bounds[1]) / side)
    }
}

private val BandMorphs: List<Morph> by lazy { BandPolygons.zipWithNext { from, to -> Morph(from, to) } }

/**
 * The shape position of a severity [value]: 0 is the circle, 4 the spikiest star; 0 and 1 share the circle, the band
 * of 0 differing only in its edge (section 3.4). A value of null is no value and draws the circle.
 */
internal fun severityPosition(value: Int?): Float = if (value == null) 0f else max(severityBand(value) - 1, 0).toFloat()

/**
 * Fills [path], in a box of side 1, with the severity shape at [position] (0 to [SEVERITY_LAST_POSITION], a fraction
 * morphs between two bands). Material's `Morph.toPath` draws the morph; the fit of the two polygons to the box is a
 * matrix on top. Returns [path] so a caller can chain.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun severityPath(position: Float, path: Path = Path()): Path {
    val at = position.coerceIn(0f, SEVERITY_LAST_POSITION.toFloat())
    val index = min(floor(at).toInt(), BandMorphs.lastIndex)
    val progress = at - index
    val from = BandFits[index]
    val to = BandFits[index + 1]
    val scale = from.scale + (to.scale - from.scale) * progress
    val offsetX = from.offsetX + (to.offsetX - from.offsetX) * progress
    val offsetY = from.offsetY + (to.offsetY - from.offsetY) * progress
    BandMorphs[index].toPath(progress, path)
    path.transform(
        Matrix().apply {
            translate(offsetX, offsetY)
            scale(scale, scale)
        },
    )
    return path
}

/** The severity shape at a fixed [position], as a Compose shape for a button's surface. */
internal class SeverityOutline(private val position: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = severityPath(position)
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean = other is SeverityOutline && other.position == position

    override fun hashCode(): Int = position.hashCode()
}

private fun Color.contrastWith(other: Color): Float {
    val lighter = max(luminance(), other.luminance())
    val darker = min(luminance(), other.luminance())
    return (lighter + CONTRAST_OFFSET) / (darker + CONTRAST_OFFSET)
}

/** Whether a severity fill needs the stroke against [parent] (section 3.4). */
internal fun needsSeverityStroke(fill: Color, parent: Color): Boolean = fill.contrastWith(parent) < GRAPHIC_CONTRAST

/**
 * A severity shape (`DESIGN_SYSTEM.md` section 3.4): a circle for 0 to 2 and a rounded eight-point star for 3 to 10,
 * spikier as the band rises, filled with the value's colour. A [value] of null is no value and draws a dashed circle
 * (S49); it is not 0, which is a filled circle with its edge. The fill steps to each value's colour and the shape
 * morphs between bands on the default spatial spring; with reduced motion it changes at once (A11Y-06). A fill with
 * less than 3:1 contrast against [parent], the colour of the surface the shape sits on (`surface` unless the caller
 * says otherwise), gets the 1.5dp edge in `severity.stroke`. The star's tips are rounded by [STAR_TIP_ROUNDING] and
 * the valleys between them are left sharp (S1030), so bands 1 to 4 differ clearly in how deep their valleys reach;
 * band 5 is open (`UNVERIFIED.md`, DR22).
 *
 * The shape is the size the caller gives it (56dp on buttons, 144dp in the check-in) and is not mirrored. [content]
 * is drawn over it, centred, for the number, in the value's text colour (large text only; the shape never holds small
 * text). The shape draws no semantics: its caller names the value.
 */
@Composable
public fun AppSeverityShape(
    value: Int?,
    modifier: Modifier = Modifier,
    parent: Color = AppTheme.colors.surface,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val severity = AppTheme.severity
    val position by animateFloatAsState(severityPosition(value), AppTheme.motion.spatial(), label = "severity shape")
    val fill by animateColorAsState(
        if (value == null) Color.Transparent else severity.fill(value),
        AppTheme.motion.effects(),
        label = "severity fill",
    )
    val edge = value != null && needsSeverityStroke(severity.fill(value), parent)
    val outline = AppTheme.colors.outline
    val edgeColor = severity.stroke
    val path = remember { Path() }
    Box(
        modifier = modifier.drawBehind {
            val scaled = severityPath(position, path)
            scaled.transform(Matrix().apply { scale(size.width, size.height) })
            if (value == null) {
                drawNoValue(scaled, outline)
            } else {
                drawPath(scaled, fill)
                if (edge) drawPath(scaled, edgeColor, style = Stroke(width = SeverityStrokeWidth.toPx()))
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private fun DrawScope.drawNoValue(path: Path, color: Color) {
    val dash = NoValueDash.toPx()
    drawPath(
        path,
        color,
        style = Stroke(NoValueStrokeWidth.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

/** Every value from 0 to 10 and no value, small, and the largest at the check-in size, in every preview variant. */
@Preview
@Composable
private fun AppSeverityShapePreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        ) {
            for (value in listOf<Int?>(null) + (SEVERITY_MIN..SEVERITY_MAX)) {
                AppSeverityShape(value, Modifier.size(PreviewSmall)) {
                    if (value != null) {
                        AppText(
                            value.toString(),
                            style = AppTheme.typography.headlineSmall,
                            color = AppTheme.severity.onFill(value),
                        )
                    }
                }
            }
            AppSeverityShape(SEVERITY_MAX, Modifier.size(PreviewLarge))
        }
    }
}

private val PreviewSmall = 56.dp
private val PreviewLarge = 144.dp
