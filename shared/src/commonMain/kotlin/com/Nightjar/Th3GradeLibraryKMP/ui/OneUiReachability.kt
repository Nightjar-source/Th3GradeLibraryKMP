@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Unified Bidirectional Elastic Overscroll + Samsung One UI Reachability,
 * ported directly from caliq5's proven `NestedScrollConnection` architecture:
 *
 * - Works from ANYWHERE on the screen (no awkward bottom-only trigger zone).
 * - Never intercepts normal scrolling, taps, or horizontal swipes (`onPostScroll` only runs
 *   when the scrollable child hits the very top or bottom edge).
 * - Top pull-down: smooth quadratic resistance curve with One UI resting snap (140dp..220dp).
 * - Bottom pull-up: smooth elastic stretch bounce (-75dp max) on every screen.
 * - Uses placement-phase `offset { IntOffset(...) }` so `SharedTransitionLayout` always reads
 *   exact live dragged cover coordinates when opening/closing the PDF reader.
 * - Auto-collapses cleanly when the IME keyboard opens.
 * - Only resets when `resetWhenDisabled = true` (News screen), NOT when opening PDF.
 */
@Composable
fun Modifier.oneUiReachability(
    enabled: Boolean = true,
    resetWhenDisabled: Boolean = true,
    resetKey: Any? = null,
    stateOffset: Animatable<Float, AnimationVector1D>? = null
): Modifier {
    val density = LocalDensity.current
    var componentHeight by remember { mutableFloatStateOf(0f) }
    val overscrollOffset = stateOffset ?: remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var snapJob by remember { mutableStateOf<Job?>(null) }

    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    // Collapse immediately when virtual keyboard appears
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    LaunchedEffect(isImeVisible) {
        if (isImeVisible && overscrollOffset.value != 0f) {
            snapJob?.cancel()
            overscrollOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // Always collapse smoothly back to 0f when switching screens (resetKey) or entering excluded screens (PDF, News)
    LaunchedEffect(enabled, resetWhenDisabled, resetKey) {
        if (overscrollOffset.value != 0f) {
            if (!enabled && resetWhenDisabled) {
                snapJob?.cancel()
                overscrollOffset.snapTo(0f)
            } else {
                snapJob?.cancel()
                overscrollOffset.animateTo(0f, settleSpec)
            }
        }
    }

    if (!enabled) {
        return this
    }

    val maxRestingTarget = with(density) {
        val calculated = if (componentHeight > 0f) componentHeight * 0.28f else 180.dp.toPx()
        calculated.coerceIn(140.dp.toPx(), 220.dp.toPx())
    }
    val maxAllowedPull = maxRestingTarget * 1.35f
    val maxBottomStretch = with(density) { 75.dp.toPx() }
    val reachabilityThreshold = maxRestingTarget * 0.45f

    val nestedScrollConnection = remember(componentHeight, maxRestingTarget, isImeVisible, enabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val current = overscrollOffset.value
                    // Collapse top pull-down first when user scrolls back up
                    if (current > 0f && available.y < 0f) {
                        val newOffset = (current + available.y).coerceAtLeast(0f)
                        val consumedY = newOffset - current
                        snapJob?.cancel()
                        snapJob = scope.launch { overscrollOffset.snapTo(newOffset) }
                        return Offset(0f, consumedY)
                    }
                    // Collapse bottom stretch first when user scrolls back down
                    if (current < 0f && available.y > 0f) {
                        val newOffset = (current + available.y).coerceAtMost(0f)
                        val consumedY = newOffset - current
                        snapJob?.cancel()
                        snapJob = scope.launch { overscrollOffset.snapTo(newOffset) }
                        return Offset(0f, consumedY)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                if (source == NestedScrollSource.UserInput && !isImeVisible) {
                    val current = overscrollOffset.value

                    // 1. Top pull-down (Elastic Overscroll + Samsung One UI Reachability)
                    if (delta > 0f) {
                        val pullProgress = (current / maxAllowedPull).coerceIn(0f, 1f)
                        val resistance = (0.55f * (1f - pullProgress * pullProgress)).coerceIn(0.12f, 0.55f)
                        val target = (current + delta * resistance).coerceAtMost(maxAllowedPull)
                        snapJob?.cancel()
                        snapJob = scope.launch { overscrollOffset.snapTo(target) }
                        return Offset(0f, delta)
                    }
                    // 2. Bottom stretch upwards when list reached the end
                    else if (delta < 0f && current <= 0f) {
                        val stretchProgress = (-current / maxBottomStretch).coerceIn(0f, 1f)
                        val resistance = (0.45f * (1f - stretchProgress * stretchProgress)).coerceIn(0.10f, 0.45f)
                        val target = (current + delta * resistance).coerceAtLeast(-maxBottomStretch)
                        snapJob?.cancel()
                        snapJob = scope.launch { overscrollOffset.snapTo(target) }
                        return Offset(0f, delta)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = overscrollOffset.value
                if (current > 0f) {
                    val targetValue = if (!enabled || isImeVisible || available.y < -350f) {
                        0f
                    } else if (available.y > 600f || current >= reachabilityThreshold) {
                        maxRestingTarget
                    } else {
                        0f
                    }

                    overscrollOffset.animateTo(
                        targetValue = targetValue,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    return available
                } else if (current < 0f) {
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.80f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    return this
        .onSizeChanged { componentHeight = it.height.toFloat() }
        .nestedScroll(nestedScrollConnection)
        .offset { IntOffset(0, overscrollOffset.value.roundToInt()) }
}
