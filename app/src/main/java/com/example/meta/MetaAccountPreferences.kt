package com.example.meta

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val TAG = "MetaAccountPrefs"

private val Context.metaDataStore: DataStore<Preferences> by preferencesDataStore(name = "magic_brew_meta_prefs")

class MetaAccountPreferences(private val context: Context) {

    private val encryptedConnectionKey = stringPreferencesKey("encrypted_meta_connection")
    private val pendingOAuthStateKey = stringPreferencesKey("pending_oauth_state")

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(MetaConnectionState::class.java)

    val connectionState: Flow<MetaConnectionState> = context.metaDataStore.data.map { prefs ->
        val encrypted = prefs[encryptedConnectionKey]
        if (encrypted.isNullOrBlank()) {
            MetaConnectionState()
        } else {
            val json = MetaTokenCipher.decrypt(encrypted)
            if (json.isNullOrBlank()) {
                MetaConnectionState()
            } else {
                runCatching { stateAdapter.fromJson(json) ?: MetaConnectionState() }
                    .getOrElse { err ->
                        Log.w(TAG, "Failed to parse decrypted Meta state", err)
                        MetaConnectionState()
                    }
            }
        }
    }

    suspend fun saveConnectionState(state: MetaConnectionState) {
        val json = stateAdapter.toJson(state)
        val encrypted = MetaTokenCipher.encrypt(json)
        context.metaDataStore.edit { prefs ->
            prefs[encryptedConnectionKey] = encrypted
        }
    }

    suspend fun updateSelectedPage(pageId: String) {
        val current = connectionState.first()
        if (current.isConnected) {
            saveConnectionState(current.copy(selectedPageId = pageId))
        }
    }

    suspend fun savePendingOAuthState(state: String) {
        context.metaDataStore.edit { prefs ->
            prefs[pendingOAuthStateKey] = state
        }
    }

    suspend fun consumePendingOAuthState(): String? {
        val prefs = context.metaDataStore.data.first()
        val state = prefs[pendingOAuthStateKey]
        context.metaDataStore.edit { editable ->
            editable.remove(pendingOAuthStateKey)
        }
        return state
    }

    suspend fun clearConnection() {
        context.metaDataStore.edit { prefs ->
            prefs.remove(encryptedConnectionKey)
            prefs.remove(pendingOAuthStateKey)
        }
    }
}
