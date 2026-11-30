package com.example.meta

data class MetaUserProfile(
    val id: String,
    val name: String,
    val pictureUrl: String? = null
)

data class MetaInstagramAccount(
    val id: String,
    val username: String,
    val name: String? = null,
    val profilePictureUrl: String? = null,
    val followersCount: Int = 0,
    val mediaCount: Int = 0
)

data class MetaPageAccount(
    val id: String,
    val name: String,
    val category: String = "",
    val accessToken: String = "",
    val pictureUrl: String? = null,
    val fanCount: Int = 0,
    val followersCount: Int = 0,
    val instagramAccount: MetaInstagramAccount? = null
)

data class MetaConnectionState(
    val userToken: String = "",
    val userProfile: MetaUserProfile? = null,
    val pages: List<MetaPageAccount> = emptyList(),
    val selectedPageId: String? = null,
    val tokenExpiresAtMillis: Long? = null,
    val lastSyncedAtMillis: Long = 0L
) {
    val isConnected: Boolean
        get() = userToken.isNotBlank() && userProfile != null

    val selectedPage: MetaPageAccount?
        get() = pages.firstOrNull { it.id == selectedPageId } ?: pages.firstOrNull()
}

data class MetaIgMediaItem(
    val id: String,
    val caption: String,
    val likeCount: Int,
    val commentsCount: Int,
    val timestamp: String,
    val mediaType: String,
    val permalink: String? = null
)

data class MetaLiveInsights(
    val pageName: String,
    val pageFans: Int,
    val pageFollowers: Int,
    val igUsername: String? = null,
    val igFollowers: Int = 0,
    val igMediaCount: Int = 0,
    val igReachRecent: Int? = null,
    val recentMedia: List<MetaIgMediaItem> = emptyList(),
    val syncedAtMillis: Long = System.currentTimeMillis()
)

data class MetaPublishResult(
    val postId: String,
    val targetName: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
