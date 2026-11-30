package com.example.meta

import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import java.security.SecureRandom

sealed interface MetaOAuthCallbackResult {
    data class Success(
        val accessToken: String,
        val expiresInSeconds: Long?,
        val state: String?
    ) : MetaOAuthCallbackResult

    data class Error(val message: String) : MetaOAuthCallbackResult
}

object MetaOAuthHelper {
    const val META_INTEGRATION_ENABLED = false

    const val REDIRECT_SCHEME = "magicbrew"
    const val REDIRECT_HOST = "meta-callback"
    const val REDIRECT_URI = "$REDIRECT_SCHEME://$REDIRECT_HOST"

    private const val PLACEHOLDER_APP_ID = "YOUR_META_APP_ID"
    private const val GRAPH_OAUTH_BASE = "https://www.facebook.com/v21.0/dialog/oauth"

    val REQUIRED_SCOPES = listOf(
        "pages_show_list",
        "pages_read_engagement",
        "pages_manage_posts",
        "instagram_basic",
        "instagram_manage_insights"
    )

    private fun readConfiguredAppId(): String {
        return runCatching {
            val field = BuildConfig::class.java.getField("META_APP_ID")
            (field.get(null) as? String)?.trim().orEmpty()
        }.getOrDefault("")
    }

    fun isAppIdConfigured(): Boolean {
        val id = readConfiguredAppId()
        return id.isNotEmpty() && id != PLACEHOLDER_APP_ID
    }

    fun isIntegrationEnabled(): Boolean = META_INTEGRATION_ENABLED && isAppIdConfigured()

    fun generateCsrfState(): String {
        val bytes = ByteArray(24)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun buildOAuthUri(state: String): Uri {
        val appId = readConfiguredAppId()
        return Uri.parse(GRAPH_OAUTH_BASE).buildUpon()
            .appendQueryParameter("client_id", appId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_type", "token")
            .appendQueryParameter("scope", REQUIRED_SCOPES.joinToString(","))
            .appendQueryParameter("state", state)
            .build()
    }

    fun isMetaCallbackUri(uri: Uri?): Boolean {
        if (uri == null) return false
        return uri.scheme.equals(REDIRECT_SCHEME, ignoreCase = true) &&
            uri.host.equals(REDIRECT_HOST, ignoreCase = true)
    }

    fun parseCallbackUri(uri: Uri): MetaOAuthCallbackResult {
        val params = linkedMapOf<String, String>()

        // Parse fragment parameters (implicit OAuth flow: #access_token=...&state=...)
        uri.fragment?.takeIf { it.isNotBlank() }?.let { fragment ->
            fragment.split("&").forEach { pair ->
                val parts = pair.split("=", limit = 2)
                if (parts.size == 2) {
                    params[Uri.decode(parts[0])] = Uri.decode(parts[1])
                }
            }
        }

        // Also include query parameters (errors or alternative response formats)
        for (name in uri.queryParameterNames) {
            uri.getQueryParameter(name)?.let { value ->
                params.putIfAbsent(name, value)
            }
        }

        val error = params["error"]
        if (!error.isNullOrBlank()) {
            val desc = params["error_description"] ?: params["error_reason"] ?: error
            return MetaOAuthCallbackResult.Error(desc)
        }

        val accessToken = params["access_token"]
        if (accessToken.isNullOrBlank()) {
            return MetaOAuthCallbackResult.Error("Meta authorization did not return an access token.")
        }

        val expiresIn = params["expires_in"]?.toLongOrNull()
        val state = params["state"]
        return MetaOAuthCallbackResult.Success(
            accessToken = accessToken,
            expiresInSeconds = expiresIn,
            state = state
        )
    }
}
