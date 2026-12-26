@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Samsung One UI-style reachability:
 * - Swipe down near the bottom edge of the screen to bring content down (reachable).
 * - Swipe up to restore.
 *
 * This intentionally listens only in a bottom trigger zone so it does NOT interfere with
 * normal scrolling or the official Android overscroll/stretch.
 */
@Composable
fun Modifier.oneUiReachability(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val heightState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    return this
        .onSizeChanged { heightState.floatValue = it.height.toFloat() }
        .offset { IntOffset(0, offset.value.roundToInt()) }
        .pointerInput(enabled) {
            detectVerticalDragGestures(
                onDragEnd = {
                    val max = if (heightState.floatValue > 0f) heightState.floatValue * 0.42f else 600f
                    val target = if (offset.value > max * 0.30f) max else 0f
                    scope.launch {
                        offset.animateTo(target, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
                    }
                },
                onDragCancel = {
                    scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) }
                },
                onVerticalDrag = { change, dragAmount ->
                    val h = heightState.floatValue
                    val max = if (h > 0f) h * 0.42f else 600f
                    val startY = change.previousPosition.y
                    val inBottomZone = h > 0f && startY >= h * 0.72f
                    val current = offset.value
                    if (current > 0f || (inBottomZone && dragAmount > 6f)) {
                        val next = (current + dragAmount * 0.6f).coerceIn(0f, max)
                        if (next != current) {
                            change.consume()
                            scope.launch { offset.snapTo(next) }
                        }
                    }
                }
            )
        }
}
