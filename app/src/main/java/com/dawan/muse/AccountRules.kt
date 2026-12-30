package com.dawan.muse

import java.util.UUID

internal data class MuseAccount(
    val id: String,
    val name: String,
    val profileName: String,
    val selected: Boolean
)

internal object AccountRules {
    const val MAX_GRID_ACCOUNTS = 4
    const val MAX_ACCOUNTS = 20

    fun defaultAccounts(): List<MuseAccount> =
        (1..4).map { index ->
            MuseAccount(
                id = UUID.randomUUID().toString(),
                name = "Muse Account " + index.toString().padStart(2, '0'),
                profileName = newProfileName(),
                selected = index <= 2
            )
        }

    fun addAccount(accounts: List<MuseAccount>, rawName: String): List<MuseAccount>? {
        val name = rawName.trim()
        if (name.isEmpty() || accounts.size >= MAX_ACCOUNTS) return null

        val newAccount = MuseAccount(
            id = UUID.randomUUID().toString(),
            name = name.take(36),
            profileName = newProfileName(),
            selected = accounts.count { it.selected } < MAX_GRID_ACCOUNTS
        )
        return accounts + newAccount
    }

    fun toggleGridSelection(accounts: List<MuseAccount>, accountId: String): List<MuseAccount>? {
        val target = accounts.firstOrNull { it.id == accountId } ?: return accounts
        if (target.selected) {
            return accounts.map { if (it.id == accountId) it.copy(selected = false) else it }
        }
        if (accounts.count { it.selected } >= MAX_GRID_ACCOUNTS) return null
        return accounts.map { if (it.id == accountId) it.copy(selected = true) else it }
    }

    fun removeAccount(accounts: List<MuseAccount>, accountId: String): List<MuseAccount> =
        accounts.filterNot { it.id == accountId }

    private fun newProfileName(): String =
        "muse_" + UUID.randomUUID().toString().replace("-", "")
}
