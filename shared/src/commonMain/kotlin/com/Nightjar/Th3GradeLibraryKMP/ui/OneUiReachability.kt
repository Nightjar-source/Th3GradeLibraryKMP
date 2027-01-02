@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Silky hyperbolic rubber-band damping: responsive at first touch, then cushions
 * smoothly instead of hitting a stiff wall.
 */
private fun liquidResistance(progress: Float, base: Float, falloff: Float): Float {
    return (base / (1f + progress.coerceIn(0f, 1.5f) * falloff)).coerceIn(0.08f, base)
}

/**
 * Unified Bidirectional Fluid Elastic Overscroll + Samsung One UI Reachability.
 * Uses GPU-only `graphicsLayer { translationY }` and momentum-carrying springs
 * (including `onPostFling` edge bounce) so dragging and flinging feel genuinely liquid.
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

    val settleSpec = remember {
        spring<Float>(
            dampingRatio = 0.74f,
            stiffness = 290f
        )
    }

    // Sync rawOffset whenever external Animatable changes (e.g. background tab reset)
    LaunchedEffect(overscrollOffset.value) {
        if (!overscrollOffset.isRunning && rawOffset != overscrollOffset.value) {
            rawOffset = overscrollOffset.value
        }
    }

    // Collapse smoothly when virtual keyboard appears
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    LaunchedEffect(isImeVisible) {
        if (isImeVisible && rawOffset != 0f) {
            snapJob?.cancel()
            overscrollOffset.snapTo(rawOffset)
            overscrollOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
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
    val maxAllowedPull = maxRestingTarget * 1.45f
    val maxBottomStretch = with(density) { 115.dp.toPx() }
    val reachabilityThreshold = maxRestingTarget * 0.45f
    val maxFlingBounce = with(density) { 52.dp.toPx() }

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

                    // 1. Top pull-down (Fluid Liquid Overscroll + Samsung One UI Reachability)
                    if (delta > 0f) {
                        val pullProgress = (current / maxAllowedPull).coerceIn(0f, 1.5f)
                        val resistance = liquidResistance(pullProgress, base = 0.62f, falloff = 2.2f)
                        val target = (current + delta * resistance).coerceAtMost(maxAllowedPull)
                        snapJob?.cancel()
                        rawOffset = target
                        return Offset(0f, delta)
                    }
                    // 2. Bottom stretch upwards when list reached the end
                    else if (delta < 0f && current <= 0f) {
                        val stretchProgress = (-current / maxBottomStretch).coerceIn(0f, 1.5f)
                        val resistance = liquidResistance(stretchProgress, base = 0.58f, falloff = 2.4f)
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
                        initialVelocity = (available.y * 0.30f).coerceIn(-1800f, 1800f),
                        animationSpec = settleSpec
                    ) { rawOffset = value }
                    return available
                } else if (current < 0f) {
                    overscrollOffset.snapTo(current)
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        initialVelocity = (available.y * 0.30f).coerceIn(-1800f, 1800f),
                        animationSpec = settleSpec
                    ) { rawOffset = value }
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // Catch leftover fling momentum hitting the top/bottom boundary for a fluid bounce
                if (!isImeVisible && rawOffset == 0f && abs(available.y) > 280f) {
                    val bounceTarget = (available.y * 0.012f).coerceIn(-maxFlingBounce, maxFlingBounce)
                    overscrollOffset.snapTo(0f)
                    overscrollOffset.animateTo(
                        targetValue = bounceTarget,
                        initialVelocity = (available.y * 0.18f).coerceIn(-1400f, 1400f),
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
                    ) { rawOffset = value }
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = settleSpec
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
        .graphicsLayer { translationY = rawOffset }
}

/**
 * Pure bidirectional liquid elastic overscroll for bottom sheets, modals, and inner scroll containers
 * (without One UI half-screen resting lock).
 */
@Composable
fun Modifier.liquidElasticOverscroll(
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    val density = LocalDensity.current
    val maxStretch = with(density) { 88.dp.toPx() }
    val maxFlingBounce = with(density) { 36.dp.toPx() }
    val overscrollOffset = remember { Animatable(0f) }
    var rawOffset by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    var snapJob by remember { mutableStateOf<Job?>(null) }

    val settleSpec = remember {
        spring<Float>(
            dampingRatio = 0.72f,
            stiffness = 275f
        )
    }

    val connection = remember(maxStretch, maxFlingBounce) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val current = rawOffset
                    if (current > 0f && available.y < 0f) {
                        val next = (current + available.y).coerceAtLeast(0f)
                        val consumedY = next - current
                        snapJob?.cancel()
                        rawOffset = next
                        return Offset(0f, consumedY)
                    }
                    if (current < 0f && available.y > 0f) {
                        val next = (current + available.y).coerceAtMost(0f)
                        val consumedY = next - current
                        snapJob?.cancel()
                        rawOffset = next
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
                if (source == NestedScrollSource.UserInput && delta != 0f) {
                    val current = rawOffset
                    val progress = (abs(current) / maxStretch).coerceIn(0f, 1.5f)
                    val resistance = liquidResistance(progress, base = 0.56f, falloff = 2.4f)
                    val target = (current + delta * resistance).coerceIn(-maxStretch, maxStretch)
                    snapJob?.cancel()
                    rawOffset = target
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = rawOffset
                if (current != 0f) {
                    overscrollOffset.snapTo(current)
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        initialVelocity = (available.y * 0.25f).coerceIn(-1500f, 1500f),
                        animationSpec = settleSpec
                    ) { rawOffset = value }
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (rawOffset == 0f && abs(available.y) > 250f) {
                    val bounceTarget = (available.y * 0.010f).coerceIn(-maxFlingBounce, maxFlingBounce)
                    overscrollOffset.snapTo(0f)
                    overscrollOffset.animateTo(
                        targetValue = bounceTarget,
                        initialVelocity = (available.y * 0.16f).coerceIn(-1200f, 1200f),
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f)
                    ) { rawOffset = value }
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = settleSpec
                    ) { rawOffset = value }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    return this
        .nestedScroll(connection)
        .graphicsLayer { translationY = rawOffset }
}
