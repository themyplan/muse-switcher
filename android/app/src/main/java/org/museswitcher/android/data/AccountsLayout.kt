package org.museswitcher.android.data

import kotlin.math.floor
import kotlin.math.max

/**
 * Accounts-home layout density.
 *
 * Behaviour adapted (idea only, no code copied) from ServerBox's
 * ServerListDensity (lollipopkit/ServerBox, AGPL): four modes
 * auto/cards/rows/grid, where auto simulates placement and picks cards
 * when at least 90% of items fit completely in the viewport, otherwise
 * rows when they fit, otherwise grid. Large text (fontScale > 1.25)
 * rules grid out, mirroring ServerBox.
 */
enum class AccountsLayout { AUTO, CARDS, ROWS, GRID;

    companion object {
        fun fromSetting(value: String?): AccountsLayout = when (value?.lowercase()) {
            "cards" -> CARDS
            "rows" -> ROWS
            "grid" -> GRID
            else -> AUTO
        }
    }

    fun settingValue(): String = name.lowercase()

    /**
     * What this mode actually draws for [count] accounts in a viewport of
     * [widthDp] x [heightDp] (the list area, summary already excluded).
     */
    fun resolve(count: Int, widthDp: Float, heightDp: Float, fontScale: Float = 1f): AccountsLayout {
        val allowGrid = fontScale <= 1.25f
        if (this == GRID && !allowGrid) return ROWS
        if (this != AUTO) return this
        if (count <= 1) return CARDS

        val columns = columnsFor(widthDp)
        val cardH = CARD_HEIGHT_DP * (1f + max(0f, fontScale - 1f) * 0.35f)
        val visibleCards = visibleCount(count, columns, cardH, heightDp)
        if (fitsRatio(visibleCards, count)) return CARDS

        val visibleRows = visibleCount(count, 1, ROW_HEIGHT_DP, heightDp)
        if (visibleRows > visibleCards && fitsRatio(visibleRows, count)) return ROWS

        if (!allowGrid) {
            return if (visibleCards >= visibleRows) CARDS else ROWS
        }
        return GRID
    }

    companion object Sizes {
        const val CARD_HEIGHT_DP = 132f
        const val ROW_HEIGHT_DP = 56f
        const val SPACING_DP = 10f
        const val CARD_MIN_WIDTH_DP = 320f

        fun columnsFor(widthDp: Float): Int {
            if (widthDp <= 0f) return 1
            return floor((widthDp + SPACING_DP) / (CARD_MIN_WIDTH_DP + SPACING_DP))
                .toInt().coerceIn(1, 4)
        }

        fun gridColumnsFor(widthDp: Float): Int = when {
            widthDp < 600f -> 2
            widthDp < 900f -> 3
            else -> 4
        }

        private fun fitsRatio(visible: Int, total: Int): Boolean =
            total <= 1 || visible * 10 >= total * 9

        /** Items completely inside [heightDp], masonry-style shortest column. */
        private fun visibleCount(count: Int, columns: Int, itemH: Float, heightDp: Float): Int {
            if (count <= 0 || heightDp <= 0f) return 0
            val cols = FloatArray(columns)
            var visible = 0
            repeat(count) {
                var shortest = 0
                for (i in 1 until columns) {
                    if (cols[i] < cols[shortest] - 0.5f) shortest = i
                }
                val top = cols[shortest] + if (cols[shortest] > 0f) SPACING_DP else 0f
                val bottom = top + itemH
                cols[shortest] = bottom
                if (bottom <= heightDp + 0.5f) visible++
            }
            return visible
        }
    }
}
