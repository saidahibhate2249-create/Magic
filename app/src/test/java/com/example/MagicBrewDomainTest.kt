package com.example

import com.example.data.AdminMenuJsonParser
import com.example.data.AdminMenuSyncClient
import com.example.data.AdminMenuSyncResult
import com.example.data.AdminSyncIssueType
import com.example.data.SampleAnalyticsData
import com.example.meta.MetaConnectionState
import com.example.meta.MetaPageAccount
import com.example.meta.MetaUserProfile
import com.example.model.AppLanguage
import com.example.model.CafeCategory
import com.example.model.DashboardFeature
import com.example.model.LocalizedStrings
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MagicBrewDomainTest {
    @Test
    fun allTwelveCafeCategoriesHaveLocalizedLabelsAndIconMapping() {
        assertEquals(12, CafeCategory.entries.size)
        CafeCategory.entries.forEach { category ->
            AppLanguage.entries.forEach { lang ->
                assertTrue(category.localizedLabel(lang).isNotBlank())
            }
        }
        assertEquals(CafeCategory.COFFEE.icon, CafeCategory.iconForCategoryName("Hot Coffee"))
        assertEquals(CafeCategory.MOJITO.icon, CafeCategory.iconForCategoryName("Mint Mojito"))
    }

    @Test
    fun localizedStringsIncludeMenuNavAndAvoidDemoItemHints() {
        AppLanguage.entries.forEach { lang ->
            val copy = LocalizedStrings.forLanguage(lang)
            assertTrue(copy.brandName.isNotBlank())
            assertTrue(copy.tagline.contains("Brewed with magic"))
            assertTrue(copy.navMenu.isNotBlank())
            assertFalse(copy.productNameHint.contains("Hazelnut", ignoreCase = true))
            assertFalse(copy.priceHint.contains("149"))
        }
        assertTrue(DashboardFeature.entries.contains(DashboardFeature.MENU_MANAGER))
    }

    @Test
    fun adminMenuJsonParserExtractsItemsCategoriesPricesAndSafeImageUrls() {
        val json = """
            {
              "categories": [
                {
                  "name": "Signature Brews",
                  "items": [
                    {
                      "id": "item-1",
                      "name": "Brew Blend",
                      "description": "Single origin roast",
                      "price": 180,
                      "imageUrl": "/images/brew.jpg",
                      "isAvailable": true
                    },
                    {
                      "id": "item-2",
                      "name": "Iced Pour",
                      "price": "₹210",
                      "image": "http://insecure.example.com/bad.jpg"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val items = AdminMenuJsonParser.parseJsonPayload(json, "https://magicbrew.vercel.app")
        assertEquals(2, items.size)
        assertEquals("item-1", items[0].sourceId)
        assertEquals("Signature Brews", items[0].category)
        assertEquals("₹180", items[0].price)
        assertEquals("https://magicbrew.vercel.app/images/brew.jpg", items[0].imageUrl)

        assertEquals("₹210", items[1].price)
        assertEquals("", items[1].imageUrl) // Insecure HTTP image URL rejected
    }

    @Test
    fun adminMenuJsonParserResolvesCategoryIdFromTopLevelCategoriesAndSettingsCurrency() {
        val json = """
            {
              "settings": { "cafeName": "Magic Brew Café & More", "currency": "₹" },
              "categories": [
                { "id": "c-tea", "name": "Tea", "order": 0 },
                { "id": "c-rolls", "name": "Rolls", "order": 7 }
              ],
              "items": [
                {
                  "id": "roll-paneer",
                  "categoryId": "c-rolls",
                  "name": "Paneer Roll",
                  "price": 150,
                  "description": "",
                  "image": "/img/menu/roll-paneer.webp",
                  "available": true
                },
                {
                  "id": "tea-basic",
                  "categoryId": "c-tea",
                  "name": "Tea",
                  "price": 50,
                  "description": "",
                  "image": "/img/menu/tea-tea.webp",
                  "available": true
                }
              ]
            }
        """.trimIndent()

        val items = AdminMenuJsonParser.parseJsonPayload(json, "https://magicbrew.vercel.app")
        assertEquals(2, items.size)
        // Sorted by category order: Tea (0) before Rolls (7)
        assertEquals("Tea", items[0].name)
        assertEquals("Tea", items[0].category)
        assertEquals("₹50", items[0].price)
        assertEquals("https://magicbrew.vercel.app/img/menu/tea-tea.webp", items[0].imageUrl)

        assertEquals("Paneer Roll", items[1].name)
        assertEquals("Rolls", items[1].category)
        assertEquals("₹150", items[1].price)
        assertEquals("https://magicbrew.vercel.app/img/menu/roll-paneer.webp", items[1].imageUrl)
    }

    @Test
    fun adminSyncUrlSanitizerEnforcesHttpsAndBlocksSsrfTargets() {
        assertEquals(
            "https://magicbrew.vercel.app/api/menu",
            AdminMenuSyncClient.sanitizePublicHttpsUrl("https://magicbrew.vercel.app/api/menu/")
        )
        assertNotNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("magicbrew.vercel.app"))
        assertNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("http://magicbrew.vercel.app/api/menu"))
        assertNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("https://localhost:3000/api/menu"))
        assertNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("https://127.0.0.1/api/menu"))
        assertNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("https://[::1]/api/menu"))
        assertNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("https://[fe80::1]/api/menu"))
        assertNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("https://192.168.1.10/api/menu"))
        assertNull(AdminMenuSyncClient.sanitizePublicHttpsUrl("https://169.254.169.254/latest/meta-data"))
    }

    @Test
    fun fetchReadOnlyMenuSyncsValidBackendFeedWithGetOnlyAndAppCheckHeader() = runBlocking {
        var capturedMethod: String? = null
        var capturedAppCheck: String? = null
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedMethod = req.method
                capturedAppCheck = req.header("X-Firebase-AppCheck")
                assertEquals("https://magicbrew.vercel.app/api/menu", req.url.toString())
                val bodyJson = """
                    {
                      "source": "supabase",
                      "readOnly": true,
                      "count": 1,
                      "items": [
                        {
                          "id": "mb-101",
                          "name": "Cardamom Cold Brew",
                          "category": "Cold Brews",
                          "description": "18-hour steep with crushed green cardamom",
                          "price": "₹220",
                          "imageUrl": "/images/cardamom-brew.jpg",
                          "isAvailable": true
                        }
                      ]
                    }
                """.trimIndent()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "application/json")
                    .body(bodyJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val result = AdminMenuSyncClient.fetchReadOnlyMenu(
            configuredUrl = "https://magicbrew.vercel.app",
            httpClient = mockClient,
            appCheckToken = "test-appcheck-token",
            skipDnsCheckForTest = true
        )

        assertEquals("GET", capturedMethod)
        assertEquals("test-appcheck-token", capturedAppCheck)
        assertTrue(result is AdminMenuSyncResult.Success)
        val success = result as AdminMenuSyncResult.Success
        assertEquals("https://magicbrew.vercel.app/api/menu", success.sourceUrl)
        assertEquals(1, success.items.size)
        val item = success.items.first()
        assertEquals("mb-101", item.sourceId)
        assertEquals("Cardamom Cold Brew", item.name)
        assertEquals("Cold Brews", item.category)
        assertEquals("₹220", item.price)
        assertEquals("https://magicbrew.vercel.app/images/cardamom-brew.jpg", item.imageUrl)
    }

    @Test
    fun fetchReadOnlyMenuSurfacesMissingBackendEnvVarsOn503WithoutFakeItems() = runBlocking {
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val bodyJson = """
                    {
                      "error": "MISSING_BACKEND_CONFIGURATION",
                      "message": "No backend menu database or upstream admin URL is configured yet.",
                      "missingEnvVars": [
                        "SUPABASE_URL + SUPABASE_SERVICE_ROLE_KEY",
                        "MAGICBREW_UPSTREAM_MENU_URL + MAGICBREW_ADMIN_ACCESS_KEY"
                      ]
                    }
                """.trimIndent()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(503)
                    .message("Service Unavailable")
                    .header("Content-Type", "application/json")
                    .body(bodyJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val result = AdminMenuSyncClient.fetchReadOnlyMenu(
            configuredUrl = "https://magicbrew.vercel.app",
            httpClient = mockClient,
            skipDnsCheckForTest = true
        )

        assertTrue(result is AdminMenuSyncResult.ApiRequired)
        val diag = (result as AdminMenuSyncResult.ApiRequired).diagnostic
        assertEquals(AdminSyncIssueType.MISSING_BACKEND_CONFIGURATION, diag.issueType)
        assertEquals(2, diag.requiredBackendEndpoints.size)
        assertTrue(diag.requiredBackendEndpoints.any { it.contains("SUPABASE_SERVICE_ROLE_KEY") })
        assertTrue(diag.probedEndpoints.any { it.httpCode == 503 })
    }

    @Test
    fun fetchReadOnlyMenuSurfacesBackendSyncFailureAndHtmlFallbackDiagnostics() = runBlocking {
        val client502 = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val bodyJson = """
                    {
                      "error": "MENU_SYNC_FAILED",
                      "message": "Upstream admin endpoint returned HTTP 500"
                    }
                """.trimIndent()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(502)
                    .message("Bad Gateway")
                    .header("Content-Type", "application/json")
                    .body(bodyJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val res502 = AdminMenuSyncClient.fetchReadOnlyMenu(
            configuredUrl = "https://magicbrew.vercel.app",
            httpClient = client502,
            skipDnsCheckForTest = true
        )
        assertTrue(res502 is AdminMenuSyncResult.ApiRequired)
        assertEquals(
            AdminSyncIssueType.BACKEND_SYNC_FAILED,
            (res502 as AdminMenuSyncResult.ApiRequired).diagnostic.issueType
        )

        val client404Html = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                if (req.url.encodedPath == "/") {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "text/html")
                        .body("<html><body>Magic Brew</body></html>".toResponseBody("text/html".toMediaType()))
                        .build()
                } else {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .header("Content-Type", "text/plain")
                        .body("Not found".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
            }
            .build()

        val res404 = AdminMenuSyncClient.fetchReadOnlyMenu(
            configuredUrl = "https://magicbrew.vercel.app",
            httpClient = client404Html,
            skipDnsCheckForTest = true
        )
        assertTrue(res404 is AdminMenuSyncResult.ApiRequired)
        assertEquals(
            AdminSyncIssueType.MISSING_READONLY_API,
            (res404 as AdminMenuSyncResult.ApiRequired).diagnostic.issueType
        )
    }

    @Test
    fun sampleAnalyticsWeeklyDataHasSevenDays() {
        assertEquals(7, SampleAnalyticsData.weeklyMetrics.size)
        assertTrue(SampleAnalyticsData.topCategories.isNotEmpty())
    }

    @Test
    fun metaConnectionStateTracksConnectionAndSelectedPage() {
        val disconnected = MetaConnectionState()
        assertFalse(disconnected.isConnected)

        val page1 = MetaPageAccount(id = "p1", name = "Magic Brew Cafe")
        val page2 = MetaPageAccount(id = "p2", name = "Magic Brew Roastery")
        val connected = MetaConnectionState(
            userToken = "tok",
            userProfile = MetaUserProfile(id = "u1", name = "Owner"),
            pages = listOf(page1, page2),
            selectedPageId = "p2"
        )
        assertTrue(connected.isConnected)
        assertEquals("p2", connected.selectedPage?.id)
    }

    @Test
    fun metaIntegrationIsPausedAndStandaloneFeaturesWorkIndependently() {
        assertFalse(com.example.meta.MetaOAuthHelper.isIntegrationEnabled())
        AppLanguage.entries.forEach { lang ->
            val copy = LocalizedStrings.forLanguage(lang)
            assertFalse(copy.metaNoticeBody.contains("META_APP_ID"))
            assertFalse(copy.analyticsSampleBadge.contains("META_APP_ID"))
        }
    }

    @Test
    fun topLevelAndSecondaryNavigationRoutesAreDistinctAndComplete() {
        val topLevel = setOf(
            com.example.ui.ROUTE_DASHBOARD,
            com.example.ui.ROUTE_MENU,
            com.example.ui.ROUTE_STUDIO,
            com.example.ui.ROUTE_POSTERS,
            com.example.ui.ROUTE_CALENDAR
        )
        val secondary = setOf(
            com.example.ui.ROUTE_DRAFTS,
            com.example.ui.ROUTE_ANALYTICS,
            com.example.ui.ROUTE_META_ACCOUNT,
            com.example.ui.ROUTE_MY_COMMAND,
            com.example.ui.ROUTE_CUSTOMIZATION,
            com.example.ui.ROUTE_VIDEO_CREATOR
        )
        assertEquals(5, topLevel.size)
        assertEquals(6, secondary.size)
        assertTrue(topLevel.intersect(secondary).isEmpty())
    }

    @Test
    fun newDashboardFeaturesHaveLocalizedLabelsInAllLanguages() {
        val required = listOf(
            DashboardFeature.MY_COMMAND,
            DashboardFeature.CUSTOMIZATION_CENTER,
            DashboardFeature.VIDEO_CREATOR
        )
        required.forEach { feature ->
            assertTrue(DashboardFeature.entries.contains(feature))
            AppLanguage.entries.forEach { lang ->
                assertTrue(feature.title(lang).isNotBlank())
                assertTrue(feature.desc(lang).isNotBlank())
            }
        }
    }

    @Test
    fun brandCustomizationDefaultsAndVideoStoryboardModelsAreValid() {
        val defaults = com.example.model.BrandCustomization()
        assertEquals("Magic Brew Cafe & More", defaults.cafeName)
        assertEquals("Brewed with magic", defaults.tagline)
        assertEquals("gold_espresso", defaults.colorThemeId)
        assertTrue(defaults.showLogoOnPosters)

        val scene = com.example.model.VideoScene(
            sceneNumber = 1,
            timeWindow = "0s - 3s",
            visualDescription = "Espresso pour",
            textOverlay = "Fresh Brew",
            voiceoverScript = "Taste the magic"
        )
        val storyboard = com.example.model.VideoStoryboardAiOutput(
            title = "Espresso Reel",
            conceptSummary = "Warm morning hook",
            recommendedAudio = "Lo-Fi Cafe",
            scenes = listOf(scene),
            apiPrompt = "Cinematic cafe commercial"
        )
        assertEquals(1, storyboard.scenes.size)
        assertEquals("Espresso Reel", storyboard.title)
        assertEquals("9:16 Vertical (Reels / Shorts)", storyboard.aspectRatio)

        val cmd = com.example.ai.MyCommandAiOutput(
            headline = "Weekend Cold Coffee",
            subheadline = "20% off tonight",
            badgeText = "20% OFF",
            footerCta = "Visit Us",
            socialCaption = "Cool down with Magic Brew!",
            clarifyingQuestion = ""
        )
        assertEquals("20% OFF", cmd.badgeText)
        assertEquals("", cmd.clarifyingQuestion)
    }

    @Test
    fun posterExporterDimensionsMatchRequestedSocialFormats() {
        assertEquals(1080 to 1080, com.example.util.PosterExporter.dimensionsForSize("Instagram Square (1:1)"))
        assertEquals(1080 to 1920, com.example.util.PosterExporter.dimensionsForSize("Instagram Story (9:16)"))
        assertEquals(1280 to 720, com.example.util.PosterExporter.dimensionsForSize("Facebook Post (16:9)"))
        assertEquals(1080 to 1440, com.example.util.PosterExporter.dimensionsForSize("3:4"))
    }
}
