package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.BrandCustomizationPreferences
import com.example.meta.MetaConnectionState
import com.example.meta.MetaOAuthCallbackResult
import com.example.meta.MetaOAuthHelper
import com.example.meta.MetaPageAccount
import com.example.meta.MetaUserProfile
import com.example.model.AppLanguage
import com.example.model.BrandCustomization
import com.example.model.CafeCategory
import com.example.model.LocalizedStrings
import com.example.model.PosterTemplate
import com.example.util.PosterExporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Magic Brew AI Boss", appName)
    }

    @Test
    fun `all 12 cafe categories and 3 languages are configured`() {
        assertEquals(12, CafeCategory.entries.size)
        assertEquals(3, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val copy = LocalizedStrings.forLanguage(lang)
            assertTrue(copy.brandName.isNotBlank())
            assertTrue(copy.tagline.contains("Brewed with magic"))
        }
    }

    @Test
    fun `meta oauth callback parses fragment token and state`() {
        val uri = Uri.parse("magicbrew://meta-callback#access_token=EAATEST123&expires_in=5184000&state=csrf_abc")
        assertTrue(MetaOAuthHelper.isMetaCallbackUri(uri))
        val parsed = MetaOAuthHelper.parseCallbackUri(uri)
        assertTrue(parsed is MetaOAuthCallbackResult.Success)
        val success = parsed as MetaOAuthCallbackResult.Success
        assertEquals("EAATEST123", success.accessToken)
        assertEquals(5184000L, success.expiresInSeconds)
        assertEquals("csrf_abc", success.state)
    }

    @Test
    fun `meta oauth callback parses error query cleanly`() {
        val uri = Uri.parse("magicbrew://meta-callback?error=access_denied&error_description=User+cancelled")
        val parsed = MetaOAuthHelper.parseCallbackUri(uri)
        assertTrue(parsed is MetaOAuthCallbackResult.Error)
        assertEquals("User cancelled", (parsed as MetaOAuthCallbackResult.Error).message)
    }

    @Test
    fun `meta connection state selects matching page`() {
        val page1 = MetaPageAccount(id = "p1", name = "Magic Brew Cafe")
        val page2 = MetaPageAccount(id = "p2", name = "Magic Brew Roastery")
        val state = MetaConnectionState(
            userToken = "tok",
            userProfile = MetaUserProfile(id = "u1", name = "Owner"),
            pages = listOf(page1, page2),
            selectedPageId = "p2"
        )
        assertTrue(state.isConnected)
        assertEquals("p2", state.selectedPage?.id)
    }

    @Test
    fun `brand customization preferences save and reset cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = BrandCustomizationPreferences(context)
        val custom = BrandCustomization(
            cafeName = "Magic Brew Roasters",
            tagline = "Pure Craft",
            address = "MG Road, Pune",
            contactPhone = "+91 90000 11111",
            instagramHandle = "@magicbrew.pune",
            colorThemeId = "warm_caramel",
            defaultOfferText = "BUY 1 GET 1",
            defaultFooterCta = "Order Now",
            showLogoOnPosters = false
        )
        prefs.saveCustomization(custom)
        val loaded = prefs.customization.first()
        assertEquals("Magic Brew Roasters", loaded.cafeName)
        assertEquals("warm_caramel", loaded.colorThemeId)
        assertEquals(false, loaded.showLogoOnPosters)

        prefs.resetToDefaults()
        val resetVal = prefs.customization.first()
        assertEquals("Magic Brew Cafe & More", resetVal.cafeName)
        assertEquals(true, resetVal.showLogoOnPosters)
    }

    @Test
    fun `poster exporter renders valid bitmaps for square story and facebook sizes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val custom = BrandCustomization(cafeName = "Magic Brew Test", showLogoOnPosters = true)

        val square = PosterExporter.renderPosterBitmap(
            context = context,
            template = PosterTemplate.ESPRESSO_ROYAL,
            categoryLabel = "Coffee",
            productName = "Iced Latte",
            price = "Rs. 160",
            offerBadge = "20% OFF",
            headline = "Cool Down Today",
            subheadline = "Freshly roasted beans over ice",
            footerCta = "Visit Us",
            brandCustomization = custom,
            posterSize = "Instagram Square (1:1)"
        )
        assertEquals(1080, square.width)
        assertEquals(1080, square.height)

        val story = PosterExporter.renderPosterBitmap(
            context = context,
            template = PosterTemplate.ESPRESSO_ROYAL,
            categoryLabel = "Coffee",
            productName = "Iced Latte",
            price = "Rs. 160",
            offerBadge = "20% OFF",
            headline = "Cool Down Today",
            subheadline = "Freshly roasted beans over ice",
            footerCta = "Visit Us",
            brandCustomization = custom,
            posterSize = "Instagram Story (9:16)"
        )
        assertEquals(1080, story.width)
        assertEquals(1920, story.height)

        val wide = PosterExporter.renderPosterBitmap(
            context = context,
            template = PosterTemplate.ESPRESSO_ROYAL,
            categoryLabel = "Coffee",
            productName = "Iced Latte",
            price = "Rs. 160",
            offerBadge = "20% OFF",
            headline = "Cool Down Today",
            subheadline = "Freshly roasted beans over ice",
            footerCta = "Visit Us",
            brandCustomization = custom,
            posterSize = "Facebook Post (16:9)"
        )
        assertEquals(1280, wide.width)
        assertEquals(720, wide.height)
    }
}
