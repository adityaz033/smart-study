package com.example.ui.social

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CoralRed
import com.example.ui.theme.PeachAccent
import com.example.ui.theme.SunshineYellow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun CameraFilterCarousel(
    filters: List<CameraFilterDefinition>,
    selectedCategory: CameraFilterCategory,
    selectedFilter: CameraFilterDefinition,
    favoriteFilterIds: Set<String>,
    recentFilterIds: List<String> = emptyList(),
    filterIntensity: Float,
    onSelectCategory: (CameraFilterCategory) -> Unit,
    onSelectFilter: (CameraFilterDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onResetToOriginal: () -> Unit,
    onOpenLensSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visibleFilters = remember(filters, selectedCategory, favoriteFilterIds, recentFilterIds) {
        CameraFilterLibrary.filterForCategory(filters, selectedCategory, favoriteFilterIds, recentFilterIds)
    }
    val listState = rememberLazyListState()
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    var suppressNextAutoSnap by remember { mutableStateOf(false) }

    // Scroll to selected item when selectedFilter changes externally or via tap/category switch
    LaunchedEffect(selectedFilter.id, selectedCategory, visibleFilters.size) {
        val idx = visibleFilters.indexOfFirst { it.id == selectedFilter.id }
        if (idx >= 0) {
            suppressNextAutoSnap = true
            listState.animateScrollToItem(idx)
            suppressNextAutoSnap = false
        } else if (visibleFilters.isNotEmpty()) {
            suppressNextAutoSnap = true
            listState.scrollToItem(0)
            suppressNextAutoSnap = false
        }
    }

    // Snapchat-style swipe-to-activate center lens when user finishes horizontal scroll/fling
    LaunchedEffect(listState, visibleFilters) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .drop(1)
            .collect { scrolling ->
                if (!scrolling && !suppressNextAutoSnap && visibleFilters.isNotEmpty()) {
                    val info = listState.layoutInfo
                    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                    val centerItem = info.visibleItemsInfo.minByOrNull { item ->
                        abs((item.offset + item.size / 2) - viewportCenter)
                    }
                    val target = centerItem?.let { visibleFilters.getOrNull(it.index) }
                    if (target != null && target.id != selectedFilter.id) {
                        onSelectFilter(target)
                    }
                }
            }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Active Lens intensity, favorite & reset toolbar
        if (selectedFilter.effectKey != CameraEffectKey.ORIGINAL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedFilter.supportsIntensity) {
                    Text(
                        text = "${(filterIntensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(38.dp)
                    )
                    Slider(
                        value = filterIntensity,
                        onValueChange = onIntensityChange,
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = SunshineYellow,
                            activeTrackColor = CoralRed,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("camera_filter_intensity_slider")
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                IconButton(
                    onClick = { onToggleFavorite(selectedFilter.id) },
                    modifier = Modifier.testTag("camera_favorite_filter_button")
                ) {
                    val isFav = selectedFilter.id in favoriteFilterIds
                    Icon(
                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFav) "Remove lens from favorites" else "Favorite lens",
                        tint = if (isFav) CoralRed else Color.White
                    )
                }
                IconButton(
                    onClick = onResetToOriginal,
                    modifier = Modifier.testTag("camera_reset_filter_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Reset to Original",
                        tint = Color.White
                    )
                }
            }
        }

        // Category pills strip (For You, Trending, Recent, Favorites, Aesthetic, Beauty, Portrait, Fun & AR, etc.)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("camera_filter_categories_row")
        ) {
            if (onOpenLensSearch != null) {
                item(key = "lens_explore_shortcut") {
                    Surface(
                        onClick = onOpenLensSearch,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.56f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("camera_carousel_search_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Browse all lenses",
                                tint = SunshineYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Explore",
                                style = MaterialTheme.typography.labelMedium,
                                color = SunshineYellow,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            itemsIndexed(CameraFilterCategory.entries, key = { _, cat -> cat.id }) { _, category ->
                val isSelected = selectedCategory == category
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) CoralRed else Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) SunshineYellow.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.24f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("camera_category_tab_${category.id}")
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (visibleFilters.size <= 1 && (selectedCategory == CameraFilterCategory.FAVORITES || selectedCategory == CameraFilterCategory.RECENT)) {
            Text(
                text = if (selectedCategory == CameraFilterCategory.FAVORITES) {
                    "Tap the heart on any Lens to pin it to Favorites."
                } else {
                    "Lenses you try appear here automatically."
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                textAlign = TextAlign.Center
            )
        }

        // Snapchat-Style Center-Highlighted Horizontal Circular Lens Carousel
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideInset = ((maxWidth - 80.dp) / 2f).coerceAtLeast(16.dp)
            LazyRow(
                state = listState,
                flingBehavior = snapBehavior,
                contentPadding = PaddingValues(horizontal = sideInset, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("camera_circular_filter_carousel")
            ) {
                itemsIndexed(visibleFilters, key = { _, filter -> filter.id }) { index, filter ->
                    val isSelected = selectedFilter.id == filter.id
                    val isFav = filter.id in favoriteFilterIds
                    CircularFilterBubble(
                        filter = filter,
                        isSelected = isSelected,
                        isFavorite = isFav,
                        onClick = {
                            onSelectFilter(filter)
                            scope.launch {
                                suppressNextAutoSnap = true
                                listState.animateScrollToItem(index)
                                suppressNextAutoSnap = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CircularFilterBubble(
    filter: CameraFilterDefinition,
    isSelected: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val accentColor = remember(filter.accentHex) { Color(filter.accentHex) }
    val bubbleGradient = remember(filter.category, filter.effectKey, accentColor) {
        if (filter.effectKey == CameraEffectKey.ORIGINAL) {
            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.12f)))
        } else {
            Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = 0.92f),
                    when (filter.category) {
                        CameraFilterCategory.FACE_AR -> CoralRed
                        CameraFilterCategory.DATE_TIME -> SunshineYellow
                        CameraFilterCategory.GREETING -> PeachAccent
                        CameraFilterCategory.FRAME -> Color(0xFFFFF6EC)
                        else -> Color(0xFF2B2327)
                    }
                )
            )
        }
    }

    val circleSize by animateDpAsState(
        targetValue = if (isSelected) 72.dp else 52.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "lens_circle_size"
    )
    val ringColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.65f),
        label = "lens_ring_color"
    )
    val itemAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.84f,
        label = "lens_alpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .width(80.dp)
            .alpha(itemAlpha)
            .testTag("filter_circle_${filter.id}")
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(circleSize)
                    .then(if (isSelected) Modifier.shadow(10.dp, CircleShape) else Modifier)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 3.5.dp else 1.5.dp,
                        color = ringColor,
                        shape = CircleShape
                    )
                    .padding(if (isSelected) 4.dp else 3.dp)
                    .clip(CircleShape)
                    .background(bubbleGradient),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = filter.iconEmoji,
                    fontSize = if (isSelected) 28.sp else 20.sp
                )
            }
            if (isFavorite || filter.featured) {
                Surface(
                    shape = CircleShape,
                    color = if (isFavorite) CoralRed else SunshineYellow,
                    modifier = Modifier.size(if (isSelected) 18.dp else 15.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (isFavorite) Color.White else Color(0xFF292929),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = filter.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) SunshineYellow else Color.White,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
