// WitchMusic · Powered By The Covenant · GPL-3.0
package com.mochyy.mochymusic

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.link.tv.TvProfiles
import org.json.JSONArray

/**
 * Fast, local "recently heard" shelf, separate from play-time analytics.
 * Scoped to the active library. Holds only song IDs, not credentials or audio.
 */
internal object WitchRecents {
    const val LIMIT = 48
    const val LISTEN_MS = 3000L
    fun key(context: Context) = stringPreferencesKey("witch_recent_" + TvProfiles.databaseName(context))

    fun decode(value: String): List<String> = runCatching {
        val items = JSONArray(value)
        (0 until minOf(items.length(), LIMIT)).mapNotNull { i ->
            items.optString(i).takeIf { it.isNotBlank() }
        }.distinct()
    }.getOrDefault(emptyList())

    fun advance(value: String, id: String): String =
        JSONArray((listOf(id) + decode(value)).filter { it.isNotBlank() }.distinct().take(LIMIT)).toString()

    fun remove(value: String, id: String): String =
        JSONArray(decode(value).filterNot { it == id }).toString()
}
