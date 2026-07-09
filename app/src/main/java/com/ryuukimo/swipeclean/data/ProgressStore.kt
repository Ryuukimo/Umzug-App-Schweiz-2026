package com.ryuukimo.swipeclean.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "swipeclean_progress")

/**
 * Merkt sich dauerhaft, welche Medien bereits als "behalten" markiert wurden,
 * damit man beim nächsten App-Start dort weitermachen kann, wo man aufgehört hat.
 */
class ProgressStore(private val context: Context) {

    private val keptKey = stringSetPreferencesKey("kept_ids")

    val keptIds: Flow<Set<Long>> = context.dataStore.data.map { prefs ->
        prefs[keptKey]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }

    suspend fun addKept(id: Long) {
        context.dataStore.edit { prefs ->
            prefs[keptKey] = (prefs[keptKey] ?: emptySet()) + id.toString()
        }
    }

    suspend fun removeKept(id: Long) {
        context.dataStore.edit { prefs ->
            prefs[keptKey] = (prefs[keptKey] ?: emptySet()) - id.toString()
        }
    }

    suspend fun reset() {
        context.dataStore.edit { prefs -> prefs.remove(keptKey) }
    }
}
