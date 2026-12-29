@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Samsung One UI-style reachability gesture that works reliably OVER scrollable
 * lists (`LazyVerticalGrid`, `verticalScroll`) on every screen except News & PDF.
 *
 * Key architecture:
 * - Intercepts on `PointerEventPass.Initial` ONLY when the gesture starts in the
 *   bottom 38% trigger zone (or while already pulled down) AND the user drags DOWN
 *   past `touchSlop` (never blocks normal upward scrolling or taps!).
 * - Uses placement-phase `offset { IntOffset(...) }` so `SharedTransitionLayout`
 *   always tracks exact dragged cover coordinates when opening/closing the PDF reader.
 * - Zero `NestedScrollConnection` overhead on normal 120 FPS list scrolling.
 */
@Composable
fun Modifier.oneUiReachability(enabled: Boolean = true): Modifier {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val heightState = remember { mutableFloatStateOf(0f) }
    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(enabled) {
        if (!enabled && offset.value != 0f) {
            offset.animateTo(0f, settleSpec)
        }
    }

    if (!enabled) {
        return this.offset { IntOffset(0, offset.value.roundToInt()) }
    }

    return this
        .onSizeChanged { heightState.floatValue = it.height.toFloat() }
        .offset { IntOffset(0, offset.value.roundToInt()) }
        .pointerInput(enabled) {
            val touchSlop = viewConfiguration.touchSlop
            val velocityTracker = VelocityTracker()
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val h = heightState.floatValue
                val max = if (h > 0f) h * 0.30f else 450f
                val startedInBottomZone = h > 0f && down.position.y >= h * 0.62f
                val alreadyPulled = offset.value > 0f

                if (!startedInBottomZone && !alreadyPulled) {
                    return@awaitEachGesture
                }

                velocityTracker.resetTracking()
                velocityTracker.addPosition(down.uptimeMillis, down.position)

                var isDraggingReachability = alreadyPulled
                var totalDy = 0f
                var totalDx = 0f

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (isDraggingReachability) {
                            val velocityY = velocityTracker.calculateVelocity().y
                            val target = when {
                                velocityY > 550f && offset.value > 0f -> max
                                velocityY < -550f -> 0f
                                offset.value > max * 0.28f -> max
                                else -> 0f
                            }
                            scope.launch {
                                offset.animateTo(
                                    targetValue = target,
                                    animationSpec = settleSpec,
                                    initialVelocity = velocityY.coerceIn(-2500f, 2500f)
                                )
                            }
                        }
                        break
                    }

                    val delta = change.positionChange()
                    totalDy += delta.y
                    totalDx += delta.x

                    if (!isDraggingReachability) {
                        // Only claim the gesture if user clearly drags vertically downward.
                        if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                            break // Horizontal gesture — hand off immediately.
                        }
                        if (totalDy < -touchSlop) {
                            break // Upward drag (normal scroll down) — hand off immediately.
                        }
                        if (totalDy > touchSlop) {
                            isDraggingReachability = true
                        }
                    }

                    if (isDraggingReachability) {
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val current = offset.value
                        val resistance = if (current >= max && delta.y > 0f) {
                            val over = (current - max).coerceAtLeast(0f)
                            (0.28f * exp(-over / (max * 0.35f))).coerceIn(0.05f, 0.28f)
                        } else {
                            0.65f
                        }
                        val next = (current + delta.y * resistance).coerceIn(0f, max * 1.15f)
                        if (next != current) {
                            change.consume()
                            scope.launch { offset.snapTo(next) }
                        }
                    }
                }
            }
        }
}
