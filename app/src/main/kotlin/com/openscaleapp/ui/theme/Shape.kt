package com.openscaleapp.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val OpenScaleShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/**
 * Expressive asymmetric and grouped shapes following Material 3 Expressive geometry.
 */
object ExpressiveShapes {
    val PillShape: Shape = CircleShape

    val HeroCardShape: Shape = RoundedCornerShape(
        topStart = 36.dp,
        topEnd = 36.dp,
        bottomStart = 20.dp,
        bottomEnd = 20.dp
    )

    val HighlightCardShape: Shape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 16.dp,
        bottomStart = 16.dp,
        bottomEnd = 28.dp
    )

    val GroupSingle: Shape = RoundedCornerShape(24.dp)

    val GroupTop: Shape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomStart = 6.dp,
        bottomEnd = 6.dp
    )

    val GroupMiddle: Shape = RoundedCornerShape(6.dp)

    val GroupBottom: Shape = RoundedCornerShape(
        topStart = 6.dp,
        topEnd = 6.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp
    )

    val GridTopStart: Shape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 8.dp,
        bottomStart = 8.dp,
        bottomEnd = 8.dp
    )

    val GridTopEnd: Shape = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 24.dp,
        bottomStart = 8.dp,
        bottomEnd = 8.dp
    )

    val GridBottomStart: Shape = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 8.dp,
        bottomStart = 24.dp,
        bottomEnd = 8.dp
    )

    val GridBottomEnd: Shape = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 8.dp,
        bottomStart = 8.dp,
        bottomEnd = 24.dp
    )

    val GridInner: Shape = RoundedCornerShape(8.dp)

    fun groupedItemShape(index: Int, totalCount: Int): Shape = when {
        totalCount <= 1 -> GroupSingle
        index == 0 -> GroupTop
        index == totalCount - 1 -> GroupBottom
        else -> GroupMiddle
    }
}
