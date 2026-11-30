package com.example.data

import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

class MenuRepository(private val dao: MagicBrewDao) {
    val allMenuItems: Flow<List<MenuItemEntity>> = dao.getAllMenuItems()

    suspend fun addMenuItem(item: MenuItemEntity): Long = dao.insertMenuItem(item)

    suspend fun updateMenuItem(item: MenuItemEntity) = dao.updateMenuItem(item)

    suspend fun deleteMenuItem(id: Long) = dao.deleteMenuItemById(id)

    suspend fun replaceSyncedMenu(items: List<MenuItemEntity>) {
        dao.replaceSyncedMenuItems(items)
    }
}

enum class AdminSyncIssueType {
    MISSING_READONLY_API,
    MISSING_BACKEND_CONFIGURATION,
    BACKEND_SYNC_FAILED,
    AUTH_REQUIRED_ON_BACKEND,
    UNREACHABLE_OR_INVALID_URL
}

data class EndpointProbeResult(
    val url: String,
    val httpCode: Int?,
    val contentType: String,
    val note: String
)

data class AdminSyncDiagnostic(
    val issueType: AdminSyncIssueType,
    val summary: String,
    val probedEndpoints: List<EndpointProbeResult>,
    val requiredBackendEndpoints: List<String>
)

sealed interface AdminMenuSyncResult {
    data class Success(
        val items: List<MenuItemEntity>,
        val sourceUrl: String
    ) : AdminMenuSyncResult

    data class ApiRequired(
        val diagnostic: AdminSyncDiagnostic
    ) : AdminMenuSyncResult
}

object AdminMenuSyncClient {
    const val ADMIN_PANEL_URL = "https://magicbrew.vercel.app/admin.html"
    const val DEFAULT_BASE_URL = "https://magicbrew.vercel.app"

    val RECOMMENDED_ENDPOINTS = listOf(
        "Website sync is optional — you can tap Add Item in the Menu tab or type any item directly in Studio & Poster Maker.",
        "When online, Magic Brew AI Boss reads your menu safely via GET from https://magicbrew.vercel.app/api/menu.",
        "Strictly read-only: your Magic Brew website and admin panel data are never changed or deleted."
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val anyAdapter by lazy {
        Moshi.Builder().build().adapter(Any::class.java)
    }

    /**
     * Validates and normalizes an external HTTPS URL to block insecure schemes and SSRF targets.
     */
    fun sanitizePublicHttpsUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val candidate = if (trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else if (!trimmed.contains("://")) {
            "https://$trimmed"
        } else {
            return null
        }

        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase()?.trim() ?: return null
        if (host.isBlank() || isBlockedHost(host)) return null

        val cleanPath = uri.rawPath?.trimEnd('/') ?: ""
        return "https://$host$cleanPath"
    }

    internal fun isBlockedHost(rawHost: String): Boolean {
        val host = rawHost.trim().lowercase().removeSurrounding("[", "]")
        if (host.isBlank()) return true
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return true
        if (host == "127.0.0.1" || host == "::1" || host == "0.0.0.0" || host == "169.254.169.254") return true
        if (host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) return true
        val ipv4Match = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(host)
        if (ipv4Match != null) {
            val a = ipv4Match.groupValues[1].toIntOrNull() ?: return true
            val b = ipv4Match.groupValues[2].toIntOrNull() ?: return true
            if (a == 10 || a == 127 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 172 && b in 16..31) return true
            if (a == 192 && b == 168) return true
        }
        return false
    }

    private data class BackendErrorPayload(
        val error: String,
        val message: String,
        val missingEnvVars: List<String>
    )

    private fun parseBackendErrorPayload(body: String): BackendErrorPayload? {
        val trimmed = body.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val map = anyAdapter.fromJson(trimmed) as? Map<*, *> ?: return null
            val error = map["error"]?.toString()?.trim().orEmpty()
            val message = map["message"]?.toString()?.trim().orEmpty()
            val missing = (map["missingEnvVars"] as? List<*>)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()
            if (error.isBlank() && message.isBlank() && missing.isEmpty()) null
            else BackendErrorPayload(error, message, missing)
        }.getOrNull()
    }

    /**
     * Strictly READ-ONLY (GET only) sync from the Magic Brew backend/admin panel.
     * Never sends POST/PUT/PATCH/DELETE and never sends or stores admin access keys on the client.
     */
    suspend fun fetchReadOnlyMenu(
        configuredUrl: String = DEFAULT_BASE_URL,
        httpClient: OkHttpClient = client,
        appCheckToken: String? = null,
        skipDnsCheckForTest: Boolean = false
    ): AdminMenuSyncResult =
        withContext(Dispatchers.IO) {
            val safeUrl = sanitizePublicHttpsUrl(configuredUrl)
                ?: return@withContext AdminMenuSyncResult.ApiRequired(
                    AdminSyncDiagnostic(
                        issueType = AdminSyncIssueType.UNREACHABLE_OR_INVALID_URL,
                        summary = "Invalid sync URL. Only public HTTPS endpoints are permitted.",
                        probedEndpoints = emptyList(),
                        requiredBackendEndpoints = RECOMMENDED_ENDPOINTS
                    )
                )

            val uri = URI(safeUrl)
            val origin = "https://${uri.host}"
            val hasExplicitEndpointPath = !uri.rawPath.isNullOrBlank() &&
                uri.rawPath != "/" &&
                !uri.rawPath.endsWith("admin.html", ignoreCase = true)

            val candidates = buildList {
                if (hasExplicitEndpointPath) {
                    add(safeUrl)
                }
                add("$origin/api/menu")
                add("$origin/api/public/menu")
                add("$origin/api/products")
                add("$origin/menu.json")
                add("$origin/data/menu.json")
                add(origin)
            }.distinct()

            val probes = mutableListOf<EndpointProbeResult>()
            var sawAuthChallenge = false

            for (target in candidates) {
                val reqBuilder = Request.Builder()
                    .url(target)
                    .get()
                    .header("Accept", "application/json, text/html;q=0.8")

                if (!appCheckToken.isNullOrBlank()) {
                    reqBuilder.header("X-Firebase-AppCheck", appCheckToken)
                }

                val request = reqBuilder.build()

                val outcome = runCatching {
                    if (!skipDnsCheckForTest) {
                        val targetHost = URI(target).host
                        val resolved = runCatching { InetAddress.getAllByName(targetHost) }.getOrNull()
                        if (resolved != null && resolved.any { it.isLoopbackAddress || it.isSiteLocalAddress || it.isLinkLocalAddress }) {
                            error("Blocked private/loopback host resolution")
                        }
                    }

                    httpClient.newCall(request).execute().use { resp ->
                        val code = resp.code
                        val contentType = resp.header("Content-Type").orEmpty()
                        val body = resp.body?.string().orEmpty()

                        if (code == 401 || code == 403) {
                            sawAuthChallenge = true
                            val errPayload = parseBackendErrorPayload(body)
                            val note = errPayload?.message?.takeIf { it.isNotBlank() } ?: "Auth required on backend"
                            probes += EndpointProbeResult(target, code, contentType, note)
                            return@use null
                        }

                        if (code == 503 || code == 502) {
                            val errPayload = parseBackendErrorPayload(body)
                            if (errPayload != null &&
                                (errPayload.error == "MISSING_BACKEND_CONFIGURATION" || errPayload.missingEnvVars.isNotEmpty())
                            ) {
                                probes += EndpointProbeResult(
                                    target,
                                    code,
                                    contentType,
                                    "503 MISSING_BACKEND_CONFIGURATION"
                                )
                                return@use AdminMenuSyncResult.ApiRequired(
                                    AdminSyncDiagnostic(
                                        issueType = AdminSyncIssueType.MISSING_BACKEND_CONFIGURATION,
                                        summary = errPayload.message.ifBlank {
                                            "Backend endpoint $target is live, but server environment variables are not configured yet."
                                        },
                                        probedEndpoints = probes.toList(),
                                        requiredBackendEndpoints = errPayload.missingEnvVars.ifEmpty { RECOMMENDED_ENDPOINTS }
                                    )
                                )
                            }
                            if (errPayload != null && errPayload.error == "MENU_SYNC_FAILED") {
                                val detail = errPayload.message.ifBlank { "Backend database/upstream read failed (HTTP $code)." }
                                probes += EndpointProbeResult(target, code, contentType, "$code $detail")
                                return@use AdminMenuSyncResult.ApiRequired(
                                    AdminSyncDiagnostic(
                                        issueType = AdminSyncIssueType.BACKEND_SYNC_FAILED,
                                        summary = detail,
                                        probedEndpoints = probes.toList(),
                                        requiredBackendEndpoints = RECOMMENDED_ENDPOINTS
                                    )
                                )
                            }
                        }

                        if (!resp.isSuccessful) {
                            probes += EndpointProbeResult(target, code, contentType, "HTTP $code")
                            return@use null
                        }

                        if (body.contains("DEPLOYMENT_NOT_FOUND", ignoreCase = true)) {
                            probes += EndpointProbeResult(target, code, contentType, "Vercel deployment not found")
                            return@use null
                        }

                        val parsedItems = AdminMenuJsonParser.parseFromResponse(body, origin)
                        if (parsedItems.isNotEmpty()) {
                            return@use AdminMenuSyncResult.Success(items = parsedItems, sourceUrl = target)
                        }

                        val note = if (contentType.contains("html", ignoreCase = true) || body.trimStart().startsWith("<")) {
                            "HTML page without embedded menu JSON"
                        } else {
                            "No menu items found in response"
                        }
                        probes += EndpointProbeResult(target, code, contentType, note)
                        null
                    }
                }

                outcome.onSuccess { terminalResult ->
                    if (terminalResult != null) {
                        return@withContext terminalResult
                    }
                }.onFailure { err ->
                    probes += EndpointProbeResult(
                        url = target,
                        httpCode = null,
                        contentType = "",
                        note = err.localizedMessage ?: "Network error"
                    )
                }
            }

            val issueType = if (sawAuthChallenge) {
                AdminSyncIssueType.AUTH_REQUIRED_ON_BACKEND
            } else {
                AdminSyncIssueType.MISSING_READONLY_API
            }

            val summary = if (sawAuthChallenge) {
                "The menu link on $origin requires server permission (HTTP 401/403). Your admin panel remains untouched; you can continue using the app offline or add items directly in the Menu tab."
            } else {
                "Could not load a live menu feed from $origin right now. Website sync is optional — check your internet connection or tap Add Item below to use Studio & Poster Maker anytime."
            }

            AdminMenuSyncResult.ApiRequired(
                AdminSyncDiagnostic(
                    issueType = issueType,
                    summary = summary,
                    probedEndpoints = probes,
                    requiredBackendEndpoints = RECOMMENDED_ENDPOINTS
                )
            )
        }
}

object AdminMenuJsonParser {

    private val anyAdapter by lazy {
        Moshi.Builder().build().adapter(Any::class.java)
    }

    fun parseFromResponse(rawBody: String, origin: String): List<MenuItemEntity> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()

        // 1. Direct JSON object or array
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val parsed = parseJsonPayload(trimmed, origin)
            if (parsed.isNotEmpty()) return parsed
        }

        // 2. Embedded Next.js __NEXT_DATA__ or <script type="application/json"> in HTML
        val nextDataRegex = Regex(
            """<script[^>]*id="__NEXT_DATA__"[^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        nextDataRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { jsonStr ->
            val parsed = parseJsonPayload(jsonStr, origin)
            if (parsed.isNotEmpty()) return parsed
        }

        val jsonScriptRegex = Regex(
            """<script[^>]*type="application/json"[^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        jsonScriptRegex.findAll(trimmed).forEach { match ->
            val candidate = match.groupValues.getOrNull(1).orEmpty()
            val parsed = parseJsonPayload(candidate, origin)
            if (parsed.isNotEmpty()) return parsed
        }

        return emptyList()
    }

    fun parseJsonPayload(jsonText: String, origin: String): List<MenuItemEntity> {
        val trimmed = jsonText.trim()
        if (trimmed.isBlank()) return emptyList()

        return runCatching {
            val parsed = anyAdapter.fromJson(trimmed) ?: return emptyList()
            when (parsed) {
                is List<*> -> parseItemsList(parsed, fallbackCategory = null, origin = origin)
                is Map<*, *> -> extractFromMap(parsed, origin)
                else -> emptyList()
            }
        }.getOrDefault(emptyList())
    }

    private fun extractFromMap(obj: Map<*, *>, origin: String): List<MenuItemEntity> {
        val settingsMap = obj["settings"] as? Map<*, *>
        val defaultCurrency = settingsMap?.optNonBlank("currency", "currencySymbol") ?: "₹"

        val cats = obj["categories"] as? List<*>
        val categoryNameById = buildMap<String, String> {
            cats?.forEach { catAny ->
                val catObj = catAny as? Map<*, *> ?: return@forEach
                val id = catObj.optNonBlank("id", "_id", "categoryId") ?: return@forEach
                val name = catObj.optNonBlank("name", "title", "category") ?: return@forEach
                put(id, name)
            }
        }
        val categoryOrderById = buildMap<String, Int> {
            cats?.forEachIndexed { idx, catAny ->
                val catObj = catAny as? Map<*, *> ?: return@forEachIndexed
                val id = catObj.optNonBlank("id", "_id", "categoryId") ?: return@forEachIndexed
                val order = (catObj["order"] as? Number)?.toInt() ?: idx
                put(id, order)
            }
        }

        val listKeys = listOf("items", "menu", "menuItems", "products", "data", "dishes")
        for (key in listKeys) {
            val value = obj[key]
            if (value is List<*>) {
                val parsed = parseItemsList(
                    arr = value,
                    fallbackCategory = null,
                    categoryNameById = categoryNameById,
                    defaultCurrency = defaultCurrency,
                    origin = origin
                )
                if (parsed.isNotEmpty()) {
                    return if (categoryOrderById.isNotEmpty()) {
                        val catOrderByName = categoryNameById.entries.associate { (id, name) ->
                            name.lowercase() to (categoryOrderById[id] ?: Int.MAX_VALUE)
                        }
                        parsed.sortedBy { catOrderByName[it.category.lowercase()] ?: Int.MAX_VALUE }
                    } else {
                        parsed
                    }
                }
            }
            if (value is Map<*, *>) {
                val nested = extractFromMap(value, origin)
                if (nested.isNotEmpty()) return nested
            }
        }

        // Support category-grouped structure: { "categories": [ { "name": "Coffee", "items": [...] } ] }
        if (cats != null) {
            val grouped = mutableListOf<MenuItemEntity>()
            for (catAny in cats) {
                val catObj = catAny as? Map<*, *> ?: continue
                val catName = catObj.optNonBlank("name", "title", "category") ?: "Menu"
                val catItems = (catObj["items"] as? List<*>)
                    ?: (catObj["products"] as? List<*>)
                    ?: (catObj["menuItems"] as? List<*>)
                if (catItems != null) {
                    grouped += parseItemsList(
                        arr = catItems,
                        fallbackCategory = catName,
                        categoryNameById = categoryNameById,
                        defaultCurrency = defaultCurrency,
                        origin = origin
                    )
                }
            }
            if (grouped.isNotEmpty()) return grouped
        }

        // Next.js props -> pageProps traversal
        val props = obj["props"] as? Map<*, *>
        val pageProps = props?.get("pageProps") as? Map<*, *>
        if (pageProps != null) {
            val nested = extractFromMap(pageProps, origin)
            if (nested.isNotEmpty()) return nested
        }

        return emptyList()
    }

    private fun parseItemsList(
        arr: List<*>,
        fallbackCategory: String?,
        categoryNameById: Map<String, String> = emptyMap(),
        defaultCurrency: String = "₹",
        origin: String
    ): List<MenuItemEntity> {
        val results = mutableListOf<MenuItemEntity>()
        for (itemAny in arr) {
            val itemObj = itemAny as? Map<*, *> ?: continue
            val name = itemObj.optNonBlank("name", "title", "itemName", "productName") ?: continue
            val price = extractFormattedPrice(itemObj, defaultCurrency) ?: continue
            val categoryId = itemObj.optNonBlank("categoryId", "category_id")
            val category = itemObj.optNonBlank("category", "categoryName", "type", "group")
                ?: categoryId?.let { categoryNameById[it] }
                ?: fallbackCategory
                ?: "Menu"
            val description = itemObj.optNonBlank("description", "desc", "details", "subtitle").orEmpty()
            val rawId = itemObj.optNonBlank("id", "_id", "slug", "itemId")
                ?: "${category.lowercase()}_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
            val rawImage = itemObj.optNonBlank("imageUrl", "image_url", "image", "photo", "photoUrl", "thumbnail", "img").orEmpty()
            val safeImageUrl = resolveSafeImageUrl(rawImage, origin)
            val isAvailable = when {
                itemObj.containsKey("isAvailable") -> (itemObj["isAvailable"] as? Boolean) ?: true
                itemObj.containsKey("available") -> (itemObj["available"] as? Boolean) ?: true
                itemObj.containsKey("inStock") -> (itemObj["inStock"] as? Boolean) ?: true
                else -> true
            }

            results += MenuItemEntity(
                name = name,
                category = category,
                description = description,
                price = price,
                imageUrl = safeImageUrl,
                sourceId = rawId,
                isAvailable = isAvailable
            )
        }
        return results
    }

    private fun extractFormattedPrice(obj: Map<*, *>, defaultCurrency: String = "₹"): String? {
        val keys = listOf("price", "amount", "cost", "rate")
        for (key in keys) {
            val raw = obj[key] ?: continue
            when (raw) {
                is Number -> {
                    val d = raw.toDouble()
                    if (d <= 0.0) continue
                    val formattedNum = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
                    val currency = obj.optNonBlank("currencySymbol", "currency") ?: defaultCurrency
                    val prefix = if (currency.equals("INR", ignoreCase = true)) "₹" else currency
                    return "$prefix$formattedNum"
                }
                is String -> {
                    val clean = raw.trim()
                    if (clean.isNotEmpty()) {
                        val prefix = if (defaultCurrency.equals("INR", ignoreCase = true)) "₹" else defaultCurrency
                        return if (clean.all { it.isDigit() || it == '.' }) "$prefix$clean" else clean
                    }
                }
            }
        }
        return null
    }

    internal fun resolveSafeImageUrl(rawImage: String, origin: String): String {
        val trimmed = rawImage.trim()
        if (trimmed.isBlank()) return ""
        val candidate = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "${origin.trimEnd('/')}$trimmed"
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("javascript:", ignoreCase = true) ||
                trimmed.startsWith("data:", ignoreCase = true) -> return ""
            !trimmed.contains(":") -> "${origin.trimEnd('/')}/$trimmed"
            else -> return ""
        }
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return ""
        if (!uri.scheme.equals("https", ignoreCase = true)) return ""
        val host = uri.host?.lowercase() ?: return ""
        if (AdminMenuSyncClient.isBlockedHost(host)) return ""
        return candidate
    }

    private fun Map<*, *>.optNonBlank(vararg keys: String): String? {
        for (key in keys) {
            val raw = this[key] ?: continue
            val value = raw.toString().trim()
            if (value.isNotEmpty() && !value.equals("null", ignoreCase = true)) {
                return value
            }
        }
        return null
    }
}
