package cz.vistio.storage

import android.content.Context
import cz.vistio.domain.pushHistory

/** Oblíbené, historie a jméno pro TV program. Vše zůstává jen v zařízení. */
class UserStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("vistio", Context.MODE_PRIVATE)

    fun favorites(): List<String> = list(FAVORITES)

    fun toggleFavorite(id: String): Boolean {
        val current = favorites()
        val added = id !in current
        save(FAVORITES, if (added) current + id else current - id)
        return added
    }

    fun history(): List<String> = list(HISTORY)

    fun addHistory(id: String) = save(HISTORY, pushHistory(history(), id))

    fun clearHistory() = save(HISTORY, emptyList())

    var guideUser: String
        get() = prefs.getString(GUIDE_USER, "").orEmpty()
        set(value) {
            prefs.edit().putString(GUIDE_USER, value).apply()
        }

    /** Co udělat s oknem o cookies: "reject", "accept" nebo "ask". */
    var cookieMode: String
        get() = prefs.getString(COOKIES, "reject") ?: "reject"
        set(value) {
            prefs.edit().putString(COOKIES, value).apply()
        }

    private fun list(key: String): List<String> =
        prefs.getString(key, "").orEmpty().split(',').filter { it.isNotEmpty() }

    private fun save(key: String, values: List<String>) {
        prefs.edit().putString(key, values.joinToString(",")).apply()
    }

    private companion object {
        const val FAVORITES = "favorites"
        const val HISTORY = "history"
        const val GUIDE_USER = "guideUser"
        const val COOKIES = "cookies"
    }
}
