@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One UI-style reachability: pull down at top to move content toward screen middle.
 * Pull up (or fling up) to return. Small top-edge pull is left to the platform overscroll
 * (official stretch/glow); reachability engages only after a deliberate pull threshold.
 */
@Composable
fun Modifier.oneUiReachability(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val heightState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val pullAccum = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val current = offset.value
                if (available.y > 0f) {
                    // Finger moving down resets upward accumulator.
                    pullAccum.floatValue = 0f
                }
                if (current > 0f && available.y < 0f) {
                    // Returning: consume upward delta to bring content back first.
                    val newOffset = (current + available.y).coerceAtLeast(0f)
                    val consumed = newOffset - current
                    pullAccum.floatValue = 0f
                    scope.launch { offset.snapTo(newOffset) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y <= 0f) return Offset.Zero
                val max = if (heightState.floatValue > 0f) heightState.floatValue * 0.42f else 600f
                // Let the platform overscroll (stretch/glow) handle the first part of the pull.
                val engageThreshold = 72f
                if (offset.value <= 0f) {
                    pullAccum.floatValue += available.y
                    if (pullAccum.floatValue < engageThreshold) {
                        return Offset.Zero // do not consume -> official overscroll shows
                    }
                }
                val resistance = 0.45f * (1f - (offset.value / max).coerceIn(0f, 1f) * 0.7f)
                val newOffset = (offset.value + available.y * resistance).coerceAtMost(max)
                scope.launch { offset.snapTo(newOffset) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pullAccum.floatValue = 0f
                if (offset.value <= 0f) return Velocity.Zero
                if (available.y < -100f) {
                    offset.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
                    return Velocity(0f, available.y * 0.3f)
                }
                return Velocity.Zero
            }
        }
    }
    return this
        .onSizeChanged { heightState.floatValue = it.height.toFloat() }
        .nestedScroll(connection)
        .offset { IntOffset(0, offset.value.roundToInt()) }
}
