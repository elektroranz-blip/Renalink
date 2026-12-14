package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom geometric R identity mark matching the Renalink adaptive launcher icon.
 * Uses sharp precision geometry with an electric cyan downward download leg.
 */
@Composable
fun RenalinkLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    letterColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Rounded minimal tech container
        drawRoundRect(
            color = containerColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )

        // Subtle tech border
        drawRoundRect(
            color = accentColor.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.02f, h * 0.02f),
            size = Size(w * 0.96f, h * 0.96f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
            style = Stroke(width = w * 0.03f)
        )

        // Geometric R stem + upper loop
        val rPath = Path().apply {
            moveTo(w * 0.28f, h * 0.76f)
            lineTo(w * 0.28f, h * 0.24f)
            lineTo(w * 0.58f, h * 0.24f)
            lineTo(w * 0.72f, h * 0.36f)
            lineTo(w * 0.56f, h * 0.50f)
            lineTo(w * 0.34f, h * 0.50f)
        }
        drawPath(
            path = rPath,
            color = letterColor,
            style = Stroke(
                width = w * 0.11f,
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter
            )
        )

        // Electric cyan diagonal download leg + arrowhead
        val legPath = Path().apply {
            moveTo(w * 0.50f, h * 0.52f)
            lineTo(w * 0.71f, h * 0.74f)
        }
        drawPath(
            path = legPath,
            color = accentColor,
            style = Stroke(
                width = w * 0.11f,
                cap = StrokeCap.Square
            )
        )

        val arrowHead = Path().apply {
            moveTo(w * 0.57f, h * 0.76f)
            lineTo(w * 0.74f, h * 0.76f)
            lineTo(w * 0.74f, h * 0.59f)
        }
        drawPath(
            path = arrowHead,
            color = accentColor,
            style = Stroke(
                width = w * 0.085f,
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter
            )
        )
    }
}
