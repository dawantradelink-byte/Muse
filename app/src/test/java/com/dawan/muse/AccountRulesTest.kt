package com.dawan.muse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRulesTest {
    private fun account(id: String, selected: Boolean = false) = MuseAccount(
        id = id,
        name = "Account " + id,
        profileName = "muse_" + id,
        selected = selected
    )

    @Test
    fun gridSelectionNeverExceedsFour() {
        val accounts = listOf(
            account("1", true),
            account("2", true),
            account("3", true),
            account("4", true),
            account("5", false)
        )

        assertNull(AccountRules.toggleGridSelection(accounts, "5"))
        assertEquals(4, accounts.count { it.selected })
    }

    @Test
    fun deselectingAnAccountFreesGridCapacity() {
        val accounts = listOf(
            account("1", true),
            account("2", true),
            account("3", true),
            account("4", true),
            account("5", false)
        )

        val afterDeselect = AccountRules.toggleGridSelection(accounts, "2")
        assertNotNull(afterDeselect)
        assertEquals(3, afterDeselect!!.count { it.selected })

        val afterSelect = AccountRules.toggleGridSelection(afterDeselect, "5")
        assertNotNull(afterSelect)
        assertEquals(4, afterSelect!!.count { it.selected })
        assertTrue(afterSelect.first { it.id == "5" }.selected)
    }

    @Test
    fun newAccountOnlyAutoSelectsWhenGridHasCapacity() {
        val accounts = listOf(
            account("1", true),
            account("2", true),
            account("3", false),
            account("4", false)
        )

        val updated = AccountRules.addAccount(accounts, "  New space  ")
        assertNotNull(updated)
        assertEquals("New space", updated!!.last().name)
        assertEquals(3, updated.count { it.selected })
    }

    @Test
    fun accountListHasHardLimit() {
        val accounts = (1..AccountRules.MAX_ACCOUNTS).map { account(it.toString()) }
        assertNull(AccountRules.addAccount(accounts, "Too many"))
    }

    @Test
    fun removingAnAccountDoesNotChangeOtherProfiles() {
        val accounts = listOf(account("1", true), account("2", true), account("3"))
        val updated = AccountRules.removeAccount(accounts, "2")
        assertEquals(listOf("1", "3"), updated.map { it.id })
        assertEquals("muse_1", updated.first().profileName)
    }
}
