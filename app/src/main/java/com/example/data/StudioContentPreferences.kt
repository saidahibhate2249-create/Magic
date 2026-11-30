package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioContentDataStore by preferencesDataStore(name = "magic_brew_studio_content")

data class SavedStudioContent(
    val toolId: String = "social_post",
    val productName: String = "",
    val price: String = "",
    val offer: String = "",
    val editableTitle: String = "",
    val editableOutput: String = ""
)

class StudioContentPreferences(private val context: Context) {
    private val toolIdKey = stringPreferencesKey("saved_tool_id")
    private val productNameKey = stringPreferencesKey("saved_product_name")
    private val priceKey = stringPreferencesKey("saved_price")
    private val offerKey = stringPreferencesKey("saved_offer")
    private val titleKey = stringPreferencesKey("saved_title")
    private val outputKey = stringPreferencesKey("saved_output")

    val savedContent: Flow<SavedStudioContent> = context.studioContentDataStore.data.map { prefs ->
        SavedStudioContent(
            toolId = prefs[toolIdKey] ?: "social_post",
            productName = prefs[productNameKey] ?: "",
            price = prefs[priceKey] ?: "",
            offer = prefs[offerKey] ?: "",
            editableTitle = prefs[titleKey] ?: "",
            editableOutput = prefs[outputKey] ?: ""
        )
    }

    suspend fun saveContent(
        toolId: String,
        productName: String,
        price: String,
        offer: String,
        editableTitle: String,
        editableOutput: String
    ) {
        context.studioContentDataStore.edit { prefs ->
            prefs[toolIdKey] = toolId
            prefs[productNameKey] = productName
            prefs[priceKey] = price
            prefs[offerKey] = offer
            prefs[titleKey] = editableTitle
            prefs[outputKey] = editableOutput
        }
    }
}
