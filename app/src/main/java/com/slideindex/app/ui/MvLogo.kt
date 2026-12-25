package com.slideindex.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * MV Gesture wordmark ("M" + "V") fitted into a 108x108 viewport, centered.
 * The strokes keep the proportions of `art/logo mv transparente.svg`.
 */
private val MvLogoStrokes: List<List<Offset>> = listOf(
    listOf(Offset(12.93f, 67.01f), Offset(17.52f, 55.79f)),
    listOf(Offset(23.64f, 40.99f), Offset(36.91f, 67.01f), Offset(50.17f, 40.99f)),
    listOf(Offset(55.79f, 55.79f), Offset(60.38f, 67.01f)),
    listOf(Offset(68.54f, 40.99f), Offset(81.81f, 67.01f)),
    listOf(Offset(89.97f, 50.68f), Offset(95.07f, 40.99f)),
)

private const val MvLogoStrokeWidth = 11.73f

/**
 * Draws the MV wordmark with a left-to-right stroke reveal animation.
 * Useful for the About screen hero logo; set [animate] to false for a static logo.
 */
@Composable
fun MvWordmarkLogo(
    color: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    animate: Boolean = true,
) {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            )
        } else {
            progress.snapTo(1f)
        }
    }
    val paths = remember {
        MvLogoStrokes.map { points ->
            Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
        }
    }
    val lengths = remember(paths) {
        paths.map { path ->
            PathMeasure().apply { setPath(path, false) }.length
        }
    }
    val totalLength = remember(lengths) { lengths.sum().coerceAtLeast(0.001f) }
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.then(semanticsModifier)) {
        val unitScale = size.minDimension / 108f
        var remaining = totalLength * progress.value
        paths.forEachIndexed { index, path ->
            if (remaining <= 0f) return@forEachIndexed
            val length = lengths[index]
            val drawLength = minOf(remaining, length)
            val segment = Path()
            val measure = PathMeasure()
            measure.setPath(path, false)
            measure.getSegment(0f, drawLength, segment, true)
            scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero) {
                drawPath(
                    path = segment,
                    color = color,
                    style = Stroke(
                        width = MvLogoStrokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
            remaining -= drawLength
        }
    }
}
