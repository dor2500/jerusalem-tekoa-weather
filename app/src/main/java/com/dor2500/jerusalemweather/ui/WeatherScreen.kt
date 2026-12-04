package com.dor2500.jerusalemweather.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.dor2500.jerusalemweather.data.model.ClothingAdvice
import com.dor2500.jerusalemweather.data.model.ClothingIconType
import com.dor2500.jerusalemweather.data.model.DailyForecastItem
import com.dor2500.jerusalemweather.data.model.HourlyForecastItem
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.data.model.WeatherCondition
import com.dor2500.jerusalemweather.data.model.YerushamayimAlert
import com.dor2500.jerusalemweather.domain.ClothingRuleEngine
import com.dor2500.jerusalemweather.ui.components.AnimatedClothingIcon
import com.dor2500.jerusalemweather.ui.components.ExpressiveMorphShape
import com.dor2500.jerusalemweather.ui.components.ExpressivePolygons
import kotlin.math.roundToInt

/**
 * Flat, tactile Material 3 Expressive weather UI with solid tonal surfaces,
 * morphing RoundedPolygon badges, Connected Button Group city selector,
 * verbatim 02ws.co.il data + Coil clothing images, and GitHub Releases updater.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun WeatherScreen(
    state: WeatherScreenState,
    onSelectLocation: (LocationId) -> Unit,
    onRefresh: () -> Unit,
    onSetDetailExpanded: (Boolean) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onOpenReleasesInBrowser: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val weather = state.activeWeather
    val advice = state.activeAdvice
    val pullState = rememberPullToRefreshState()

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRefresh()
            },
            state = pullState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusPadding.calculateTopPadding())
        ) {
            SharedTransitionLayout {
                AnimatedContent(
                    targetState = state.isDetailExpanded,
                    transitionSpec = {
                        fadeIn(
                            spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) togetherWith fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                    },
                    label = "detailTransition"
                ) { expanded ->
                    if (!expanded) {
                        val pagerState = rememberPagerState(
                            initialPage = if (state.selectedLocation == LocationId.JERUSALEM) 0 else 1,
                            pageCount = { 2 }
                        )

                        LaunchedEffect(state.selectedLocation) {
                            val targetPage = if (state.selectedLocation == LocationId.JERUSALEM) 0 else 1
                            if (pagerState.currentPage != targetPage) {
                                pagerState.animateScrollToPage(
                                    page = targetPage,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }

                        LaunchedEffect(pagerState) {
                            snapshotFlow { pagerState.settledPage }.collect { page ->
                                val newLoc = if (page == 0) LocationId.JERUSALEM else LocationId.TEKOA
                                if (newLoc != state.selectedLocation) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectLocation(newLoc)
                                }
                            }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                            ) {
                                ExpressiveTopBar(
                                    selected = state.selectedLocation,
                                    jerusalemTemp = state.bundle.jerusalem.temperatureC,
                                    tekoaTemp = state.bundle.tekoa.temperatureC,
                                    hasUpdateAvailable = state.hasUpdateAvailable,
                                    onSelect = { loc ->
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectLocation(loc)
                                    },
                                    onUpdateClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenUpdateDialog()
                                    },
                                    onRefreshClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRefresh()
                                    }
                                )
                            }

                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val pageWeather = if (page == 0) state.bundle.jerusalem else state.bundle.tekoa
                                val pageAdvice = ClothingRuleEngine.recommend(pageWeather)
                                val listState = rememberLazyListState()
                                val scrollMorphFactor = (listState.firstVisibleItemScrollOffset / 300f).coerceIn(0f, 1f)

                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 6.dp,
                                        bottom = navPadding.calculateBottomPadding() + 24.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (state.bundle.errorMessage != null) {
                                        item {
                                            OfflineBanner(
                                                message = state.bundle.errorMessage,
                                                onRetry = onRefresh
                                            )
                                        }
                                    }

                                    item {
                                        HeroTemperatureCard(
                                            weather = pageWeather,
                                            scrollMorphFactor = scrollMorphFactor
                                        )
                                    }

                                    item {
                                        val isCurrentPage = page == pagerState.currentPage
                                        with(this@SharedTransitionLayout) {
                                            ClothingAdviceCard(
                                                weather = pageWeather,
                                                advice = pageAdvice,
                                                modifier = (if (isCurrentPage) {
                                                    Modifier.sharedBounds(
                                                        sharedContentState = rememberSharedContentState(key = "clothingCard"),
                                                        animatedVisibilityScope = this@AnimatedContent
                                                    )
                                                } else {
                                                    Modifier
                                                }).clickable {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSetDetailExpanded(true)
                                                }
                                            )
                                        }
                                    }

                                    if (pageWeather.alerts.isNotEmpty()) {
                                        item {
                                            YerushamayimAlertsCard(alerts = pageWeather.alerts)
                                        }
                                    }

                                    if (pageWeather.hourly.isNotEmpty()) {
                                        item {
                                            HourlyForecastStrip(hourly = pageWeather.hourly)
                                        }
                                    }

                                    if (pageWeather.daily.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = "תחזית לימים הקרובים",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                            )
                                        }
                                        items(pageWeather.daily) { day ->
                                            DailyForecastRow(day = day)
                                        }
                                    }

                                    if (!pageWeather.parseStatus.isNullOrBlank()) {
                                        item {
                                            ParseStatusChip(status = pageWeather.parseStatus)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        with(this@SharedTransitionLayout) {
                            ExpandedClothingDetailScreen(
                                weather = weather,
                                advice = advice,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 12.dp,
                                        bottom = navPadding.calculateBottomPadding() + 24.dp
                                    )
                                    .sharedBounds(
                                        sharedContentState = rememberSharedContentState(key = "clothingCard"),
                                        animatedVisibilityScope = this@AnimatedContent
                                    ),
                                onBack = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetDetailExpanded(false)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (state.showUpdateDialog) {
            UpdateReleaseDialog(
                updateState = state.updateState,
                onDismiss = onDismissUpdateDialog,
                onCheckAgain = onCheckForUpdates,
                onDownloadAndInstall = onDownloadAndInstallUpdate,
                onOpenInBrowser = onOpenReleasesInBrowser
            )
        }
    }
}

/**
 * Material 3 Expressive Connected Button Group where the active city expands smoothly
 * using spring physics, paired with flat tonal action buttons.
 */
@Composable
private fun ExpressiveTopBar(
    selected: LocationId,
    jerusalemTemp: Double,
    tekoaTemp: Double,
    hasUpdateAvailable: Boolean,
    onSelect: (LocationId) -> Unit,
    onUpdateClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    val jerusalemWeight by animateFloatAsState(
        targetValue = if (selected == LocationId.JERUSALEM) 1.35f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "jlmWeight"
    )
    val tekoaWeight by animateFloatAsState(
        targetValue = if (selected == LocationId.TEKOA) 1.35f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tekoaWeight"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Connected Button Group (RTL: start = right, end = left)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            ConnectedCityButton(
                title = "ירושלים ${jerusalemTemp.roundToInt()}°",
                isSelected = selected == LocationId.JERUSALEM,
                shape = RoundedCornerShape(
                    topStart = 24.dp,
                    bottomStart = 24.dp,
                    topEnd = 6.dp,
                    bottomEnd = 6.dp
                ),
                onClick = { onSelect(LocationId.JERUSALEM) },
                modifier = Modifier.weight(jerusalemWeight)
            )
            ConnectedCityButton(
                title = "תקוע ${tekoaTemp.roundToInt()}°",
                isSelected = selected == LocationId.TEKOA,
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    bottomStart = 6.dp,
                    topEnd = 24.dp,
                    bottomEnd = 24.dp
                ),
                onClick = { onSelect(LocationId.TEKOA) },
                modifier = Modifier.weight(tekoaWeight)
            )
        }

        Box {
            FilledTonalIconButton(
                onClick = onUpdateClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (hasUpdateAvailable) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (hasUpdateAvailable) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = "עדכונים מ-GitHub Releases"
                )
            }
            if (hasUpdateAvailable) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }
        }

        FilledTonalIconButton(
            onClick = onRefreshClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "רענון"
            )
        }
    }
}

@Composable
private fun ConnectedCityButton(
    title: String,
    isSelected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier.height(46.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = 15.sp
                ),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }
    }
}

@Composable
private fun OfflineBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("נסה שוב", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HeroTemperatureCard(
    weather: LocationWeather,
    scrollMorphFactor: Float
) {
    var tappedToggle by remember { mutableStateOf(false) }
    val morphProgress by animateFloatAsState(
        targetValue = if (tappedToggle) 1f else (scrollMorphFactor * 0.65f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "heroShapeMorph"
    )
    val basePolygon = ExpressivePolygons.forCondition(weather.condition)
    val targetPolygon = if (weather.location == LocationId.JERUSALEM) {
        ExpressivePolygons.Clover
    } else {
        ExpressivePolygons.Sunburst
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = weather.location.hebrewName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${weather.location.subtitle} • ${weather.location.elevationMeters} מ׳",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = weather.observedAtLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${weather.temperatureC.roundToInt()}°",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = weather.conditionHebrew,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = weather.feelsLikeLabel ?: "מורגש: ${weather.feelsLikeC.roundToInt()}°",
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Oversized Material 3 Expressive Morphing Weather Badge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(ExpressiveMorphShape(basePolygon, targetPolygon, morphProgress))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable { tappedToggle = !tappedToggle }
                ) {
                    if (!weather.sourceWeatherIconUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = weather.sourceWeatherIconUrl,
                            contentDescription = weather.conditionHebrew,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(52.dp),
                            error = {
                                ConditionFallbackIcon(weather.condition)
                            }
                        )
                    } else {
                        ConditionFallbackIcon(weather.condition)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricBlock(
                    icon = Icons.Rounded.Air,
                    label = "רוח",
                    value = "${weather.windSpeedKmh} קמ״ש",
                    modifier = Modifier.weight(1f)
                )
                MetricBlock(
                    icon = Icons.Rounded.Umbrella,
                    label = "גשם",
                    value = "${weather.rainChancePercent}%",
                    modifier = Modifier.weight(1f)
                )
                MetricBlock(
                    icon = Icons.Rounded.WaterDrop,
                    label = "לחות",
                    value = "${weather.humidityPercent}%",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ConditionFallbackIcon(condition: WeatherCondition) {
    val icon = when (condition) {
        WeatherCondition.CLEAR -> Icons.Rounded.WbSunny
        WeatherCondition.RAIN, WeatherCondition.STORM -> Icons.Rounded.Umbrella
        WeatherCondition.COLD_WIND -> Icons.Rounded.Air
        else -> Icons.Rounded.Thermostat
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(42.dp)
    )
}

@Composable
private fun MetricBlock(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = 15.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ClothingAdviceCard(
    weather: LocationWeather,
    advice: ClothingAdvice,
    modifier: Modifier = Modifier
) {
    val shapeMorph by animateFloatAsState(
        targetValue = if (weather.location == LocationId.JERUSALEM) 0f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "clothMorph"
    )

    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (weather.location == LocationId.JERUSALEM) {
                        "מה ללבוש (ירושמיים)"
                    } else {
                        "המלצת לבוש (תקוע)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "פירוט השכבות ←",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val primaryIcon = advice.layers.firstOrNull()?.icon ?: ClothingIconType.COAT
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(
                            ExpressiveMorphShape(
                                from = ExpressivePolygons.ScallopedCookie,
                                to = ExpressivePolygons.Squircle,
                                progress = shapeMorph
                            )
                        )
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    if (!weather.sourceClothingImageUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = weather.sourceClothingImageUrl,
                            contentDescription = advice.headline,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(48.dp),
                            error = {
                                AnimatedClothingIcon(
                                    type = primaryIcon,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        )
                    } else {
                        AnimatedClothingIcon(
                            type = primaryIcon,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = advice.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = advice.subtext,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun YerushamayimAlertsCard(alerts: List<YerushamayimAlert>) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "עדכון מירושמיים",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            alerts.forEach { alert ->
                if (alert.title.isNotBlank()) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (alert.description.isNotBlank()) {
                    Text(
                        text = alert.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedClothingDetailScreen(
    weather: LocationWeather,
    advice: ClothingAdvice,
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "חזרה"
                    )
                }
                Text(
                    text = "${weather.location.hebrewName} • ${weather.temperatureC.roundToInt()}°",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = advice.headline,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = advice.subtext,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            advice.layers.forEach { layer ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(
                                    ExpressiveMorphShape(
                                        ExpressivePolygons.Squircle,
                                        ExpressivePolygons.ScallopedCookie,
                                        0.35f
                                    )
                                )
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            AnimatedClothingIcon(
                                type = layer.icon,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = layer.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            listOfNotNull(advice.rainNote, advice.windNote, advice.eveningNote).forEach { note ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Thermostat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            note,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyForecastStrip(hourly: List<HourlyForecastItem>) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Text(
                text = "תחזית לפי שעות",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(hourly) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                item.hourLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${item.tempC.roundToInt()}°",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${item.rainChancePercent}% גשם",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastRow(day: DailyForecastItem) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${day.dayLabel} (${day.dateLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = day.summaryHebrew,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${day.minTempC.roundToInt()}° / ${day.maxTempC.roundToInt()}°",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (day.rainChancePercent > 0) {
                    Text(
                        text = "${day.rainChancePercent}% משקעים",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ParseStatusChip(status: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UpdateReleaseDialog(
    updateState: UpdateCheckState,
    onDismiss: () -> Unit,
    onCheckAgain: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onOpenInBrowser: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "עדכוני אפליקציה (GitHub Releases)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (updateState) {
                    UpdateCheckState.Idle,
                    UpdateCheckState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Text("בודק גרסה חדשה ב-GitHub Releases...")
                        }
                    }

                    is UpdateCheckState.UpToDate -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("מותקנת אצלך הגרסה העדכנית ביותר (v${updateState.currentVersion}).")
                        }
                    }

                    is UpdateCheckState.Available -> {
                        Text(
                            text = "נמצאה גרסה חדשה: ${updateState.release.tagName} (מותקנת: v${updateState.currentVersion})",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (updateState.release.notes.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = updateState.release.notes,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                )
                            }
                        }
                    }

                    is UpdateCheckState.Downloading -> {
                        val pct = (updateState.progress * 100).roundToInt()
                        Text("מוריד עדכון ${updateState.release.tagName}... $pct%")
                        LinearProgressIndicator(
                            progress = { updateState.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is UpdateCheckState.ReadyToInstall -> {
                        Text(
                            text = if (updateState.needsInstallPermission) {
                                "הקובץ ירד בהצלחה. יש לאשר התקנת אפליקציות ממקור זה בהגדרות ולאחר מכן ללחוץ שוב על התקן."
                            } else {
                                "העדכון ${updateState.release.tagName} מוכן להתקנה."
                            }
                        )
                    }

                    is UpdateCheckState.Error -> {
                        Text(
                            text = updateState.message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is UpdateCheckState.Available -> {
                    FilledTonalButton(onClick = onDownloadAndInstall) {
                        Text(
                            text = if (updateState.release.apkAsset != null) "הורד והתקן" else "פתח ב-GitHub",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is UpdateCheckState.ReadyToInstall -> {
                    FilledTonalButton(onClick = onDownloadAndInstall) {
                        Text("התקן עכשיו", fontWeight = FontWeight.Bold)
                    }
                }

                is UpdateCheckState.UpToDate,
                is UpdateCheckState.Error -> {
                    FilledTonalButton(onClick = onCheckAgain) {
                        Text("בדוק שוב")
                    }
                }

                else -> {}
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val releaseUrl = when (updateState) {
                    is UpdateCheckState.Available -> updateState.release.htmlUrl
                    is UpdateCheckState.Downloading -> updateState.release.htmlUrl
                    is UpdateCheckState.ReadyToInstall -> updateState.release.htmlUrl
                    is UpdateCheckState.Error -> updateState.releaseUrl
                    else -> "https://github.com/dor2500/jerusalem-tekoa-weather/releases"
                }
                TextButton(onClick = { onOpenInBrowser(releaseUrl) }) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Releases")
                }
                TextButton(onClick = onDismiss) {
                    Text("סגור")
                }
            }
        }
    )
}
