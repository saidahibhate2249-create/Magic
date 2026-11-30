package com.example.meta

import android.graphics.Bitmap
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class MetaRepository(
    private val preferences: MetaAccountPreferences
) {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val api: MetaGraphApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://graph.facebook.com/v21.0/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MetaGraphApi::class.java)
    }

    val connectionState = preferences.connectionState

    suspend fun createPendingOAuthState(): String {
        val state = MetaOAuthHelper.generateCsrfState()
        preferences.savePendingOAuthState(state)
        return state
    }

    suspend fun completeOAuthAndSync(
        accessToken: String,
        expiresInSeconds: Long?,
        returnedState: String?
    ): Result<MetaConnectionState> = withContext(Dispatchers.IO) {
        runCatching {
            val expectedState = preferences.consumePendingOAuthState()
            if (expectedState.isNullOrBlank() || returnedState != expectedState) {
                error("OAuth security state verification failed. Please retry connecting your Meta account.")
            }

            syncAccountWithToken(
                accessToken = accessToken,
                expiresAtMillis = expiresInSeconds?.let { System.currentTimeMillis() + it * 1000L },
                preferredPageId = null
            )
        }
    }

    suspend fun refreshAccount(current: MetaConnectionState): Result<MetaConnectionState> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!current.isConnected) {
                    error("No Meta account is currently connected.")
                }
                syncAccountWithToken(
                    accessToken = current.userToken,
                    expiresAtMillis = current.tokenExpiresAtMillis,
                    preferredPageId = current.selectedPageId
                )
            }
        }

    private suspend fun syncAccountWithToken(
        accessToken: String,
        expiresAtMillis: Long?,
        preferredPageId: String?
    ): MetaConnectionState {
        val bearer = "Bearer $accessToken"
        val me = try {
            api.getMe(bearer)
        } catch (e: HttpException) {
            throw IllegalStateException(parseGraphErrorMessage(e), e)
        }

        val pagesResp = try {
            api.getManagedPages(bearer)
        } catch (e: HttpException) {
            throw IllegalStateException(parseGraphErrorMessage(e), e)
        }

        val mappedPages = pagesResp.data.map { page ->
            val ig = page.instagramBusinessAccount?.let { igDto ->
                MetaInstagramAccount(
                    id = igDto.id,
                    username = igDto.username ?: igDto.name ?: "instagram",
                    name = igDto.name,
                    profilePictureUrl = igDto.profilePictureUrl,
                    followersCount = igDto.followersCount ?: 0,
                    mediaCount = igDto.mediaCount ?: 0
                )
            }
            MetaPageAccount(
                id = page.id,
                name = page.name,
                category = page.category.orEmpty(),
                accessToken = page.accessToken.orEmpty(),
                pictureUrl = page.picture?.data?.url,
                fanCount = page.fanCount ?: 0,
                followersCount = page.followersCount ?: 0,
                instagramAccount = ig
            )
        }

        val chosenPageId = preferredPageId
            ?.takeIf { id -> mappedPages.any { it.id == id } }
            ?: mappedPages.firstOrNull()?.id

        val newState = MetaConnectionState(
            userToken = accessToken,
            userProfile = MetaUserProfile(
                id = me.id,
                name = me.name,
                pictureUrl = me.picture?.data?.url
            ),
            pages = mappedPages,
            selectedPageId = chosenPageId,
            tokenExpiresAtMillis = expiresAtMillis,
            lastSyncedAtMillis = System.currentTimeMillis()
        )
        preferences.saveConnectionState(newState)
        return newState
    }

    suspend fun selectPage(pageId: String) {
        preferences.updateSelectedPage(pageId)
    }

    suspend fun disconnect() {
        preferences.clearConnection()
    }

    suspend fun fetchLiveInsights(page: MetaPageAccount): Result<MetaLiveInsights> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pageBearer = "Bearer ${page.accessToken}"
                val ig = page.instagramAccount
                var reachSum: Int? = null
                var recentMedia: List<MetaIgMediaItem> = emptyList()

                if (ig != null && page.accessToken.isNotBlank()) {
                    reachSum = runCatching {
                        val insights = api.getIgInsights(ig.id, pageBearer)
                        insights.data.firstOrNull { it.name == "reach" }
                            ?.values
                            ?.sumOf { it.value ?: 0 }
                    }.getOrNull()

                    recentMedia = runCatching {
                        api.getIgRecentMedia(ig.id, pageBearer).data.map { dto ->
                            MetaIgMediaItem(
                                id = dto.id,
                                caption = dto.caption.orEmpty(),
                                likeCount = dto.likeCount ?: 0,
                                commentsCount = dto.commentsCount ?: 0,
                                timestamp = dto.timestamp.orEmpty(),
                                mediaType = dto.mediaType ?: "IMAGE",
                                permalink = dto.permalink
                            )
                        }
                    }.getOrDefault(emptyList())
                }

                MetaLiveInsights(
                    pageName = page.name,
                    pageFans = page.fanCount,
                    pageFollowers = page.followersCount,
                    igUsername = ig?.username,
                    igFollowers = ig?.followersCount ?: 0,
                    igMediaCount = ig?.mediaCount ?: 0,
                    igReachRecent = reachSum,
                    recentMedia = recentMedia
                )
            }
        }

    suspend fun publishTextToFacebookPage(
        page: MetaPageAccount,
        message: String
    ): Result<MetaPublishResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (page.accessToken.isBlank()) {
                error("Missing Page access token for ${page.name}. Try reconnecting your Meta account.")
            }
            val resp = try {
                api.publishPageFeedPost(
                    pageId = page.id,
                    bearerToken = "Bearer ${page.accessToken}",
                    message = message
                )
            } catch (e: HttpException) {
                throw IllegalStateException(parseGraphErrorMessage(e), e)
            }
            MetaPublishResult(
                postId = resp.id ?: resp.postId ?: page.id,
                targetName = page.name
            )
        }
    }

    suspend fun publishPosterToFacebookPage(
        page: MetaPageAccount,
        bitmap: Bitmap,
        caption: String
    ): Result<MetaPublishResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (page.accessToken.isBlank()) {
                error("Missing Page access token for ${page.name}. Try reconnecting your Meta account.")
            }
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            val bytes = stream.toByteArray()
            val imageBody = bytes.toRequestBody("image/png".toMediaType())
            val part = MultipartBody.Part.createFormData(
                name = "source",
                filename = "magic_brew_poster_${System.currentTimeMillis()}.png",
                body = imageBody
            )
            val captionBody = caption.toRequestBody("text/plain".toMediaType())

            val resp = try {
                api.publishPagePhoto(
                    pageId = page.id,
                    bearerToken = "Bearer ${page.accessToken}",
                    source = part,
                    caption = captionBody
                )
            } catch (e: HttpException) {
                throw IllegalStateException(parseGraphErrorMessage(e), e)
            }
            MetaPublishResult(
                postId = resp.postId ?: resp.id ?: page.id,
                targetName = page.name
            )
        }
    }

    private fun parseGraphErrorMessage(e: HttpException): String {
        val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        if (!raw.isNullOrBlank()) {
            val match = Regex(""""message"\s*:\s*"([^"]+)"""").find(raw)
            if (match != null) {
                return "Meta API error (${e.code()}): ${match.groupValues[1]}"
            }
        }
        return "Meta API request failed (HTTP ${e.code()})."
    }
}
