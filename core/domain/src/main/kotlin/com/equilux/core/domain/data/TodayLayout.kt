package com.equilux.core.domain.data

import kotlinx.coroutines.flow.Flow

object TodayCards {
    const val STEPS = "steps"
    const val STATS = "stats"
    const val WEEK = "week"
    const val PLAN = "plan"
    const val INSIGHT = "insight"

    val defaultOrder: List<String> = listOf(STEPS, STATS, WEEK, PLAN, INSIGHT)
    val all: Set<String> = defaultOrder.toSet()
}

data class TodayLayout(
    val order: List<String> = TodayCards.defaultOrder,
    val hidden: Set<String> = emptySet(),
) {
    fun visibleOrder(): List<String> = order.filter { it in TodayCards.all && it !in hidden }

    fun move(
        cardId: String,
        delta: Int,
    ): TodayLayout {
        val current = order.toMutableList()
        val index = current.indexOf(cardId)
        val target = index + delta
        if (index < 0 || target !in current.indices) return this
        val item = current.removeAt(index)
        current.add(target, item)
        return copy(order = current)
    }

    fun toggleHidden(cardId: String): TodayLayout {
        val nextHidden = when {
            cardId !in TodayCards.all -> hidden
            cardId in hidden -> hidden - cardId
            visibleOrder().size <= 1 -> hidden
            else -> hidden + cardId
        }
        return if (nextHidden == hidden) this else copy(hidden = nextHidden)
    }

    companion object {
        fun sanitize(
            order: List<String>,
            hidden: Set<String>,
        ): TodayLayout {
            val cleanOrder = order.filter { it in TodayCards.all }.distinct()
            val missing = TodayCards.defaultOrder.filterNot { it in cleanOrder }
            val fullOrder = cleanOrder + missing
            val cleanHidden = hidden.filter { it in TodayCards.all }.toSet()
            return TodayLayout(order = fullOrder, hidden = cleanHidden)
        }
    }
}

interface TodayLayoutRepository {
    val layout: Flow<TodayLayout>

    suspend fun update(layout: TodayLayout)
}
