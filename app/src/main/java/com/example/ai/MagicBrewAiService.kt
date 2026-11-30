package com.example.ai

import com.example.data.CalendarEntity
import com.example.data.MenuItemEntity
import com.example.model.AppLanguage
import com.example.model.ContentTone
import com.example.model.StudioToolType
import com.example.model.VideoScene
import com.example.model.VideoStoryboardAiOutput
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class StudioAiOutput(
    val title: String,
    val primaryEditableText: String,
    val quickTags: List<String> = emptyList(),
    val bestTimeHint: String = "",
    val suggestedPosterHeadline: String = ""
)

data class PosterAiCopy(
    val headline: String,
    val subheadline: String,
    val badgeText: String,
    val footerCta: String
)

data class AnalyticsAiInsight(
    val summary: String,
    val topOpportunity: String,
    val nextAction: String
)

data class MyCommandAiOutput(
    val headline: String,
    val subheadline: String,
    val badgeText: String,
    val footerCta: String,
    val socialCaption: String,
    val clarifyingQuestion: String = ""
)

class MagicBrewAiService {

    private val studioSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short campaign title"),
            "primaryContent" to Schema.string(description = "Complete ready-to-use marketing copy formatted cleanly with line breaks and relevant emojis"),
            "quickTags" to Schema.array(
                items = Schema.string(),
                description = "Up to 10 relevant hashtags or short hook bullets"
            ),
            "bestTimeHint" to Schema.string(description = "Best time of day to post for a cafe audience"),
            "posterHeadline" to Schema.string(description = "Short 3-6 word punchy headline suitable for a cafe poster")
        )
    )

    private val posterSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Punchy 3-6 word poster headline"),
            "subheadline" to Schema.string(description = "Appetizing 8-14 word supporting line based on the item description"),
            "badgeText" to Schema.string(description = "Short offer badge text like 'LIMITED OFFER' or 'SPECIAL DEAL'"),
            "footerCta" to Schema.string(description = "Short visit-us / order-now call to action")
        )
    )

    private val calendarSchema = Schema.obj(
        properties = mapOf(
            "days" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayOrder" to Schema.integer(description = "1 to 7"),
                        "dayName" to Schema.string(description = "Day name localized to target language"),
                        "categoryId" to Schema.string(description = "Category name from the cafe menu"),
                        "campaignTitle" to Schema.string(description = "Short catchy campaign title featuring a real menu item"),
                        "formatLabel" to Schema.string(description = "Content format e.g. Instagram Reel, Story Poll, Offer Poster"),
                        "promoHook" to Schema.string(description = "1-2 sentence promotional hook"),
                        "suggestedOffer" to Schema.string(description = "Concrete cafe deal or combo idea using real menu items"),
                        "bestTime" to Schema.string(description = "Best posting time e.g. 5:30 PM")
                    )
                ),
                description = "7 daily marketing plan items for Monday through Sunday"
            )
        )
    )

    private val analyticsSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "2-sentence summary of the cafe's marketing momentum"),
            "topOpportunity" to Schema.string(description = "Actionable recommendation focusing on the cafe's menu items"),
            "nextAction" to Schema.string(description = "Concrete next post/offer/reel idea to run this evening")
        )
    )

    private val menuImportSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Exact menu item name from the source"),
                        "category" to Schema.string(description = "Exact category name from the source"),
                        "description" to Schema.string(description = "Item description from the source, or empty string if absent"),
                        "price" to Schema.string(description = "Exact price from the source with currency symbol if present")
                    )
                ),
                description = "Only real menu items explicitly found in the provided website content; empty array if none found"
            )
        )
    )

    private val studioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studioSchema
                temperature = 0.85f
            }
        )
    }

    private val posterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = posterSchema
                temperature = 0.8f
            }
        )
    }

    private val calendarModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = calendarSchema
                temperature = 0.8f
            }
        )
    }

    private val analyticsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analyticsSchema
                temperature = 0.7f
            }
        )
    }

    private val menuImportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = menuImportSchema
                temperature = 0.1f
            }
        )
    }

    suspend fun generateStudioContent(
        toolType: StudioToolType,
        categoryName: String,
        productName: String,
        productDescription: String,
        price: String,
        offer: String,
        tone: ContentTone,
        language: AppLanguage,
        menuItems: List<MenuItemEntity>
    ): StudioAiOutput {
        val taskDirective = when (toolType) {
            StudioToolType.SOCIAL_POST ->
                "Create a complete, high-converting Social Media Product Promotion Post (Instagram / Facebook / WhatsApp Status) with an irresistible opening hook, description grounded in the real product details, exact price & offer highlight, warm invitation CTA, and 6-8 hashtags."
            StudioToolType.IG_CAPTIONS ->
                "Generate 3 distinct Instagram Captions clearly numbered 1, 2, and 3: (1) Short & Punchy, (2) Warm Storytelling, (3) Aesthetic Cafe Vibe. Use the exact product name, description, price, and offer."
            StudioToolType.HASHTAGS ->
                "Generate a curated Hashtag Pack grouped into 3 clean sections in primaryContent: [Brand & Local Cafe], [Menu & Foodie Niche], [Trending Viral], AND populate quickTags with the top 10 individual hashtags (each starting with #)."
            StudioToolType.OFFER_CREATOR ->
                "Design an irresistible AI Cafe Offer Campaign: include Catchy Offer Name, Deal Mechanics (high perceived value, smart cafe margin), Upsell Pairing suggestion using ONLY items from the provided Real Cafe Menu list, Urgency CTA, and a ready-to-share promo blurb."
            StudioToolType.REEL_IDEAS ->
                "Create a 30-second Instagram Reel Production Guide with: Hook (0-3s), Shot-by-Shot Visuals (3-20s), Payoff & Offer Reveal (20-30s), Suggested Trending Audio Vibe, On-Screen Text Overlays, Spoken Voiceover Script, and Reel Caption."
        }

        val realMenuContext = formatMenuContext(menuItems)

        val prompt = """
            You are the senior brand marketer for "Magic Brew Cafe & More" (Tagline: "Brewed with magic").
            Target Output Language: ${language.aiLanguagePromptName}
            Task: $taskDirective

            Selected Menu Item Details (use EXACT name and price):
            - Category: ${categoryName.ifBlank { "Cafe Special" }}
            - Product Name: $productName
            - Description: ${productDescription.ifBlank { "None provided" }}
            - Price: ${price.ifBlank { "Not specified (do NOT invent a price)" }}
            - Offer / Deal: ${offer.ifBlank { "No discount specified — highlight quality and freshness" }}
            - Tone: ${tone.labelEn}

            Real Cafe Menu Reference (ONLY use items & prices from this list when suggesting combos or pairings):
            $realMenuContext

            Rules:
            - Write ALL user-facing copy, headings, scripts, and captions in ${language.aiLanguagePromptName}.
            - NEVER invent prices or fake menu items that are not in the Selected Menu Item or Real Cafe Menu Reference.
            - Always weave in the brand "Magic Brew Cafe & More" and tagline "Brewed with magic" naturally.
            - Keep formatting super clean with line breaks so the cafe owner can copy-paste immediately.
        """.trimIndent()

        val response = withTimeout(120_000L) {
            studioModel.generateContent(prompt)
        }
        val rawJson = response.text ?: throw IllegalStateException("Empty response from Gemini.")
        val json = JSONObject(rawJson)
        val tagsJson = json.optJSONArray("quickTags")
        val tags = buildList {
            if (tagsJson != null) {
                for (i in 0 until tagsJson.length()) {
                    val item = tagsJson.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        return StudioAiOutput(
            title = json.optString("title", "$productName Campaign"),
            primaryEditableText = json.optString("primaryContent", ""),
            quickTags = tags,
            bestTimeHint = json.optString("bestTimeHint", "6:00 PM"),
            suggestedPosterHeadline = json.optString("posterHeadline", productName)
        )
    }

    suspend fun generatePosterCopy(
        categoryName: String,
        productName: String,
        productDescription: String,
        price: String,
        offer: String,
        language: AppLanguage
    ): PosterAiCopy {
        val prompt = """
            Write concise, luxury cafe poster copy for "Magic Brew Cafe & More" (Tagline: "Brewed with magic").
            Target Language: ${language.aiLanguagePromptName}
            Category: ${categoryName.ifBlank { "Cafe Menu" }}
            Product: $productName
            Description: ${productDescription.ifBlank { "Freshly prepared at Magic Brew Cafe & More" }}
            Price: ${price.ifBlank { "Not specified (do NOT invent a price)" }}
            Offer: ${offer.ifBlank { "Freshly Crafted" }}

            Keep text punchy so it looks stunning on a 3:4 cafe promotional poster:
            - headline: 3 to 6 bold words
            - subheadline: 8 to 14 appetizing words accurately reflecting the product description
            - badgeText: 2 to 4 words for the offer ribbon
            - footerCta: short invitation to visit Magic Brew Cafe & More
            - Do NOT invent any price or unrelated menu item.
        """.trimIndent()

        val response = withTimeout(120_000L) {
            posterModel.generateContent(prompt)
        }
        val rawJson = response.text ?: throw IllegalStateException("Empty poster response from Gemini.")
        val json = JSONObject(rawJson)
        return PosterAiCopy(
            headline = json.optString("headline", productName),
            subheadline = json.optString("subheadline", productDescription.ifBlank { "Crafted fresh at Magic Brew Cafe & More" }),
            badgeText = json.optString("badgeText", offer.ifBlank { "CAFE SPECIAL" }),
            footerCta = json.optString("footerCta", "Visit Magic Brew Cafe & More Today")
        )
    }

    suspend fun generateWeeklyCalendar(
        language: AppLanguage,
        menuItems: List<MenuItemEntity>
    ): List<CalendarEntity> {
        val menuContext = formatMenuContext(menuItems)
        val prompt = """
            Create a balanced 7-day daily marketing calendar (Monday to Sunday) for "Magic Brew Cafe & More" ("Brewed with magic").
            Target Language: ${language.aiLanguagePromptName}

            Real Cafe Menu Items (use ONLY these items, categories, and prices — do NOT invent menu items or prices):
            $menuContext

            Return exactly 7 days ordered 1..7.
            Write dayName, categoryId (exact category name from the menu), campaignTitle, formatLabel, promoHook, suggestedOffer, and bestTime in ${language.aiLanguagePromptName}.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            calendarModel.generateContent(prompt)
        }
        val rawJson = response.text ?: throw IllegalStateException("Empty calendar response from Gemini.")
        val json = JSONObject(rawJson)
        val daysArr = json.getJSONArray("days")
        return buildList {
            for (i in 0 until daysArr.length()) {
                val obj = daysArr.getJSONObject(i)
                add(
                    CalendarEntity(
                        dayOrder = obj.optInt("dayOrder", i + 1),
                        dayName = obj.optString("dayName", "Day ${i + 1}"),
                        categoryId = obj.optString("categoryId", "Menu"),
                        campaignTitle = obj.optString("campaignTitle", "Cafe Special"),
                        formatLabel = obj.optString("formatLabel", "Instagram Post"),
                        promoHook = obj.optString("promoHook", ""),
                        suggestedOffer = obj.optString("suggestedOffer", ""),
                        bestTime = obj.optString("bestTime", "6:00 PM"),
                        isCompleted = false
                    )
                )
            }
        }.sortedBy { it.dayOrder }
    }

    suspend fun generateAnalyticsInsights(
        language: AppLanguage,
        weeklySummaryStats: String,
        menuItems: List<MenuItemEntity>
    ): AnalyticsAiInsight {
        val menuContext = formatMenuContext(menuItems)
        val prompt = """
            You are a growth strategist for "Magic Brew Cafe & More" ("Brewed with magic").
            Based on these performance stats:
            $weeklySummaryStats

            Real Cafe Menu Items:
            $menuContext

            Write practical, encouraging marketing insights in ${language.aiLanguagePromptName}.
            Suggest one high-impact next action using ONLY items from the Real Cafe Menu Items above (do not invent items or prices).
        """.trimIndent()

        val response = withTimeout(60_000L) {
            analyticsModel.generateContent(prompt)
        }
        val rawJson = response.text ?: throw IllegalStateException("Empty analytics insight response.")
        val json = JSONObject(rawJson)
        return AnalyticsAiInsight(
            summary = json.optString("summary", ""),
            topOpportunity = json.optString("topOpportunity", ""),
            nextAction = json.optString("nextAction", "")
        )
    }

    suspend fun extractMenuFromWebsiteContent(rawWebsiteText: String): List<MenuItemEntity> {
        val prompt = """
            Extract the cafe menu items from the raw website content below.
            STRICT RULES:
            - Extract ONLY items, categories, descriptions, and prices that appear EXPLICITLY in the source text.
            - NEVER invent, guess, or fabricate any menu item or price.
            - If no real menu items with prices exist in the source text, return {"items": []}.

            Website Content:
            $rawWebsiteText
        """.trimIndent()

        val response = withTimeout(60_000L) {
            menuImportModel.generateContent(prompt)
        }
        val rawJson = response.text ?: return emptyList()
        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name").trim()
                val price = obj.optString("price").trim()
                if (name.isNotEmpty() && price.isNotEmpty()) {
                    add(
                        MenuItemEntity(
                            name = name,
                            category = obj.optString("category").trim().ifBlank { "Menu" },
                            description = obj.optString("description").trim(),
                            price = price
                        )
                    )
                }
            }
        }
    }

    private fun formatMenuContext(menuItems: List<MenuItemEntity>): String {
        if (menuItems.isEmpty()) {
            return "No menu items saved yet. Do NOT invent prices or extra dishes; focus strictly on the selected product details."
        }
        return menuItems.take(60).joinToString("\n") { item ->
            val desc = if (item.description.isNotBlank()) " — ${item.description}" else ""
            "- [${item.category}] ${item.name} (${item.price})$desc"
        }
    }

    private val myCommandSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Bold poster headline following exact user instructions"),
            "subheadline" to Schema.string(description = "Appetizing description/details matching user instructions"),
            "badgeText" to Schema.string(description = "Offer or badge text requested by user"),
            "footerCta" to Schema.string(description = "Call to action footer"),
            "socialCaption" to Schema.string(description = "Matching ready-to-paste social media caption with emojis and hashtags"),
            "clarifyingQuestion" to Schema.string(description = "If user instructions are unclear or too brief, ask 1 helpful clarifying question; otherwise empty string")
        )
    )

    private val myCommandModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = myCommandSchema
                temperature = 0.8f
            }
        )
    }

    suspend fun generateMyCommandContent(
        userInstructions: String,
        posterSize: String,
        exactText: String,
        language: AppLanguage,
        menuItems: List<MenuItemEntity>,
        brandCustomization: com.example.model.BrandCustomization = com.example.model.BrandCustomization()
    ): MyCommandAiOutput {
        val realMenuContext = formatMenuContext(menuItems)
        val prompt = """
            You are the expert AI Post Creator for "${brandCustomization.cafeName}" (Tagline: "${brandCustomization.tagline}").
            Saved Brand Preferences (respect unless user asks to change):
            - Brand Name: ${brandCustomization.cafeName}
            - Tagline: ${brandCustomization.tagline}
            - Address: ${brandCustomization.address}
            - Contact: ${brandCustomization.contactPhone}
            - Instagram: ${brandCustomization.instagramHandle}
            - Default CTA: ${brandCustomization.defaultFooterCta}
            Target Language: ${language.aiLanguagePromptName}

            User's Natural Language Instructions ("Describe Your Post"):
            $userInstructions

            Requested Poster Size / Format: $posterSize
            Mandatory Exact Text (must appear verbatim if provided): ${exactText.ifBlank { "None specified" }}

            Real Cafe Menu Reference (use ONLY these items & prices if referenced):
            $realMenuContext

            Rules:
            - User instructions have the highest priority. Follow layout, style, mood, colors, and content described by the user.
            - If exact text is provided, ensure spelling, prices, and offers match verbatim without changing spelling or prices.
            - Respect saved cafe brand preferences unless the user explicitly asks to change them.
            - Do not add unwanted text, offers, or design elements that conflict with user instructions.
            - If the user's instructions are too brief or unclear, provide a friendly clarifyingQuestion; otherwise leave clarifyingQuestion empty.
            - Generate stunning poster copy (headline, subheadline, badgeText, footerCta) and a matching socialCaption.
        """.trimIndent()

        val response = withTimeout(120_000L) {
            myCommandModel.generateContent(prompt)
        }
        val rawJson = response.text ?: throw IllegalStateException("Empty response from Gemini.")
        val json = JSONObject(rawJson)
        return MyCommandAiOutput(
            headline = json.optString("headline", brandCustomization.cafeName),
            subheadline = json.optString("subheadline", brandCustomization.tagline),
            badgeText = json.optString("badgeText", brandCustomization.defaultOfferText),
            footerCta = json.optString("footerCta", brandCustomization.defaultFooterCta),
            socialCaption = json.optString("socialCaption", ""),
            clarifyingQuestion = json.optString("clarifyingQuestion", "")
        )
    }

    private val videoStoryboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy 15-30 second video reel title"),
            "conceptSummary" to Schema.string(description = "2-sentence concept explaining the visual hook & audience appeal"),
            "recommendedAudio" to Schema.string(description = "Audio style / track recommendation e.g. Upbeat Acoustic Cafe or Lo-Fi Beats"),
            "aspectRatio" to Schema.string(description = "9:16 Vertical (Reels / Shorts)"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1 to 4"),
                        "timeWindow" to Schema.string(description = "e.g. 0s - 3s (The Hook)"),
                        "visualDescription" to Schema.string(description = "Cinematic camera instructions"),
                        "textOverlay" to Schema.string(description = "Punchy on-screen text in target language"),
                        "voiceoverScript" to Schema.string(description = "Spoken line in target language")
                    )
                ),
                description = "4 scene storyboard"
            ),
            "apiPrompt" to Schema.string(description = "Complete ready-to-copy video generation prompt formatted for external video models (Runway, Kling, Luma, etc.)")
        )
    )

    private val videoStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = videoStoryboardSchema
                temperature = 0.8f
            }
        )
    }

    suspend fun generateVideoStoryboard(
        topicOrProduct: String,
        videoStyle: String,
        targetDuration: String,
        language: AppLanguage,
        menuItems: List<MenuItemEntity>
    ): VideoStoryboardAiOutput {
        val realMenuContext = formatMenuContext(menuItems)
        val prompt = """
            You are the senior video creative director for "Magic Brew Cafe & More" (Tagline: "Brewed with magic").
            Target Language: ${language.aiLanguagePromptName}

            Video Focus / Product: $topicOrProduct
            Video Style: $videoStyle
            Target Duration: $targetDuration
            Format: 9:16 Vertical (Instagram Reels, YouTube Shorts)

            Real Cafe Menu Reference:
            $realMenuContext

            Create a 4-scene video storyboard:
            - Scene 1: Hook (0s - 3s) that stops thumbs immediately
            - Scene 2: Sensory/Visual buildup (pour, steam, sizzle, aesthetic cafe vibe)
            - Scene 3: The Deal / Craving payoff with real product & pricing
            - Scene 4: Call to action / Invitation to visit Magic Brew Cafe & More
            - apiPrompt: Single cohesive prompt optimized for Text-to-Video models (e.g., "Cinematic 4K hyperrealistic commercial for a cozy luxury cafe...")
        """.trimIndent()

        val response = withTimeout(120_000L) {
            videoStoryboardModel.generateContent(prompt)
        }
        val rawJson = response.text ?: throw IllegalStateException("Empty video storyboard response.")
        val json = JSONObject(rawJson)
        val scenesJson = json.optJSONArray("scenes")
        val sceneList = buildList {
            if (scenesJson != null) {
                for (i in 0 until scenesJson.length()) {
                    val s = scenesJson.optJSONObject(i) ?: continue
                    add(
                        VideoScene(
                            sceneNumber = s.optInt("sceneNumber", i + 1),
                            timeWindow = s.optString("timeWindow", "Scene ${i + 1}"),
                            visualDescription = s.optString("visualDescription", ""),
                            textOverlay = s.optString("textOverlay", ""),
                            voiceoverScript = s.optString("voiceoverScript", "")
                        )
                    )
                }
            }
        }
        return VideoStoryboardAiOutput(
            title = json.optString("title", "$topicOrProduct Reel"),
            conceptSummary = json.optString("conceptSummary", ""),
            recommendedAudio = json.optString("recommendedAudio", "Upbeat Acoustic Cafe Chill"),
            aspectRatio = json.optString("aspectRatio", "9:16 Vertical"),
            scenes = sceneList,
            apiPrompt = json.optString("apiPrompt", "")
        )
    }
}
