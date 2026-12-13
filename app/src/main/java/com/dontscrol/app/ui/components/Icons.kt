package com.dontscrol.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun HomeNavIcon(
    tint: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Home" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.095f
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.46f)
            lineTo(w * 0.86f, h * 0.86f)
            lineTo(w * 0.60f, h * 0.86f)
            lineTo(w * 0.60f, h * 0.60f)
            lineTo(w * 0.40f, h * 0.60f)
            lineTo(w * 0.40f, h * 0.86f)
            lineTo(w * 0.14f, h * 0.86f)
            close()
        }
        if (filled) {
            drawPath(path = path, color = tint)
        } else {
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun LimitsNavIcon(
    tint: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Limits" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.095f
        val rows = listOf(0.28f to 0.36f, 0.52f to 0.66f, 0.76f to 0.46f)
        rows.forEach { (yFrac, knobX) ->
            val y = h * yFrac
            drawLine(
                color = tint,
                start = Offset(w * 0.14f, y),
                end = Offset(w * 0.86f, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            val radius = w * 0.11f
            if (filled) {
                drawCircle(color = tint, radius = radius, center = Offset(w * knobX, y))
            } else {
                drawCircle(color = tint, radius = radius * 0.85f, center = Offset(w * knobX, y))
            }
        }
    }
}

@Composable
fun CheckBadgeIcon(
    tint: Color,
    contentDesc: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDesc }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.12f
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.72f)
            lineTo(w * 0.78f, h * 0.30f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ShieldPrivacyIcon(
    tint: Color,
    contentDesc: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDesc }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.095f
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.82f, h * 0.24f)
            lineTo(w * 0.82f, h * 0.52f)
            quadraticBezierTo(w * 0.82f, h * 0.78f, w * 0.50f, h * 0.90f)
            quadraticBezierTo(w * 0.18f, h * 0.78f, w * 0.18f, h * 0.52f)
            lineTo(w * 0.18f, h * 0.24f)
            close()
        }
        drawPath(
            path = shield,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val check = Path().apply {
            moveTo(w * 0.36f, h * 0.52f)
            lineTo(w * 0.46f, h * 0.62f)
            lineTo(w * 0.66f, h * 0.40f)
        }
        drawPath(
            path = check,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun PauseCalmIcon(
    tint: Color,
    containerTint: Color,
    contentDesc: String,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDesc }
    ) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(color = containerTint, radius = w * 0.48f)
        drawCircle(
            color = tint.copy(alpha = 0.25f),
            radius = w * 0.48f,
            style = Stroke(width = w * 0.03f)
        )
        val barW = w * 0.10f
        val barH = h * 0.34f
        val top = (h - barH) / 2f
        val radius = CornerRadius(barW / 2f, barW / 2f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, top),
            size = Size(barW, barH),
            cornerRadius = radius
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.56f, top),
            size = Size(barW, barH),
            cornerRadius = radius
        )
    }
}
