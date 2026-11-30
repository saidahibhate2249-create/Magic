package com.example.data

data class DailyReachMetric(
    val dayLabel: String,
    val reach: Int,
    val engagement: Int,
    val redemptions: Int
)

data class CategoryPerformance(
    val categoryName: String,
    val sharePercent: Float,
    val promoConversionLabel: String
)

object SampleAnalyticsData {
    val weeklyMetrics = listOf(
        DailyReachMetric("Mon", 1240, 148, 19),
        DailyReachMetric("Tue", 1680, 215, 28),
        DailyReachMetric("Wed", 2150, 290, 42),
        DailyReachMetric("Thu", 1890, 240, 31),
        DailyReachMetric("Fri", 2840, 410, 64),
        DailyReachMetric("Sat", 3620, 540, 89),
        DailyReachMetric("Sun", 3190, 475, 76)
    )

    val topCategories = listOf(
        CategoryPerformance("Coffee & Espresso", 0.34f, "4.8% CTR"),
        CategoryPerformance("Burgers & Fries", 0.26f, "4.2% CTR"),
        CategoryPerformance("Mojito & Coolers", 0.21f, "3.9% CTR"),
        CategoryPerformance("Desserts & Ice Cream", 0.19f, "5.1% CTR")
    )

    val totalReachLabel = "16.6K"
    val avgEngagementLabel = "14.1%"
    val offerRedemptionsLabel = "349"
    val bestPostingWindow = "6:00 PM – 8:30 PM"
}
