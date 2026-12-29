package com.huanchengfly.tieba.post.ui.page.settings.sync

internal object WebDavScope {
    const val LOCAL = "local"

    fun isAccount(owner: String): Boolean = owner.length in 1..24 && owner.all { it in '0'..'9' }

    fun isValid(owner: String): Boolean = owner == LOCAL || isAccount(owner)

    fun canAccessSettings(owner: String, currentUid: String?): Boolean =
        owner == LOCAL || (isAccount(owner) && owner == currentUid)

    fun requireSettingsOwner(owner: String, currentUid: String?) {
        if (!canAccessSettings(owner, currentUid)) throw WebDavException(WebDavError.ACCOUNT_CHANGED)
    }
}
