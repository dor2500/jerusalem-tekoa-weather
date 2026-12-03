package com.dor2500.jerusalemweather.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dor2500.jerusalemweather.data.model.ClothingAdvice
import com.dor2500.jerusalemweather.data.model.DailyForecastItem
import com.dor2500.jerusalemweather.data.model.HourlyForecastItem
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.domain.ClothingRuleEngine
import com.dor2500.jerusalemweather.ui.components.AnimatedClothingIcon
import com.dor2500.jerusalemweather.ui.components.AtmosphericShaderBackground
import com.dor2500.jerusalemweather.ui.components.rememberGyroParallax
import kotlin.math.roundToInt

/**
 * Edge-to-edge main weather screen featuring AGSL shader background, gyroscope parallax,
 * spring pull-to-refresh, SharedTransitionLayout clothing detail expansion, and offline fallback.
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
    val parallax by rememberGyroParallax()
    val weather = state.activeWeather
    val advice = state.activeAdvice
    val pullState = rememberPullToRefreshState()

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphericShaderBackground(
            condition = weather.condition,
            isDay = weather.isDay,
            parallax = parallax,
            modifier = Modifier.fillMaxSize()
        )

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
                        fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                            fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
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
                                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                            ) {
                                TopLocationBar(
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

                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 8.dp,
                                        bottom = navPadding.calculateBottomPadding() + 24.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                            parallaxX = parallax.x,
                                            parallaxY = parallax.y
                                        )
                                    }

                                    item {
                                        val isCurrentPage = page == pagerState.currentPage
                                        with(this@SharedTransitionLayout) {
                                            ClothingAdviceCard(
                                                advice = pageAdvice,
                                                sourceNote = pageWeather.sourceClothingNote,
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

                                    if (pageWeather.hourly.isNotEmpty()) {
                                        item {
                                            HourlyForecastStrip(hourly = pageWeather.hourly)
                                        }
                                    }

                                    if (pageWeather.daily.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = "הימים הקרובים",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                            )
                                        }
                                        items(pageWeather.daily) { day ->
                                            DailyForecastRow(day = day)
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

@Composable
private fun TopLocationBar(
    selected: LocationId,
    jerusalemTemp: Double,
    tekoaTemp: Double,
    hasUpdateAvailable: Boolean,
    onSelect: (LocationId) -> Unit,
    onUpdateClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            color = Color(0x550F172A),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                LocationPill(
                    title = "ירושלים ${jerusalemTemp.roundToInt()}°",
                    isSelected = selected == LocationId.JERUSALEM,
                    onClick = { onSelect(LocationId.JERUSALEM) }
                )
                Spacer(Modifier.width(4.dp))
                LocationPill(
                    title = "תקוע ${tekoaTemp.roundToInt()}°",
                    isSelected = selected == LocationId.TEKOA,
                    onClick = { onSelect(LocationId.TEKOA) }
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                IconButton(
                    onClick = onUpdateClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x550F172A))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "עדכונים מ-GitHub Releases",
                        tint = if (hasUpdateAvailable) Color(0xFFFBBF24) else Color.White
                    )
                }
                if (hasUpdateAvailable) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFBBF24))
                    )
                }
            }

            IconButton(
                onClick = onRefreshClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x550F172A))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "רענון",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun LocationPill(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pillScale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) Color(0xFF38BDF8) else Color.Transparent,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Text(
            text = title,
            color = if (isSelected) Color(0xFF082F49) else Color.White.copy(alpha = 0.85f),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun OfflineBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        color = Color(0xAA451A03),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message,
                    color = Color(0xFFFEF3C7),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onRetry,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFFBBF24),
                    contentColor = Color(0xFF451A03)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("נסה שוב", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HeroTemperatureCard(
    weather: LocationWeather,
    parallaxX: Float,
    parallaxY: Float
) {
    Surface(
        color = Color(0x440F172A),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = parallaxX * 10f
                translationY = parallaxY * 8f
            }
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = weather.location.hebrewName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${weather.location.subtitle} • ${weather.location.elevationMeters} מ׳",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                Text(
                    text = weather.observedAtLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF7DD3FC)
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${weather.temperatureC.roundToInt()}°",
                    style = TextStyle(
                        fontSize = 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White
                )
                Column(modifier = Modifier.padding(bottom = 10.dp)) {
                    Text(
                        text = weather.conditionHebrew,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFE0F2FE),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "מרגיש כמו ${weather.feelsLikeC.roundToInt()}°",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip(Icons.Rounded.Air, "רוח", "${weather.windSpeedKmh} קמ״ש")
                MetricChip(Icons.Rounded.Umbrella, "גשם", "${weather.rainChancePercent}%")
                MetricChip(Icons.Rounded.WaterDrop, "לחות", "${weather.humidityPercent}%")
            }
        }
    }
}

@Composable
private fun MetricChip(icon: ImageVector, label: String, value: String) {
    Surface(
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
                Text(value, style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ClothingAdviceCard(
    advice: ClothingAdvice,
    sourceNote: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0x660C4A6E),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "מה ללבוש עכשיו?",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF7DD3FC),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "לחצו לפירוט השכבות ←",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = advice.headline,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = advice.subtext,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.88f)
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                advice.layers.take(4).forEach { layer ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    ) {
                        AnimatedClothingIcon(type = layer.icon, size = 40.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = layer.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (sourceNote != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "המלצת ירושמיים: $sourceNote",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFDE68A)
                )
            }
        }
    }
}

@Composable
private fun ExpandedClothingDetailScreen(
    weather: LocationWeather,
    advice: ClothingAdvice,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xCC0F172A),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "חזרה",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "פירוט לבוש — ${weather.location.hebrewName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${weather.temperatureC.roundToInt()}° (מרגיש ${weather.feelsLikeC.roundToInt()}°)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF7DD3FC)
                        )
                    }
                }
            }

            item {
                Text(
                    text = advice.headline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = advice.subtext,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            items(advice.layers) { layer ->
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedClothingIcon(type = layer.icon, size = 48.dp)
                        Text(
                            text = layer.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }

            listOfNotNull(advice.rainNote, advice.windNote, advice.eveningNote).forEach { note ->
                item {
                    Surface(
                        color = Color(0x33FBBF24),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = Color(0xFFFBBF24))
                            Text(note, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFFEF3C7))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyForecastStrip(hourly: List<HourlyForecastItem>) {
    Surface(
        color = Color(0x440F172A),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "תחזית לפי שעות",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(hourly) { item ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(item.hourLabel, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${item.tempC.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${item.rainChancePercent}% גשם",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF7DD3FC)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastRow(day: DailyForecastItem) {
    Surface(
        color = Color(0x440F172A),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${day.dayLabel} (${day.dateLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = day.summaryHebrew,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${day.minTempC.roundToInt()}° / ${day.maxTempC.roundToInt()}°",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (day.rainChancePercent > 0) {
                    Text(
                        text = "${day.rainChancePercent}% משקעים",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF7DD3FC)
                    )
                }
            }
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
        containerColor = Color(0xFF0F172A),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8)
                )
                Text(
                    text = "עדכוני אפליקציה (GitHub Releases)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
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
                                color = Color(0xFF38BDF8),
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
                                tint = Color(0xFF4ADE80)
                            )
                            Text("מותקנת אצלך הגרסה העדכנית ביותר (v${updateState.currentVersion}).")
                        }
                    }

                    is UpdateCheckState.Available -> {
                        Text(
                            text = "נמצאה גרסה חדשה: ${updateState.release.tagName} (מותקנת: v${updateState.currentVersion})",
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF7DD3FC)
                        )
                        if (updateState.release.notes.isNotBlank()) {
                            Surface(
                                color = Color(0xFF1E293B),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = updateState.release.notes,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFCBD5E1),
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
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF38BDF8),
                            trackColor = Color(0xFF1E293B)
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
                            color = Color(0xFFFBBF24)
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is UpdateCheckState.Available -> {
                    FilledTonalButton(
                        onClick = onDownloadAndInstall,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF38BDF8),
                            contentColor = Color(0xFF082F49)
                        )
                    ) {
                        Text(
                            text = if (updateState.release.apkAsset != null) "הורד והתקן" else "פתח ב-GitHub",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is UpdateCheckState.ReadyToInstall -> {
                    FilledTonalButton(
                        onClick = onDownloadAndInstall,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF4ADE80),
                            contentColor = Color(0xFF052E16)
                        )
                    ) {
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
                    Text("Releases", color = Color(0xFF7DD3FC))
                }
                TextButton(onClick = onDismiss) {
                    Text("סגור", color = Color.White.copy(alpha = 0.75f))
                }
            }
        }
    )
}
