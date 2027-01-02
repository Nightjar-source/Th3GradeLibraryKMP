@file:OptIn(androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.Nightjar.Th3GradeLibraryKMP.ui

import androidx.compose.animation.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.window.core.layout.WindowWidthSizeClass
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.Nightjar.Th3GradeLibraryKMP.LocalAnimatedVisibilityScope
import com.Nightjar.Th3GradeLibraryKMP.LocalSharedTransitionScope
import com.Nightjar.Th3GradeLibraryKMP.data.BookItem
import com.Nightjar.Th3GradeLibraryKMP.generated.resources.Res
import com.Nightjar.Th3GradeLibraryKMP.network.SyncEngine
import com.Nightjar.Th3GradeLibraryKMP.theme.LocalIsNavigatingBack
import com.Nightjar.Th3GradeLibraryKMP.theme.LocalIsReturningFromPdf
import com.Nightjar.Th3GradeLibraryKMP.theme.expressiveButtonMorph
import com.Nightjar.Th3GradeLibraryKMP.theme.liquidGlass

@Composable
fun BookmarksScreen(
    savedItems: List<BookItem>,
    savedPages: List<String>,
    isDark: Boolean,
    onNavigateToPdf: (BookItem, Int) -> Unit,
    bottomPadding: Dp = 130.dp,
    onScrollableStateChanged: (Boolean) -> Unit = {},
    lazyGridState: LazyGridState = rememberLazyGridState()
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            if (savedPages.isEmpty()) {
                LaunchedEffect(Unit) {
                    onScrollableStateChanged(false)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "لا توجد محفوظات",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "المحفوظات قسم خاص للصفحات التي تحفظها من قارئ الكتب والملازم اضغط على أيقونة النجمة للحفظ او الازالة او لاظهار الصفحات اضغط على اسم الملزمة او الكتاب",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 32.dp),
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                val canScroll by remember {
                    derivedStateOf {
                        lazyGridState.canScrollForward || lazyGridState.canScrollBackward
                    }
                }
                LaunchedEffect(canScroll) {
                    onScrollableStateChanged(canScroll)
                }

                val activeTarget = TransitionTargetTracker.activeTargetId
                val isTransitionActive = TransitionTargetTracker.isTransitionActive
                val isReturningFromPdf = LocalIsReturningFromPdf.current
                val groupedPages = remember(savedPages, activeTarget, isTransitionActive, isReturningFromPdf) {
                    com.Nightjar.Th3GradeLibraryKMP.core.BookmarksGrouper.group(savedPages, activeTarget, isTransitionActive, isReturningFromPdf)
                }

                val isNavigatingBack = LocalIsNavigatingBack.current
                LaunchedEffect(isNavigatingBack) {
                    if (isNavigatingBack) {
                        lazyGridState.stopScroll()
                    }
                }

                val adaptiveInfo = currentWindowAdaptiveInfo()
                val windowSizeClass = adaptiveInfo.windowSizeClass
                val widthClass = windowSizeClass.windowWidthSizeClass
                val heightClass = windowSizeClass.windowHeightSizeClass
                val windowInfo = LocalWindowInfo.current
                val density = LocalDensity.current
                val screenWidthDp = with(density) { windowInfo.containerSize.width.toDp() }
                val isMedium = widthClass != WindowWidthSizeClass.COMPACT
                val screenVisibilityScope = LocalAnimatedVisibilityScope.current
                val expandedSet by SyncEngine.expandedBookmarks.collectAsState()

                val statusBarHeight = WindowInsets.statusBars.add(WindowInsets.captionBar).asPaddingValues().calculateTopPadding()
                val dynamicTopPadding = statusBarHeight + com.Nightjar.Th3GradeLibraryKMP.adaptation.AdaptiveLayout.topBarHeight(heightClass, widthClass) + 12.dp

                val sortedBookIds = remember(groupedPages, savedItems) {
                    groupedPages.keys.sortedBy { bookId ->
                        savedItems.indexOfFirst { it.id == bookId }.takeIf { it >= 0 } ?: Int.MAX_VALUE
                    }
                }

                val dynamicBookmarkColumns = remember(widthClass, screenWidthDp) {
                    com.Nightjar.Th3GradeLibraryKMP.adaptation.AdaptiveLayout.bookmarksColumns(widthClass, screenWidthDp)
                }

                LazyVerticalGrid(
                    state = lazyGridState,
                    userScrollEnabled = true,
                    columns = dynamicBookmarkColumns,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = dynamicTopPadding, bottom = bottomPadding)
                ) {
                    items(sortedBookIds, key = { it }, contentType = { "bookmark_accordion" }) { bookId ->
                        val book = remember(bookId, savedItems) { savedItems.find { it.id == bookId } }
                        if (book != null) {
                            val pages = groupedPages[bookId] ?: emptyList()
                            BookAccordionItem(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultEffectsSpec(),
                                    fadeOutSpec = androidx.compose.material3.MaterialTheme.motionScheme.fastEffectsSpec(),
                                    placementSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultSpatialSpec()
                                ),
                                item = book,
                                pages = pages,
                                isPageSaved = { pageIdx -> savedPages.contains("${book.id}:$pageIdx") },
                                isDark = isDark,
                                isExpanded = expandedSet.contains(book.id),
                                onToggleExpand = { SyncEngine.toggleExpandedBookmark(book.id) },
                                onNavigateToPdf = { pageIdx -> onNavigateToPdf(book, pageIdx) },
                                screenVisibilityScope = screenVisibilityScope,
                                isWide = isMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BookAccordionItem(
    item: BookItem,
    pages: List<Int>,
    isPageSaved: (Int) -> Boolean,
    isDark: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNavigateToPdf: (Int) -> Unit,
    screenVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier,
    isWide: Boolean = false
) {
    // Dynamic page tracking (UI-free logic in core.TrackedPagesTracker): maintains pages
    // being animated out so shrinkVertically runs smoothly
    val trackedPages = remember { com.Nightjar.Th3GradeLibraryKMP.core.TrackedPagesTracker() }
    LaunchedEffect(pages) {
        trackedPages.onPagesChange(pages)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(isDark, borderRadius = 20.dp, alpha = 0.96f)
            .clip(RoundedCornerShape(20.dp))
    ) {
        // Accordion Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                    if (!TransitionTargetTracker.isTransitionActive) {
                        onToggleExpand()
                    }
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                val hasBundledCover = item.coverResName.isNotBlank() && item.coverResName != "app_icon" && item.id != "b_abood"
                if (hasBundledCover) {
                    val coverData = remember(item) {
                        try {
                            Res.getUri("drawable/${item.coverResName}." + if (item.coverResName in listOf("ayajaaa", "english", "englishactivity", "kss1")) "jpg" else "png")
                        } catch (_: Exception) {
                            null
                        }
                    }

                    val platformContext = LocalPlatformContext.current
                    val imageRequest = remember(item.id, coverData, platformContext) {
                        ImageRequest.Builder(platformContext)
                            .data(coverData)
                            .crossfade(false)
                            .precision(coil3.size.Precision.INEXACT)
                            .memoryCacheKey("book_cover_${item.id}")
                            .placeholderMemoryCacheKey("book_cover_${item.id}")
                            .diskCacheKey("book_cover_${item.id}")
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build()
                    }
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(
                                        Color(0xFF2563EB).copy(alpha = 0.25f),
                                        Color(0xFF1D4ED8).copy(alpha = 0.40f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val pagesCount = pages.size
                val pagesCountText = when {
                    pagesCount == 1 -> "صفحة واحدة محفوظة"
                    pagesCount == 2 -> "صفحتان محفوظتان"
                    pagesCount in 3..10 -> "$pagesCount صفحات محفوظة"
                    else -> "$pagesCount صفحة محفوظة"
                }
                Text(
                    text = pagesCountText,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            val arrowRotation by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "arrow_rotation"
            )
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "إغلاق" else "توسيع",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .graphicsLayer {
                        rotationZ = arrowRotation
                    }
            )
        }

        // Fluid and harmonized collapsible dropdown without competing animations or flashes
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                expandFrom = Alignment.Top,
                clip = true
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                shrinkTowards = Alignment.Top,
                clip = true
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Synchronized divider at top of expanded content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .height(1.dp)
                        .background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
                            CircleShape
                        )
                )
                val sharedTransitionScope = LocalSharedTransitionScope.current

                // Render all tracked pages sorted
                val sortedPages = remember(trackedPages.pages) { trackedPages.pages.sorted() }
                sortedPages.forEach { pageIndex ->
                    val rowInteractionSource = remember { MutableInteractionSource() }
                    val rowTargetKey = "bookmark_${item.id}_$pageIndex"
                    val isRowActiveTarget = (TransitionTargetTracker.isTransitionActive || LocalIsReturningFromPdf.current) &&
                            TransitionTargetTracker.activeTargetId == rowTargetKey

                    val rowBoundsSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.geometry.Rect>()
                    val rowEnterEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                    val rowExitEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    val rowSharedModifier = if (sharedTransitionScope != null && screenVisibilityScope != null && isExpanded) {
                        with(sharedTransitionScope) {
                            Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = rowTargetKey),
                                animatedVisibilityScope = screenVisibilityScope,
                                enter = fadeIn(animationSpec = rowEnterEffectsSpec),
                                exit = fadeOut(animationSpec = rowExitEffectsSpec),
                                renderInOverlayDuringTransition = true,
                                clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(14.dp)),
                                boundsTransform = { _, _ -> rowBoundsSpec },
                                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(contentScale = ContentScale.Crop, alignment = Alignment.Center)
                            )
                        }
                    } else Modifier

                    val isSavedLocally = isPageSaved(pageIndex)
                    val isVisible = isSavedLocally || isRowActiveTarget

                    // Remove exited page from tracker after shrink animation completes
                    LaunchedEffect(isVisible) {
                        if (!isVisible && !isRowActiveTarget) {
                            kotlinx.coroutines.delay(550)
                            if (!isPageSaved(pageIndex)) {
                                trackedPages.remove(pageIndex)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = expandVertically(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            expandFrom = Alignment.CenterVertically,
                            clip = true
                        ) + scaleIn(
                            initialScale = 0.90f,
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                        ) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                        exit = shrinkVertically(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            shrinkTowards = Alignment.CenterVertically,
                            clip = true
                        ) + scaleOut(
                            targetScale = 0.84f,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
                        ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(rowSharedModifier)
                                .expressiveButtonMorph(
                                    restRadius = 14.dp,
                                    pressedRadius = 10.dp,
                                    pressedScale = 0.96f,
                                    interactionSource = rowInteractionSource,
                                    backgroundColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    borderWidth = 1.dp,
                                    borderColor = if (isDark) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
                                )
                                .clickable(interactionSource = rowInteractionSource, indication = null) {
                                    TransitionTargetTracker.activeTargetId = rowTargetKey
                                    TransitionTargetTracker.isTransitionActive = true
                                    onNavigateToPdf(pageIndex)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = "Page",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "الصفحة رقم ${pageIndex + 1}",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
