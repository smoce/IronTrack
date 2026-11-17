package com.irontrack.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

/** Shared animation timings, so the whole app moves the same way. */
object Motion {
    const val SHORT = 180
    const val MEDIUM = 280

    fun <T> fast() = tween<T>(SHORT, easing = FastOutSlowInEasing)
    fun <T> standard() = tween<T>(MEDIUM, easing = FastOutSlowInEasing)

    /** Lists: items slide into place with a soft spring when added, removed or reordered. */
    val placement = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset(1, 1))
}
