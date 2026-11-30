package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.menuSyncDataStore by preferencesDataStore(name = "magic_brew_menu_sync")

data class MenuSyncConfig(
    val baseUrl: String = AdminMenuSyncClient.DEFAULT_BASE_URL,
    val autoSyncEnabled: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val lastSyncItemCount: Int = 0,
    val lastSyncMessage: String = ""
)

class MenuSyncPreferences(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("admin_sync_base_url")
    private val autoSyncKey = booleanPreferencesKey("admin_auto_sync_enabled")
    private val lastSyncedAtKey = longPreferencesKey("admin_last_synced_at")
    private val lastSyncCountKey = longPreferencesKey("admin_last_sync_count")
    private val lastSyncMsgKey = stringPreferencesKey("admin_last_sync_msg")

    val config: Flow<MenuSyncConfig> = context.menuSyncDataStore.data.map { prefs ->
        MenuSyncConfig(
            baseUrl = prefs[baseUrlKey]?.takeIf { it.isNotBlank() } ?: AdminMenuSyncClient.DEFAULT_BASE_URL,
            autoSyncEnabled = prefs[autoSyncKey] ?: true,
            lastSyncedAt = prefs[lastSyncedAtKey] ?: 0L,
            lastSyncItemCount = (prefs[lastSyncCountKey] ?: 0L).toInt(),
            lastSyncMessage = prefs[lastSyncMsgKey] ?: ""
        )
    }

    suspend fun setBaseUrl(url: String) {
        val normalized = AdminMenuSyncClient.sanitizePublicHttpsUrl(url)
            ?: AdminMenuSyncClient.DEFAULT_BASE_URL
        context.menuSyncDataStore.edit { prefs ->
            prefs[baseUrlKey] = normalized
        }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.menuSyncDataStore.edit { prefs ->
            prefs[autoSyncKey] = enabled
        }
    }

    suspend fun recordSyncSuccess(itemCount: Int, message: String) {
        context.menuSyncDataStore.edit { prefs ->
            prefs[lastSyncedAtKey] = System.currentTimeMillis()
            prefs[lastSyncCountKey] = itemCount.toLong()
            prefs[lastSyncMsgKey] = message
        }
    }

    suspend fun recordSyncDiagnostic(message: String) {
        context.menuSyncDataStore.edit { prefs ->
            prefs[lastSyncMsgKey] = message
        }
    }
}
