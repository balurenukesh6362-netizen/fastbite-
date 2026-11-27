package com.example.data.ai

import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderEntity

data class AiRecommendation(
    val id: String,
    val badge: String,
    val title: String,
    val reason: String,
    val dish: MenuItemEntity
)

data class AiRecommendationBundle(
    val isPlaceholderMode: Boolean,
    val noticeText: String,
    val recommendations: List<AiRecommendation>
)

interface AiRepository {
    suspend fun getRecommendations(
        menu: List<MenuItemEntity>,
        pastOrders: List<OrderEntity>
    ): AiRecommendationBundle
}

/**
 * Sample / local heuristic recommendation implementation used when Firebase AI Logic is not enabled.
 */
class PlaceholderAiRepository : AiRepository {
    override suspend fun getRecommendations(
        menu: List<MenuItemEntity>,
        pastOrders: List<OrderEntity>
    ): AiRecommendationBundle {
        val availableMenu = menu.filter { it.isAvailable }
        val picks = mutableListOf<AiRecommendation>()

        // 1. Past favorite ("Order Again")
        val frequentDishId = pastOrders
            .groupingBy { it.primaryDishId }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val pastFavorite = availableMenu.firstOrNull { it.id == frequentDishId }
        if (pastFavorite != null) {
            picks += AiRecommendation(
                id = "fav_${pastFavorite.id}",
                badge = "Your Favorite",
                title = pastFavorite.name,
                reason = "Ordered frequently — quick 1-tap reorder.",
                dish = pastFavorite
            )
        }

        // 2. Top trending dish by rating
        val trending = availableMenu
            .filter { it.id != pastFavorite?.id }
            .maxByOrNull { it.avgRating * 10 + it.ratingCount }
        if (trending != null) {
            picks += AiRecommendation(
                id = "trend_${trending.id}",
                badge = "Trending Now",
                title = trending.name,
                reason = "Rated ${String.format("%.1f", trending.avgRating)}★ by ${trending.ratingCount}+ diners today.",
                dish = trending
            )
        }

        // 3. Best Combo Deal
        val combo = availableMenu
            .firstOrNull { it.isComboDeal && it.id != pastFavorite?.id && it.id != trending?.id }
        if (combo != null) {
            picks += AiRecommendation(
                id = "combo_${combo.id}",
                badge = "Combo Deal",
                title = combo.name,
                reason = "Ready in ${combo.prepTimeMinutes} mins • Great value meal.",
                dish = combo
            )
        }

        return AiRecommendationBundle(
            isPlaceholderMode = true,
            noticeText = "Sample recommendations shown. Enable Firebase AI Logic for personalized Gemini picks.",
            recommendations = picks
        )
    }
}
