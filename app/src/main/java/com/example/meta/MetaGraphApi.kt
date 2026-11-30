package com.example.meta

import com.squareup.moshi.Json
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

data class GraphPictureDataDto(
    val url: String? = null
)

data class GraphPictureDto(
    val data: GraphPictureDataDto? = null
)

data class GraphUserDto(
    val id: String,
    val name: String,
    val picture: GraphPictureDto? = null
)

data class GraphIgAccountDto(
    val id: String,
    val username: String? = null,
    val name: String? = null,
    @Json(name = "profile_picture_url") val profilePictureUrl: String? = null,
    @Json(name = "followers_count") val followersCount: Int? = null,
    @Json(name = "media_count") val mediaCount: Int? = null
)

data class GraphPageDto(
    val id: String,
    val name: String,
    val category: String? = null,
    @Json(name = "access_token") val accessToken: String? = null,
    val picture: GraphPictureDto? = null,
    @Json(name = "fan_count") val fanCount: Int? = null,
    @Json(name = "followers_count") val followersCount: Int? = null,
    @Json(name = "instagram_business_account") val instagramBusinessAccount: GraphIgAccountDto? = null
)

data class GraphPagesResponseDto(
    val data: List<GraphPageDto> = emptyList()
)

data class GraphInsightValueDto(
    val value: Int? = null
)

data class GraphInsightMetricDto(
    val name: String,
    val values: List<GraphInsightValueDto> = emptyList()
)

data class GraphInsightsResponseDto(
    val data: List<GraphInsightMetricDto> = emptyList()
)

data class GraphIgMediaDto(
    val id: String,
    val caption: String? = null,
    @Json(name = "like_count") val likeCount: Int? = null,
    @Json(name = "comments_count") val commentsCount: Int? = null,
    val timestamp: String? = null,
    @Json(name = "media_type") val mediaType: String? = null,
    val permalink: String? = null
)

data class GraphIgMediaListResponseDto(
    val data: List<GraphIgMediaDto> = emptyList()
)

data class GraphPublishResponseDto(
    val id: String? = null,
    @Json(name = "post_id") val postId: String? = null
)

interface MetaGraphApi {

    @GET("me")
    suspend fun getMe(
        @Header("Authorization") bearerToken: String,
        @Query("fields") fields: String = "id,name,picture.type(large)"
    ): GraphUserDto

    @GET("me/accounts")
    suspend fun getManagedPages(
        @Header("Authorization") bearerToken: String,
        @Query("fields") fields: String =
            "id,name,category,access_token,picture{url},fan_count,followers_count,instagram_business_account{id,username,name,profile_picture_url,followers_count,media_count}"
    ): GraphPagesResponseDto

    @FormUrlEncoded
    @POST("{pageId}/feed")
    suspend fun publishPageFeedPost(
        @Path("pageId") pageId: String,
        @Header("Authorization") bearerToken: String,
        @Field("message") message: String
    ): GraphPublishResponseDto

    @Multipart
    @POST("{pageId}/photos")
    suspend fun publishPagePhoto(
        @Path("pageId") pageId: String,
        @Header("Authorization") bearerToken: String,
        @Part source: MultipartBody.Part,
        @Part("caption") caption: RequestBody
    ): GraphPublishResponseDto

    @GET("{igUserId}/insights")
    suspend fun getIgInsights(
        @Path("igUserId") igUserId: String,
        @Header("Authorization") bearerToken: String,
        @Query("metric") metric: String = "reach",
        @Query("period") period: String = "day"
    ): GraphInsightsResponseDto

    @GET("{igUserId}/media")
    suspend fun getIgRecentMedia(
        @Path("igUserId") igUserId: String,
        @Header("Authorization") bearerToken: String,
        @Query("fields") fields: String = "id,caption,like_count,comments_count,timestamp,media_type,permalink",
        @Query("limit") limit: Int = 8
    ): GraphIgMediaListResponseDto
}
