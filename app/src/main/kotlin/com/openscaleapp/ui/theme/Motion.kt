package com.openscaleapp.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset

/**
 * Centralized spring physics specifications inspired by Material 3 Expressive Motion.
 */
object OpenScaleMotion {
    fun <T> spatialSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 380f
    )

    fun <T> fastSpatialSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 620f
    )

    fun <T> effectsSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 500f
    )

    val intOffsetSpatial: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.75f,
        stiffness = 420f
    )
}
