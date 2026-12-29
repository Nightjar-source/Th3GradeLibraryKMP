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
 * Samsung One UI-style reachability gesture engineered for instant 1-swipe activation
 * over scrollable lists (`LazyVerticalGrid`, `verticalScroll`) without breaking
 * native Android Stretch `EdgeEffect` overscroll or normal 120 FPS scrolling.
 *
 * - Uses a synchronous `localOffset` accumulator during drag so zero frames are lost.
 * - Activates on the first downward swipe in the bottom 35% zone (or anywhere when already pulled).
 * - Only resets offset when `resetWhenDisabled = true` (e.g., News screen), NOT when opening PDF,
 *   so closing the PDF reader returns the screen and book cover to their exact pulled position.
 * - Placement-phase `offset { IntOffset(...) }` ensures `SharedTransitionLayout` always reads
 *   exact live coordinates.
 */
@Composable
fun Modifier.oneUiReachability(
    enabled: Boolean = true,
    resetWhenDisabled: Boolean = true
): Modifier {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val heightState = remember { mutableFloatStateOf(0f) }
    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(enabled, resetWhenDisabled) {
        if (!enabled && resetWhenDisabled && offset.value != 0f) {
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
            val triggerSlop = viewConfiguration.touchSlop * 0.6f
            val velocityTracker = VelocityTracker()
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val h = heightState.floatValue
                val max = if (h > 0f) h * 0.30f else 450f
                val startedInBottomZone = h > 0f && down.position.y >= h * 0.65f
                var localOffset = offset.value
                val alreadyPulled = localOffset > 1f

                if (!startedInBottomZone && !alreadyPulled) {
                    return@awaitEachGesture
                }

                velocityTracker.resetTracking()
                velocityTracker.addPosition(down.uptimeMillis, down.position)

                var isDraggingReachability = false
                var totalDy = 0f
                var totalDx = 0f

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (isDraggingReachability) {
                            val velocityY = velocityTracker.calculateVelocity().y
                            val target = when {
                                velocityY > 450f && localOffset > 0f -> max
                                velocityY < -450f -> 0f
                                localOffset > max * 0.25f -> max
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
                        if (abs(totalDx) > triggerSlop && abs(totalDx) > abs(totalDy)) {
                            break // Horizontal gesture — hand off immediately.
                        }
                        if (!alreadyPulled && totalDy < -triggerSlop) {
                            break // Normal upward scroll from rest — hand off immediately.
                        }
                        if (alreadyPulled && abs(totalDy) > triggerSlop) {
                            isDraggingReachability = true
                        } else if (totalDy > triggerSlop) {
                            isDraggingReachability = true
                        }
                    }

                    if (isDraggingReachability) {
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val resistance = if (localOffset >= max && delta.y > 0f) {
                            val over = (localOffset - max).coerceAtLeast(0f)
                            (0.28f * exp(-over / (max * 0.35f))).coerceIn(0.05f, 0.28f)
                        } else {
                            0.72f
                        }
                        val next = (localOffset + delta.y * resistance).coerceIn(0f, max * 1.15f)
                        localOffset = next
                        change.consume()
                        scope.launch { offset.snapTo(next) }
                    }
                }
            }
        }
}
