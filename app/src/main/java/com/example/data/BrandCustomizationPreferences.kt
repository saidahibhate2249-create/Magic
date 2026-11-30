package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BrandCustomization
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.brandCustomizationDataStore by preferencesDataStore(name = "magic_brew_brand_customization")

class BrandCustomizationPreferences(private val context: Context) {
    private val cafeNameKey = stringPreferencesKey("custom_cafe_name")
    private val taglineKey = stringPreferencesKey("custom_tagline")
    private val addressKey = stringPreferencesKey("custom_address")
    private val contactPhoneKey = stringPreferencesKey("custom_contact_phone")
    private val instagramHandleKey = stringPreferencesKey("custom_instagram_handle")
    private val websiteUrlKey = stringPreferencesKey("custom_website_url")
    private val colorThemeIdKey = stringPreferencesKey("custom_color_theme_id")
    private val defaultOfferTextKey = stringPreferencesKey("custom_default_offer_text")
    private val defaultFooterCtaKey = stringPreferencesKey("custom_default_footer_cta")
    private val showLogoOnPostersKey = booleanPreferencesKey("custom_show_logo_on_posters")

    val customization: Flow<BrandCustomization> = context.brandCustomizationDataStore.data.map { prefs ->
        BrandCustomization(
            cafeName = prefs[cafeNameKey] ?: "Magic Brew Cafe & More",
            tagline = prefs[taglineKey] ?: "Brewed with magic",
            address = prefs[addressKey] ?: "Main Road, Near College Corner",
            contactPhone = prefs[contactPhoneKey] ?: "+91 98765 43210",
            instagramHandle = prefs[instagramHandleKey] ?: "@magicbrewcafe",
            websiteUrl = prefs[websiteUrlKey] ?: "https://magicbrew.vercel.app",
            colorThemeId = prefs[colorThemeIdKey] ?: "gold_espresso",
            defaultOfferText = prefs[defaultOfferTextKey] ?: "SPECIAL DEAL",
            defaultFooterCta = prefs[defaultFooterCtaKey] ?: "Visit Magic Brew Cafe & More",
            showLogoOnPosters = prefs[showLogoOnPostersKey] ?: true
        )
    }

    suspend fun saveCustomization(item: BrandCustomization) {
        context.brandCustomizationDataStore.edit { prefs ->
            prefs[cafeNameKey] = item.cafeName
            prefs[taglineKey] = item.tagline
            prefs[addressKey] = item.address
            prefs[contactPhoneKey] = item.contactPhone
            prefs[instagramHandleKey] = item.instagramHandle
            prefs[websiteUrlKey] = item.websiteUrl
            prefs[colorThemeIdKey] = item.colorThemeId
            prefs[defaultOfferTextKey] = item.defaultOfferText
            prefs[defaultFooterCtaKey] = item.defaultFooterCta
            prefs[showLogoOnPostersKey] = item.showLogoOnPosters
        }
    }

    suspend fun resetToDefaults() {
        context.brandCustomizationDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
