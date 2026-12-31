package org.museswitcher.android

import org.junit.Assert.assertEquals
import org.junit.Test
import org.museswitcher.android.data.AccountsLayout

class AccountsLayoutTest {
    @Test fun autoFewAccountsCards() {
        // 4 accounts on a phone list area: cards fit (ServerBox screenshot case)
        assertEquals(
            AccountsLayout.CARDS,
            AccountsLayout.AUTO.resolve(count = 4, widthDp = 360f, heightDp = 560f),
        )
    }

    @Test fun autoManyAccountsRowsThenGrid() {
        // 9 accounts: cards no longer fit 90%, rows do
        assertEquals(
            AccountsLayout.ROWS,
            AccountsLayout.AUTO.resolve(count = 9, widthDp = 360f, heightDp = 560f),
        )
        // 40 accounts: neither fits, grid
        assertEquals(
            AccountsLayout.GRID,
            AccountsLayout.AUTO.resolve(count = 40, widthDp = 360f, heightDp = 560f),
        )
    }

    @Test fun autoSingleCard() {
        assertEquals(
            AccountsLayout.CARDS,
            AccountsLayout.AUTO.resolve(count = 1, widthDp = 360f, heightDp = 200f),
        )
    }

    @Test fun explicitModesRespected() {
        assertEquals(
            AccountsLayout.ROWS,
            AccountsLayout.ROWS.resolve(count = 2, widthDp = 360f, heightDp = 560f),
        )
        assertEquals(
            AccountsLayout.GRID,
            AccountsLayout.GRID.resolve(count = 2, widthDp = 360f, heightDp = 560f),
        )
    }

    @Test fun largeTextRulesOutGrid() {
        assertEquals(
            AccountsLayout.ROWS,
            AccountsLayout.GRID.resolve(count = 40, widthDp = 360f, heightDp = 560f, fontScale = 1.4f),
        )
    }

    @Test fun settingRoundTrip() {
        for (mode in AccountsLayout.values()) {
            assertEquals(mode, AccountsLayout.fromSetting(mode.settingValue()))
        }
        assertEquals(AccountsLayout.AUTO, AccountsLayout.fromSetting(null))
        assertEquals(AccountsLayout.AUTO, AccountsLayout.fromSetting("bogus"))
    }

    @Test fun gridColumns() {
        assertEquals(2, AccountsLayout.gridColumnsFor(360f))
        assertEquals(3, AccountsLayout.gridColumnsFor(700f))
        assertEquals(4, AccountsLayout.gridColumnsFor(1000f))
    }
}
