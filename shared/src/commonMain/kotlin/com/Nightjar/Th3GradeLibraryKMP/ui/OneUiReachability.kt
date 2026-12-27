@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Samsung One UI-style reachability gesture powered by placement-phase IntOffset
 * and Material 3 Expressive spatial spring physics.
 *
 * Using placement-phase `offset { IntOffset(...) }` (zero recomposition, zero remeasurement)
 * instead of `graphicsLayer { translationY }` ensures `SharedTransitionLayout` / LookaheadScope
 * always reads the exact live visual coordinates of dragged book covers when opening and closing
 * the PDF reader.
 *
 * - Swipe down from the bottom trigger zone (72%+) to pull screen content within thumb reach.
 * - Rubber-band resistance softens pull past the target height.
 * - Velocity-aware fling snaps cleanly open or back to rest.
 * - Intentionally avoids NestedScrollConnection so normal scrolling stays 120 FPS with zero jank.
 */
@Composable
fun Modifier.oneUiReachability(enabled: Boolean = true): Modifier {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val heightState = remember { mutableFloatStateOf(0f) }
    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    // Smoothly return to rest when entering excluded screens (News or PDF reader)
    // so shared-element cover transitions always land on the exact final position.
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
            val velocityTracker = VelocityTracker()
            detectVerticalDragGestures(
                onDragStart = { velocityTracker.resetTracking() },
                onDragEnd = {
                    val h = heightState.floatValue
                    val max = if (h > 0f) h * 0.42f else 600f
                    val velocityY = velocityTracker.calculateVelocity().y
                    val target = when {
                        velocityY > 650f && offset.value > 0f -> max
                        velocityY < -650f -> 0f
                        offset.value > max * 0.30f -> max
                        else -> 0f
                    }
                    scope.launch {
                        offset.animateTo(
                            targetValue = target,
                            animationSpec = settleSpec,
                            initialVelocity = velocityY.coerceIn(-2500f, 2500f)
                        )
                    }
                },
                onDragCancel = {
                    scope.launch {
                        offset.animateTo(0f, settleSpec)
                    }
                },
                onVerticalDrag = { change, dragAmount ->
                    val h = heightState.floatValue
                    val max = if (h > 0f) h * 0.42f else 600f
                    val startY = change.previousPosition.y
                    val inBottomZone = h > 0f && startY >= h * 0.72f
                    val current = offset.value
                    if (current > 0f || (inBottomZone && dragAmount > 6f)) {
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val resistance = if (current >= max && dragAmount > 0f) {
                            // Progressive One UI rubber-band resistance beyond the target stop.
                            val over = (current - max).coerceAtLeast(0f)
                            (0.28f * exp(-over / (max * 0.35f))).coerceIn(0.05f, 0.28f)
                        } else {
                            0.62f
                        }
                        val next = (current + dragAmount * resistance).coerceIn(0f, max * 1.15f)
                        if (next != current) {
                            change.consume()
                            scope.launch { offset.snapTo(next) }
                        }
                    }
                }
            )
        }
}
