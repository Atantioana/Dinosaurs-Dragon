package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.apexPrefs: DataStore<Preferences> by preferencesDataStore(name = "apex_realm_prefs")

data class PlayerPrefs(
    val soundEnabled: Boolean = true,
    val bestScore: Int = 0,
    val totalHunts: Int = 0,
    val defeatedBossIds: Set<String> = emptySet(),
    val selectedVariantId: String = "dragon_cinder",
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val BEST_SCORE = intPreferencesKey("best_score")
        val TOTAL_HUNTS = intPreferencesKey("total_hunts")
        val DEFEATED_BOSSES = stringSetPreferencesKey("defeated_bosses")
        val SELECTED_VARIANT = stringPreferencesKey("selected_variant")
    }

    val prefs: Flow<PlayerPrefs> = context.apexPrefs.data.map { data ->
        PlayerPrefs(
            soundEnabled = data[Keys.SOUND_ENABLED] ?: true,
            bestScore = data[Keys.BEST_SCORE] ?: 0,
            totalHunts = data[Keys.TOTAL_HUNTS] ?: 0,
            defeatedBossIds = data[Keys.DEFEATED_BOSSES] ?: emptySet(),
            selectedVariantId = data[Keys.SELECTED_VARIANT] ?: "dragon_cinder",
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.apexPrefs.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setSelectedVariant(variantId: String) {
        context.apexPrefs.edit { it[Keys.SELECTED_VARIANT] = variantId }
    }

    suspend fun recordHuntStats(score: Int, newBossIds: Set<String>, incrementHunt: Boolean) {
        context.apexPrefs.edit { data ->
            val currentBest = data[Keys.BEST_SCORE] ?: 0
            if (score > currentBest) {
                data[Keys.BEST_SCORE] = score
            }
            if (incrementHunt) {
                data[Keys.TOTAL_HUNTS] = (data[Keys.TOTAL_HUNTS] ?: 0) + 1
            }
            if (newBossIds.isNotEmpty()) {
                val existing = data[Keys.DEFEATED_BOSSES] ?: emptySet()
                data[Keys.DEFEATED_BOSSES] = existing + newBossIds
            }
        }
    }
}
