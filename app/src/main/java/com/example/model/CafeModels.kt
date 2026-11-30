package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.BreakfastDining
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.EmojiFoodBeverage
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RamenDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tapas
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val aiLanguagePromptName: String
) {
    ENGLISH("en", "English", "EN", "English"),
    MARATHI("mr", "मराठी", "मराठी", "Marathi (Devanagari script, natural conversational Marathi with cafe charm)"),
    HINDI("hi", "हिंदी", "हिंदी", "Hindi (Devanagari script, warm natural Hinglish/Hindi cafe tone)");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class CafeCategory(
    val id: String,
    val labelEn: String,
    val labelMr: String,
    val labelHi: String,
    val icon: ImageVector
) {
    TEA("tea", "Tea", "चहा", "चाय", Icons.Rounded.EmojiFoodBeverage),
    COFFEE("coffee", "Coffee", "कॉफी", "कॉफी", Icons.Rounded.Coffee),
    FRIES("fries", "Fries", "फ्राईज", "फ्राइज़", Icons.Rounded.Fastfood),
    SIDES("sides", "Sides", "साईड्स", "साइड्स", Icons.Rounded.Tapas),
    BURGERS("burgers", "Burgers", "बर्गर", "बर्गर", Icons.Rounded.LunchDining),
    PASTA("pasta", "Pasta", "पास्ता", "पास्ता", Icons.Rounded.Restaurant),
    SANDWICHES("sandwiches", "Sandwiches", "सँडविच", "सैंडविच", Icons.Rounded.BreakfastDining),
    ROLLS("rolls", "Rolls", "रोल्स", "रोल्स", Icons.Rounded.BakeryDining),
    MAGGI("maggi", "Maggi", "मॅगी", "मैगी", Icons.Rounded.RamenDining),
    DESSERTS("desserts", "Desserts", "डेझर्ट्स", "डेज़र्ट्स", Icons.Rounded.Cake),
    ICE_CREAM("ice_cream", "Ice Cream", "आईस्क्रीम", "आइसक्रीम", Icons.Rounded.Icecream),
    MOJITO("mojito", "Mojito", "मोजिटो", "मोज़िटो", Icons.Rounded.LocalBar);

    fun localizedLabel(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.MARATHI -> labelMr
        AppLanguage.HINDI -> labelHi
    }

    companion object {
        fun iconForCategoryName(name: String): ImageVector {
            val lower = name.lowercase()
            return entries.firstOrNull {
                lower.contains(it.id) || lower.contains(it.labelEn.lowercase())
            }?.icon ?: Icons.Rounded.RestaurantMenu
        }
    }
}

enum class StudioToolType(
    val id: String,
    val titleEn: String,
    val titleMr: String,
    val titleHi: String,
    val subtitleEn: String,
    val icon: ImageVector
) {
    SOCIAL_POST(
        id = "social_post",
        titleEn = "Product Promo",
        titleMr = "प्रोडक्ट प्रमोशन",
        titleHi = "प्रोडक्ट प्रमोशन",
        subtitleEn = "Complete promo post with hook & CTA",
        icon = Icons.Rounded.AutoAwesome
    ),
    IG_CAPTIONS(
        id = "ig_captions",
        titleEn = "IG Captions",
        titleMr = "इंस्टा कॅप्शन",
        titleHi = "इंस्टा कैप्शन",
        subtitleEn = "3 ready-to-paste Instagram vibes",
        icon = Icons.Rounded.RestaurantMenu
    ),
    HASHTAGS(
        id = "hashtags",
        titleEn = "Hashtags",
        titleMr = "हॅशटॅग्स",
        titleHi = "हैशटैग्स",
        subtitleEn = "Local, niche & viral cafe tags",
        icon = Icons.Rounded.Tag
    ),
    OFFER_CREATOR(
        id = "offer_creator",
        titleEn = "Offer Generator",
        titleMr = "ऑफर जनरेटर",
        titleHi = "ऑफर जनरेटर",
        subtitleEn = "Real-menu combos & upsells",
        icon = Icons.Rounded.LocalOffer
    ),
    REEL_IDEAS(
        id = "reel_ideas",
        titleEn = "Reel Ideas",
        titleMr = "रील आयडियाज",
        titleHi = "रील आइडियाज़",
        subtitleEn = "Shot list, hook, audio & script",
        icon = Icons.Rounded.MovieCreation
    );

    fun localizedTitle(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.MARATHI -> titleMr
        AppLanguage.HINDI -> titleHi
    }
}

enum class DashboardFeature(
    val id: String,
    val titleEn: String,
    val titleMr: String,
    val titleHi: String,
    val descEn: String,
    val descMr: String,
    val descHi: String,
    val icon: ImageVector
) {
    MENU_MANAGER(
        "menu_manager",
        "Café Menu", "कॅफे मेनू", "कैफे मेनू",
        "Add, edit & sync real items", "खरा मेनू व किंमती व्यवस्थापित करा", "अपना असली मेनू व कीमतें जोड़ें",
        Icons.Rounded.RestaurantMenu
    ),
    SOCIAL_POST(
        "social_post",
        "Product Promo", "प्रोडक्ट प्रमोशन", "प्रोडक्ट प्रमोशन",
        "Promote real menu items", "मेनूतील पदार्थांची जाहिरात", "असली मेनू आइटम प्रमोट करें",
        Icons.Rounded.AutoAwesome
    ),
    IG_CAPTIONS(
        "ig_captions",
        "Instagram Captions", "इंस्टाग्राम कॅप्शन", "इंस्टाग्राम कैप्शन",
        "Punchy, story & vibe lines", "आकर्षक ३ कॅप्शन स्टाईल्स", "3 शानदार कैप्शन स्टाइल",
        Icons.Rounded.Restaurant
    ),
    HASHTAGS(
        "hashtags",
        "Hashtag Generator", "हॅशटॅग जनरेटर", "हैशटैग जनरेटर",
        "Smart local & foodie tags", "लोकल आणि ट्रेंडिंग हॅशटॅग्स", "लोकल और ट्रेंडिंग हैशटैग",
        Icons.Rounded.Tag
    ),
    OFFER_CREATOR(
        "offer_creator",
        "Offer Generator", "ऑफर जनरेटर", "ऑफर जनरेटर",
        "Deals from your real menu", "तुमच्या मेनूवरील ऑफर्स व कॉम्बो", "आपके मेनू से ऑफर्स और कॉम्बो",
        Icons.Rounded.LocalOffer
    ),
    POSTER_MAKER(
        "poster_maker",
        "Poster Maker", "पोस्टर मेकर", "पोस्टर मेकर",
        "Editable posters from menu", "मेनूवरून पोस्टर्स बनवा", "मेनू आइटम से पोस्टर बनाएं",
        Icons.Rounded.PhotoLibrary
    ),
    REEL_IDEAS(
        "reel_ideas",
        "Reel Ideas", "रील आयडियाज", "रील आइडियाज़",
        "30s hooks, shots & scripts", "३० सेकंदांच्या रील्स स्क्रिप्ट", "30 सेकंड रील स्क्रिप्ट और शॉट्स",
        Icons.Rounded.MovieCreation
    ),
    CALENDAR(
        "calendar",
        "Marketing Calendar", "मार्केटिंग कॅलेंडर", "मार्केटिंग कैलेंडर",
        "7-day AI cafe plan", "७ दिवसांचे AI कॅफे नियोजन", "7 दिनों का AI कैफे प्लान",
        Icons.Rounded.CalendarMonth
    ),
    ANALYTICS(
        "analytics",
        "Marketing Analytics", "मार्केटिंग विश्लेषण", "मार्केटिंग एनालिटिक्स",
        "Reach, clicks & AI insights", "कामगिरी आणि AI सल्ला", "प्रदर्शन और AI सुझाव",
        Icons.Rounded.Insights
    ),
    MY_COMMAND(
        "my_command",
        "My Command • AI Post", "माय कमांड पोस्ट", "माय कमांड पोस्ट",
        "Create custom posts with your own AI instructions", "तुमच्या स्वतःच्या सूचनेनुसार पोस्ट बनवा", "अपनी खुद की AI निर्देशों के साथ पोस्ट बनाएं",
        Icons.Rounded.AutoAwesome
    ),
    CUSTOMIZATION_CENTER(
        "customization_center",
        "Customization Center", "कस्टमायझेशन केंद्र", "कस्टमाइज़ेशन सेंटर",
        "Brand name, colors, contact & logo", "ब्रँड नाव, रंग, फोन व लोगो सेटिंग", "ब्रांड नाम, रंग, फोन और लोगो सेटिंग",
        Icons.Rounded.Tune
    ),
    VIDEO_CREATOR(
        "video_creator",
        "AI Video Creator", "AI व्हिडिओ क्रिएटर", "AI वीडियो क्रिएटर",
        "Storyboard & script (API pending)", "व्हिडिओ संकल्पना व स्क्रिप्ट (API प्रलंबित)", "वीडियो स्टोरीबोर्ड व स्क्रिप्ट (API पेंडिंग)",
        Icons.Rounded.Videocam
    );

    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.MARATHI -> titleMr
        AppLanguage.HINDI -> titleHi
    }

    fun desc(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> descEn
        AppLanguage.MARATHI -> descMr
        AppLanguage.HINDI -> descHi
    }
}

enum class PosterTemplate(
    val id: String,
    val labelEn: String,
    val labelMr: String,
    val labelHi: String
) {
    VELVET_GOLD("velvet_gold", "Velvet Gold", "वेल्वेट गोल्ड", "वेलवेट गोल्ड"),
    WARM_CARAMEL("warm_caramel", "Warm Caramel", "वॉर्म कॅरामेल", "वॉर्म कैरामेल"),
    ESPRESSO_ROYAL("espresso_royal", "Espresso Royal", "एस्प्रेसो रॉयल", "एस्प्रेसो रॉयल");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.MARATHI -> labelMr
        AppLanguage.HINDI -> labelHi
    }
}

enum class ContentTone(val id: String, val labelEn: String, val labelMr: String, val labelHi: String) {
    WARM_INVITING("warm", "Warm & Cozy", "उबदार आणि आपुलकीचा", "गर्मजोशी भरा"),
    TRENDY_GENZ("trendy", "Trendy & Catchy", "ट्रेंडी आणि कॅची", "ट्रेंडी और कैची"),
    PREMIUM_LUXE("luxury", "Premium Luxury", "प्रीमियम लक्झरी", "प्रीमियम लग्ज़री"),
    FESTIVE_DEAL("festive", "Festive Urgency", "सण-उत्सव ऑफर", "त्योहार ऑफर");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.MARATHI -> labelMr
        AppLanguage.HINDI -> labelHi
    }
}

data class BrandCustomization(
    val cafeName: String = "Magic Brew Cafe & More",
    val tagline: String = "Brewed with magic",
    val address: String = "Main Road, Near College Corner",
    val contactPhone: String = "+91 98765 43210",
    val instagramHandle: String = "@magicbrewcafe",
    val websiteUrl: String = "https://magicbrew.vercel.app",
    val colorThemeId: String = "gold_espresso",
    val defaultOfferText: String = "SPECIAL DEAL",
    val defaultFooterCta: String = "Visit Magic Brew Cafe & More",
    val showLogoOnPosters: Boolean = true
)

data class VideoScene(
    val sceneNumber: Int,
    val timeWindow: String,
    val visualDescription: String,
    val textOverlay: String,
    val voiceoverScript: String
)

data class VideoStoryboardAiOutput(
    val title: String,
    val conceptSummary: String,
    val recommendedAudio: String,
    val aspectRatio: String = "9:16 Vertical (Reels / Shorts)",
    val scenes: List<VideoScene> = emptyList(),
    val apiPrompt: String = ""
)
