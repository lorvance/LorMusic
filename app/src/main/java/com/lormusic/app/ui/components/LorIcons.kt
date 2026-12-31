package com.lormusic.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom thin-stroke (1.75dp) vector icons for LorMusic 1.10.3+ redesign.
 */
object LorIcons {

    /** Stacked rounded cards with bottom pill bar (Photo 1 — Library). */
    val Library: ImageVector by lazy {
        ImageVector.Builder(
            name = "LorLibrary",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            // Front rounded container (tightened viewport padding so it renders larger)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.4f, 10.6f)
                quadTo(2.4f, 7.6f, 5.4f, 7.6f)
                lineTo(18.6f, 7.6f)
                quadTo(21.6f, 7.6f, 21.6f, 10.6f)
                lineTo(20.2f, 18.8f)
                quadTo(19.7f, 21.6f, 16.7f, 21.6f)
                lineTo(7.3f, 21.6f)
                quadTo(4.3f, 21.6f, 3.8f, 18.8f)
                close()
            }
            // Inner bottom pill line
            path(
                stroke = stroke,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9.0f, 17.5f)
                lineTo(15.0f, 17.5f)
            }
            // Middle stacked tab behind
            path(
                stroke = stroke,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.6f, 7.5f)
                quadTo(5.0f, 4.8f, 7.7f, 4.8f)
                lineTo(16.3f, 4.8f)
                quadTo(19.0f, 4.8f, 19.4f, 7.5f)
            }
            // Top stacked tab behind
            path(
                stroke = stroke,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.0f, 4.7f)
                quadTo(7.4f, 2.3f, 9.8f, 2.3f)
                lineTo(14.2f, 2.3f)
                quadTo(16.6f, 2.3f, 17.0f, 4.7f)
            }
        }.build()
    }

    /** Two overlapping tilted rounded cards with text lines (Photo 2 — News). */
    val News: ImageVector by lazy {
        ImageVector.Builder(
            name = "LorNews",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            // Back tilted card (visible left & bottom rim)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.8f, 7.3f)
                lineTo(5.1f, 8.1f)
                quadTo(2.3f, 8.9f, 3.0f, 11.7f)
                lineTo(4.8f, 18.6f)
                quadTo(5.6f, 21.4f, 8.5f, 20.7f)
                lineTo(13.8f, 19.3f)
                quadTo(15.6f, 18.8f, 16.2f, 17.1f)
            }
            // Front tilted card
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.1f, 3.0f)
                lineTo(17.6f, 4.9f)
                quadTo(20.6f, 5.8f, 19.8f, 8.8f)
                lineTo(17.8f, 15.2f)
                quadTo(16.9f, 18.0f, 13.9f, 17.2f)
                lineTo(8.5f, 15.5f)
                quadTo(5.7f, 14.6f, 6.5f, 11.7f)
                lineTo(8.4f, 5.3f)
                quadTo(9.2f, 2.5f, 11.1f, 3.0f)
                close()
            }
            // Top short text line
            path(
                stroke = stroke,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(10.8f, 10.2f)
                lineTo(15.6f, 11.6f)
            }
            // Bottom shorter text line
            path(
                stroke = stroke,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(10.0f, 12.8f)
                lineTo(13.2f, 13.8f)
            }
        }.build()
    }

    /** Musical eighth-note with globe notehead + 3 horizontal playlist lines (Public Playlists). */
    val PublicPlaylists: ImageVector by lazy {
        ImageVector.Builder(
            name = "LorPublicPlaylists",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            // Globe notehead outer circle (center 7.5, 16.5, r = 4.2)
            path(
                stroke = stroke,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 16.5f)
                arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3.3f, 16.5f)
                arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.7f, 16.5f)
                close()
            }
            // Globe inner meridian curves
            path(
                stroke = stroke,
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7.5f, 12.5f)
                quadTo(5.3f, 16.5f, 7.5f, 20.5f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7.5f, 12.5f)
                quadTo(9.7f, 16.5f, 7.5f, 20.5f)
            }
            // Globe equator line
            path(
                stroke = stroke,
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3.6f, 16.5f)
                quadTo(7.5f, 17.5f, 11.4f, 16.5f)
            }
            // Stem + eighth-note flag
            path(
                stroke = stroke,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 16.5f)
                lineTo(11.7f, 3.5f)
                lineTo(16.2f, 5.2f)
                quadTo(17.6f, 5.8f, 17.6f, 7.4f)
                lineTo(17.6f, 9.6f)
                lineTo(11.7f, 7.4f)
            }
            // 3 horizontal playlist lines on the right
            path(
                stroke = stroke,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(14.8f, 13.0f)
                lineTo(21.2f, 13.0f)
                moveTo(14.8f, 16.4f)
                lineTo(21.2f, 16.4f)
                moveTo(14.8f, 19.8f)
                lineTo(21.2f, 19.8f)
            }
        }.build()
    }

    /** iOS-style open box with upward arrow (Photo 3 — Share). */
    val Share: ImageVector by lazy {
        ImageVector.Builder(
            name = "LorShare",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            // Open tray
            path(
                stroke = stroke,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.2f, 9.6f)
                lineTo(6.6f, 9.6f)
                quadTo(5.2f, 9.6f, 5.2f, 11.0f)
                lineTo(5.2f, 18.6f)
                quadTo(5.2f, 20.0f, 6.6f, 20.0f)
                lineTo(17.4f, 20.0f)
                quadTo(18.8f, 20.0f, 18.8f, 18.6f)
                lineTo(18.8f, 11.0f)
                quadTo(18.8f, 9.6f, 17.4f, 9.6f)
                lineTo(14.8f, 9.6f)
            }
            // Vertical arrow shaft
            path(
                stroke = stroke,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12.0f, 14.4f)
                lineTo(12.0f, 4.2f)
            }
            // Arrow head
            path(
                stroke = stroke,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.7f, 7.4f)
                lineTo(12.0f, 4.0f)
                lineTo(15.3f, 7.4f)
            }
        }.build()
    }
}
