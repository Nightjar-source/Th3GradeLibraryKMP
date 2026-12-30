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
 * with synchronous frame-locked offset updates (`rawOffset`) so dragging down
 * and scrolling back up never races with a coroutine `snapTo` or clips content
 * into a blank gap mid-gesture.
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
    var rawOffset by remember(overscrollOffset) { mutableFloatStateOf(overscrollOffset.value) }
    val scope = rememberCoroutineScope()
    var snapJob by remember { mutableStateOf<Job?>(null) }

    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    // Sync rawOffset whenever external Animatable changes (e.g. background tab reset)
    LaunchedEffect(overscrollOffset.value) {
        if (!overscrollOffset.isRunning && rawOffset != overscrollOffset.value) {
            rawOffset = overscrollOffset.value
        }
    }

    // Collapse immediately when virtual keyboard appears
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    LaunchedEffect(isImeVisible) {
        if (isImeVisible && rawOffset != 0f) {
            snapJob?.cancel()
            overscrollOffset.snapTo(rawOffset)
            overscrollOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium
                )
            ) { rawOffset = value }
        }
    }

    // Always collapse smoothly back to 0f when switching screens (resetKey) or entering excluded screens
    LaunchedEffect(enabled, resetWhenDisabled, resetKey) {
        if (rawOffset != 0f) {
            if (!enabled && resetWhenDisabled) {
                snapJob?.cancel()
                rawOffset = 0f
                overscrollOffset.snapTo(0f)
            } else if (resetKey != null) {
                snapJob?.cancel()
                overscrollOffset.snapTo(rawOffset)
                overscrollOffset.animateTo(0f, settleSpec) { rawOffset = value }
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

    val nestedScrollConnection = remember(componentHeight, maxRestingTarget, isImeVisible, enabled, overscrollOffset) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val current = rawOffset
                    // Collapse top pull-down synchronously FIRST before child list can scroll up
                    if (current > 0f && available.y < 0f) {
                        val newOffset = (current + available.y).coerceAtLeast(0f)
                        val consumedY = newOffset - current
                        snapJob?.cancel()
                        rawOffset = newOffset
                        if (newOffset == 0f) {
                            snapJob = scope.launch { overscrollOffset.snapTo(0f) }
                        }
                        return Offset(0f, consumedY)
                    }
                    // Collapse bottom stretch synchronously FIRST when user scrolls back down
                    if (current < 0f && available.y > 0f) {
                        val newOffset = (current + available.y).coerceAtMost(0f)
                        val consumedY = newOffset - current
                        snapJob?.cancel()
                        rawOffset = newOffset
                        if (newOffset == 0f) {
                            snapJob = scope.launch { overscrollOffset.snapTo(0f) }
                        }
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
                    val current = rawOffset

                    // 1. Top pull-down (Elastic Overscroll + Samsung One UI Reachability)
                    if (delta > 0f) {
                        val pullProgress = (current / maxAllowedPull).coerceIn(0f, 1f)
                        val resistance = (0.55f * (1f - pullProgress * pullProgress)).coerceIn(0.12f, 0.55f)
                        val target = (current + delta * resistance).coerceAtMost(maxAllowedPull)
                        snapJob?.cancel()
                        rawOffset = target
                        return Offset(0f, delta)
                    }
                    // 2. Bottom stretch upwards when list reached the end
                    else if (delta < 0f && current <= 0f) {
                        val stretchProgress = (-current / maxBottomStretch).coerceIn(0f, 1f)
                        val resistance = (0.45f * (1f - stretchProgress * stretchProgress)).coerceIn(0.10f, 0.45f)
                        val target = (current + delta * resistance).coerceAtLeast(-maxBottomStretch)
                        snapJob?.cancel()
                        rawOffset = target
                        return Offset(0f, delta)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = rawOffset
                if (current > 0f) {
                    val targetValue = if (!enabled || isImeVisible || available.y < -350f) {
                        0f
                    } else if (available.y > 600f || current >= reachabilityThreshold) {
                        maxRestingTarget
                    } else {
                        0f
                    }

                    overscrollOffset.snapTo(current)
                    overscrollOffset.animateTo(
                        targetValue = targetValue,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { rawOffset = value }
                    return available
                } else if (current < 0f) {
                    overscrollOffset.snapTo(current)
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.80f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { rawOffset = value }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    return this
        .onSizeChanged { componentHeight = it.height.toFloat() }
        .nestedScroll(nestedScrollConnection)
        .offset { IntOffset(0, rawOffset.roundToInt()) }
}
