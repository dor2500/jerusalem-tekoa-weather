package com.dor2500.jerusalemweather.ui.components

import android.graphics.Matrix
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.dor2500.jerusalemweather.data.model.WeatherCondition

/**
 * Material 3 Expressive geometric polygons (scalloped cookie, clover, sunburst, squircle)
 * and a morphing Compose [Shape] backed by `androidx.graphics.shapes.Morph`.
 */
object ExpressivePolygons {
    val ScallopedCookie: RoundedPolygon = RoundedPolygon.star(
        numVerticesPerRadius = 8,
        innerRadius = 0.80f,
        rounding = CornerRounding(radius = 0.28f)
    )

    val Clover: RoundedPolygon = RoundedPolygon.star(
        numVerticesPerRadius = 4,
        innerRadius = 0.68f,
        rounding = CornerRounding(radius = 0.38f)
    )

    val Sunburst: RoundedPolygon = RoundedPolygon.star(
        numVerticesPerRadius = 10,
        innerRadius = 0.82f,
        rounding = CornerRounding(radius = 0.16f)
    )

    val Squircle: RoundedPolygon = RoundedPolygon(
        numVertices = 4,
        rounding = CornerRounding(radius = 0.42f)
    ).transformed { x, y ->
        // Rotate 45 degrees so the 4-gon sits flat like a rounded squircle
        val cos = 0.70710677f
        val sin = 0.70710677f
        androidx.collection.FloatFloatPair(x * cos - y * sin, x * sin + y * cos)
    }

    val SoftHex: RoundedPolygon = RoundedPolygon(
        numVertices = 6,
        rounding = CornerRounding(radius = 0.26f)
    )

    fun forCondition(condition: WeatherCondition): RoundedPolygon = when (condition) {
        WeatherCondition.CLEAR -> Sunburst
        WeatherCondition.PARTLY_CLOUDY -> ScallopedCookie
        WeatherCondition.CLOUDY -> Squircle
        WeatherCondition.RAIN -> Clover
        WeatherCondition.STORM -> SoftHex
        WeatherCondition.COLD_WIND -> ScallopedCookie
    }
}

/**
 * Compose [Shape] that morphs smoothly between [from] and [to] [RoundedPolygon]s
 * at [progress] in `0f..1f`.
 */
class ExpressiveMorphShape(
    private val from: RoundedPolygon,
    private val to: RoundedPolygon,
    private val progress: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val morph = Morph(start = from, end = to)
        val androidPath = morph.toPath(progress = progress.coerceIn(0f, 1f))
        val bounds = android.graphics.RectF()
        androidPath.computeBounds(bounds, true)

        val scaleX = if (bounds.width() > 0f) size.width / bounds.width() else 1f
        val scaleY = if (bounds.height() > 0f) size.height / bounds.height() else 1f
        val matrix = Matrix().apply {
            postTranslate(-bounds.left, -bounds.top)
            postScale(scaleX, scaleY)
        }
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}
