package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.style.TextOverflow
import com.example.ai.AnalyticsAiInsight
import com.example.data.SampleAnalyticsData
import com.example.meta.MetaConnectionState
import com.example.meta.MetaLiveInsights
import com.example.model.AppLanguage
import com.example.model.LocalizedStrings
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.viewmodel.AiTaskState

private enum class AnalyticsMetricFilter(val label: String) {
    REACH("Reach"),
    ENGAGEMENT("Engagement"),
    REDEMPTIONS("Redemptions")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    language: AppLanguage,
    aiInsightState: AiTaskState<AnalyticsAiInsight>,
    metaState: MetaConnectionState,
    metaInsightsState: AiTaskState<MetaLiveInsights>,
    isMetaEnabled: Boolean = false,
    onGenerateInsight: () -> Unit,
    onRefreshMetaInsights: () -> Unit,
    onOpenMetaAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = LocalizedStrings.forLanguage(language)
    var selectedFilter by remember { mutableStateOf(AnalyticsMetricFilter.REACH) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = copy.analyticsHeader,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMetaEnabled && metaState.isConnected) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isMetaEnabled && metaState.isConnected) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isMetaEnabled && metaState.isConnected) Icons.Rounded.VerifiedUser else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (isMetaEnabled && metaState.isConnected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .align(Alignment.CenterVertically)
                            )
                            Text(
                                text = if (isMetaEnabled && metaState.isConnected) copy.analyticsLiveBadge else copy.analyticsSampleBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isMetaEnabled && metaState.isConnected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .align(Alignment.CenterVertically)
                            )
                            if (isMetaEnabled) {
                                OutlinedButton(
                                    onClick = if (metaState.isConnected) onRefreshMetaInsights else onOpenMetaAccount,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .align(Alignment.CenterVertically)
                                        .testTag("analytics_meta_action_button")
                                ) {
                                    if (metaState.isConnected) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Sync", maxLines = 1)
                                    } else {
                                        Text(copy.metaConnectBtn, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Meta Page & Instagram Business Insights (when enabled and connected)
            if (isMetaEnabled && metaState.isConnected) {
                when (metaInsightsState) {
                    is AiTaskState.Loading -> item {
                        AiLoadingCard(message = "Loading live Meta Page & Instagram stats...")
                    }
                    is AiTaskState.Error -> item {
                        AiErrorCard(
                            errorMessage = metaInsightsState.message,
                            retryLabel = copy.retryAction,
                            onRetry = onRefreshMetaInsights
                        )
                    }
                    is AiTaskState.Success -> {
                        val live = metaInsightsState.data
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("analytics_live_meta_card"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "${live.pageName}${live.igUsername?.let { " • @$it" } ?: ""}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AnalyticsKpiCard(
                                            title = "FB Followers",
                                            value = "${live.pageFollowers}",
                                            delta = "${live.pageFans} page likes",
                                            modifier = Modifier.weight(1f)
                                        )
                                        AnalyticsKpiCard(
                                            title = "IG Followers",
                                            value = "${live.igFollowers}",
                                            delta = "${live.igMediaCount} posts",
                                            modifier = Modifier.weight(1f)
                                        )
                                        AnalyticsKpiCard(
                                            title = "IG Reach",
                                            value = live.igReachRecent?.toString() ?: "—",
                                            delta = "Recent period",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (live.recentMedia.isNotEmpty()) {
                                        Text(
                                            text = "Recent Instagram Posts",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        live.recentMedia.take(4).forEach { media ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = media.caption.ifBlank { "${media.mediaType} post" },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = "♥ ${media.likeCount}  💬 ${media.commentsCount}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    AiTaskState.Idle -> Unit
                }
            }

            // KPI Summary Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsKpiCard(
                        title = "Weekly Reach",
                        value = SampleAnalyticsData.totalReachLabel,
                        delta = "+18% vs last wk",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsKpiCard(
                        title = "Engagement",
                        value = SampleAnalyticsData.avgEngagementLabel,
                        delta = "+2.4% avg",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsKpiCard(
                        title = "Redemptions",
                        value = SampleAnalyticsData.offerRedemptionsLabel,
                        delta = "In-cafe offers",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Weekly Bar Chart Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Weekly Performance Trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsMetricFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = filter == selectedFilter,
                                    onClick = { selectedFilter = filter },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("analytics_filter_${filter.name.lowercase()}"),
                                    label = { Text(filter.label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        val values = SampleAnalyticsData.weeklyMetrics.map { m ->
                            when (selectedFilter) {
                                AnalyticsMetricFilter.REACH -> m.reach.toFloat()
                                AnalyticsMetricFilter.ENGAGEMENT -> m.engagement.toFloat()
                                AnalyticsMetricFilter.REDEMPTIONS -> m.redemptions.toFloat()
                            }
                        }
                        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
                        val goldColor = MaterialTheme.colorScheme.primary
                        val caramelColor = MaterialTheme.colorScheme.secondary
                        val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            val barCount = values.size
                            val slotWidth = size.width / barCount
                            val barWidth = slotWidth * 0.48f
                            values.forEachIndexed { idx, value ->
                                val barHeight = (value / maxVal) * (size.height - 14.dp.toPx())
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(goldColor, caramelColor)),
                                    topLeft = Offset(x, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            SampleAnalyticsData.weeklyMetrics.forEach { metric ->
                                Text(
                                    text = metric.dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Top Categories + Best Posting Window
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Top Cafe Categories (Sample)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SampleAnalyticsData.topCategories.forEach { cat ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cat.categoryName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${(cat.sharePercent * 100).toInt()}% • ${cat.promoConversionLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { cat.sharePercent },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Peak Engagement Window: ${SampleAnalyticsData.bestPostingWindow}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // AI Analytics Coach
            item {
                Button(
                    onClick = onGenerateInsight,
                    enabled = aiInsightState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("analytics_ai_insight_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (aiInsightState is AiTaskState.Loading) copy.generatingAi else copy.analyticsAiInsightBtn,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (aiInsightState) {
                is AiTaskState.Loading -> item { AiLoadingCard(message = copy.generatingAi) }
                is AiTaskState.Error -> item {
                    AiErrorCard(
                        errorMessage = aiInsightState.message,
                        retryLabel = copy.retryAction,
                        onRetry = onGenerateInsight
                    )
                }
                is AiTaskState.Success -> item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("analytics_ai_insight_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Gemini Cafe Growth Coach",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = aiInsightState.data.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Top Opportunity: ${aiInsightState.data.topOpportunity}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Next Action: ${aiInsightState.data.nextAction}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
                AiTaskState.Idle -> Unit
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    delta: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = delta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
