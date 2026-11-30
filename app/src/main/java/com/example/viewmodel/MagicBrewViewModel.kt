package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AnalyticsAiInsight
import com.example.ai.MagicBrewAiService
import com.example.ai.MyCommandAiOutput
import com.example.ai.PosterAiCopy
import com.example.ai.StudioAiOutput
import com.example.data.AdminMenuSyncClient
import com.example.data.AdminMenuSyncResult
import com.example.data.AdminSyncDiagnostic
import com.example.data.AdminSyncIssueType
import com.example.data.CalendarEntity
import com.example.data.BrandCustomizationPreferences
import com.example.data.DraftEntity
import com.example.data.DraftRepository
import com.example.data.LanguagePreferences
import com.example.data.MagicBrewDatabase
import com.example.data.MenuItemEntity
import com.example.data.MenuRepository
import com.example.data.MenuSyncConfig
import com.example.data.MenuSyncPreferences
import com.example.data.SampleAnalyticsData
import com.example.data.StudioContentPreferences
import com.example.data.SavedStudioContent
import com.example.meta.MetaAccountPreferences
import com.example.meta.MetaConnectionState
import com.example.meta.MetaLiveInsights
import com.example.meta.MetaOAuthCallbackResult
import com.example.meta.MetaOAuthHelper
import com.example.meta.MetaPublishResult
import com.example.meta.MetaRepository
import com.example.model.AppLanguage
import com.example.model.BrandCustomization
import com.example.model.ContentTone
import com.example.model.PosterTemplate
import com.example.model.VideoStoryboardAiOutput
import com.example.model.StudioToolType
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val TAG = "MagicBrewViewModel"
private const val AUTO_SYNC_COOLDOWN_MS = 60_000L

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class StudioFormState(
    val activeTool: StudioToolType = StudioToolType.SOCIAL_POST,
    val selectedMenuItemId: Long? = null,
    val selectedCategoryName: String = "",
    val productName: String = "",
    val productDescription: String = "",
    val productImageUrl: String = "",
    val price: String = "",
    val offer: String = "",
    val tone: ContentTone = ContentTone.WARM_INVITING,
    val editableOutput: String = "",
    val editableTitle: String = "",
    val quickTags: List<String> = emptyList(),
    val bestTimeHint: String = "",
    val suggestedPosterHeadline: String = ""
)

data class PosterState(
    val template: PosterTemplate = PosterTemplate.VELVET_GOLD,
    val selectedMenuItemId: Long? = null,
    val categoryName: String = "",
    val productName: String = "",
    val productDescription: String = "",
    val imageUrl: String = "",
    val price: String = "",
    val offerBadge: String = "",
    val headline: String = "",
    val subheadline: String = "",
    val footerCta: String = "Visit Magic Brew Cafe & More"
)

class MagicBrewViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = MagicBrewAiService()
    private val database = MagicBrewDatabase.getInstance(application)
    private val repository = DraftRepository(database.magicBrewDao())
    private val menuRepository = MenuRepository(database.magicBrewDao())
    private val menuSyncPrefs = MenuSyncPreferences(application)
    private val languagePrefs = LanguagePreferences(application)
    private val studioContentPrefs = StudioContentPreferences(application)
    private val brandCustomizationPrefs = BrandCustomizationPreferences(application)
    private val metaRepository = MetaRepository(MetaAccountPreferences(application))

    private var lastAutoSyncAttemptAt: Long = 0L

    val brandCustomization: StateFlow<BrandCustomization> = brandCustomizationPrefs.customization
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrandCustomization())

    val selectedLanguage: StateFlow<AppLanguage> = languagePrefs.selectedLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH)

    val drafts: StateFlow<List<DraftEntity>> = repository.allDrafts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarItems: StateFlow<List<CalendarEntity>> = repository.calendarItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val menuItems: StateFlow<List<MenuItemEntity>> = menuRepository.allMenuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val menuSyncConfig: StateFlow<MenuSyncConfig> = menuSyncPrefs.config
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MenuSyncConfig())

    val metaState: StateFlow<MetaConnectionState> = metaRepository.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MetaConnectionState())

    private val _studioForm = MutableStateFlow(StudioFormState())
    val studioForm: StateFlow<StudioFormState> = _studioForm.asStateFlow()

    private val _studioAiState = MutableStateFlow<AiTaskState<StudioAiOutput>>(AiTaskState.Idle)
    val studioAiState: StateFlow<AiTaskState<StudioAiOutput>> = _studioAiState.asStateFlow()

    private val _posterState = MutableStateFlow(PosterState())
    val posterState: StateFlow<PosterState> = _posterState.asStateFlow()

    private val _posterAiState = MutableStateFlow<AiTaskState<PosterAiCopy>>(AiTaskState.Idle)
    val posterAiState: StateFlow<AiTaskState<PosterAiCopy>> = _posterAiState.asStateFlow()

    private val _calendarAiState = MutableStateFlow<AiTaskState<Unit>>(AiTaskState.Idle)
    val calendarAiState: StateFlow<AiTaskState<Unit>> = _calendarAiState.asStateFlow()

    private val _analyticsAiState = MutableStateFlow<AiTaskState<AnalyticsAiInsight>>(AiTaskState.Idle)
    val analyticsAiState: StateFlow<AiTaskState<AnalyticsAiInsight>> = _analyticsAiState.asStateFlow()

    private val _menuSyncState = MutableStateFlow<AiTaskState<Int>>(AiTaskState.Idle)
    val menuSyncState: StateFlow<AiTaskState<Int>> = _menuSyncState.asStateFlow()

    private val _adminSyncDiagnostic = MutableStateFlow<AdminSyncDiagnostic?>(null)
    val adminSyncDiagnostic: StateFlow<AdminSyncDiagnostic?> = _adminSyncDiagnostic.asStateFlow()

    private val _metaSyncState = MutableStateFlow<AiTaskState<Unit>>(AiTaskState.Idle)
    val metaSyncState: StateFlow<AiTaskState<Unit>> = _metaSyncState.asStateFlow()

    private val _metaInsightsState = MutableStateFlow<AiTaskState<MetaLiveInsights>>(AiTaskState.Idle)
    val metaInsightsState: StateFlow<AiTaskState<MetaLiveInsights>> = _metaInsightsState.asStateFlow()

    private val _metaPublishState = MutableStateFlow<AiTaskState<MetaPublishResult>>(AiTaskState.Idle)
    val metaPublishState: StateFlow<AiTaskState<MetaPublishResult>> = _metaPublishState.asStateFlow()

    private val _myCommandText = MutableStateFlow("")
    val myCommandText: StateFlow<String> = _myCommandText.asStateFlow()

    private val _selectedMyCommandPosterSize = MutableStateFlow("Instagram Square (1:1)")
    val selectedMyCommandPosterSize: StateFlow<String> = _selectedMyCommandPosterSize.asStateFlow()

    private val _myCommandReferenceImageUri = MutableStateFlow<Uri?>(null)
    val myCommandReferenceImageUri: StateFlow<Uri?> = _myCommandReferenceImageUri.asStateFlow()

    private val _myCommandExactText = MutableStateFlow("")
    val myCommandExactText: StateFlow<String> = _myCommandExactText.asStateFlow()

    private val _myCommandAiState = MutableStateFlow<AiTaskState<MyCommandAiOutput>>(AiTaskState.Idle)
    val myCommandAiState: StateFlow<AiTaskState<MyCommandAiOutput>> = _myCommandAiState.asStateFlow()

    private val _videoTopic = MutableStateFlow("")
    val videoTopic: StateFlow<String> = _videoTopic.asStateFlow()

    private val _videoStyle = MutableStateFlow("Product Showcase (15s)")
    val videoStyle: StateFlow<String> = _videoStyle.asStateFlow()

    private val _videoDuration = MutableStateFlow("15s")
    val videoDuration: StateFlow<String> = _videoDuration.asStateFlow()

    private val _videoAiState = MutableStateFlow<AiTaskState<VideoStoryboardAiOutput>>(AiTaskState.Idle)
    val videoAiState: StateFlow<AiTaskState<VideoStoryboardAiOutput>> = _videoAiState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            menuItems.collect { items ->
                if (items.isNotEmpty()) {
                    val studioMatch = _studioForm.value.selectedMenuItemId?.let { id ->
                        items.firstOrNull { it.id == id }
                    } ?: items.firstOrNull {
                        it.name.equals(_studioForm.value.productName, ignoreCase = true)
                    }
                    if (studioMatch != null) {
                        selectMenuItemForStudio(studioMatch)
                    } else if (_studioForm.value.productName.isBlank()) {
                        selectMenuItemForStudio(items.first())
                    }

                    val posterMatch = _posterState.value.selectedMenuItemId?.let { id ->
                        items.firstOrNull { it.id == id }
                    } ?: items.firstOrNull {
                        it.name.equals(_posterState.value.productName, ignoreCase = true)
                    }
                    if (posterMatch != null) {
                        selectMenuItemForPoster(posterMatch)
                    } else if (_posterState.value.productName.isBlank()) {
                        selectMenuItemForPoster(items.first())
                    }
                }
            }
        }

        // Attempt automatic read-only admin sync on app startup if enabled
        viewModelScope.launch {
            val cfg = menuSyncPrefs.config.first()
            if (cfg.autoSyncEnabled) {
                syncMenuFromAdminInternal(baseUrl = cfg.baseUrl, silent = true)
            }
        }

        // Restore last generated marketing content locally
        viewModelScope.launch {
            studioContentPrefs.savedContent.collect { saved ->
                if (saved.editableOutput.isNotBlank() && _studioForm.value.editableOutput.isBlank()) {
                    val tool = StudioToolType.entries.firstOrNull { it.id == saved.toolId } ?: StudioToolType.SOCIAL_POST
                    _studioForm.update {
                        it.copy(
                            activeTool = tool,
                            productName = saved.productName.ifBlank { it.productName },
                            price = saved.price.ifBlank { it.price },
                            offer = saved.offer.ifBlank { it.offer },
                            editableTitle = saved.editableTitle,
                            editableOutput = saved.editableOutput
                        )
                    }
                }
            }
        }
    }

    fun onAppForeground() {
        val now = System.currentTimeMillis()
        if (now - lastAutoSyncAttemptAt < AUTO_SYNC_COOLDOWN_MS) return
        viewModelScope.launch {
            val cfg = menuSyncPrefs.config.first()
            if (cfg.autoSyncEnabled) {
                syncMenuFromAdminInternal(baseUrl = cfg.baseUrl, silent = true)
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            languagePrefs.setLanguage(language)
        }
    }

    // Read-Only Admin Panel Menu Sync & Local Cache Management
    fun dismissSyncDiagnostic() {
        _adminSyncDiagnostic.value = null
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            menuSyncPrefs.setAutoSyncEnabled(enabled)
            if (enabled) {
                val cfg = menuSyncPrefs.config.first()
                syncMenuFromAdminInternal(baseUrl = cfg.baseUrl, silent = true)
            } else {
                _adminSyncDiagnostic.value = null
            }
        }
    }

    fun updateAdminSyncBaseUrl(rawUrl: String) {
        val sanitized = AdminMenuSyncClient.sanitizePublicHttpsUrl(rawUrl)
        if (sanitized == null) {
            showMessage("Enter a valid public HTTPS endpoint URL (e.g., https://magicbrew.vercel.app).")
            return
        }
        viewModelScope.launch {
            menuSyncPrefs.setBaseUrl(sanitized)
            showMessage("Sync endpoint updated. Checking menu feed...")
            syncMenuFromAdminInternal(baseUrl = sanitized, silent = false)
        }
    }

    fun syncMenuFromAdmin(silent: Boolean = false) {
        viewModelScope.launch {
            val cfg = menuSyncPrefs.config.first()
            syncMenuFromAdminInternal(baseUrl = cfg.baseUrl, silent = silent)
        }
    }

    private suspend fun fetchOptionalAppCheckToken(): String? {
        return withTimeoutOrNull(2_500L) {
            runCatching {
                suspendCancellableCoroutine { cont ->
                    FirebaseAppCheck.getInstance().getAppCheckToken(false)
                        .addOnSuccessListener { result ->
                            if (cont.isActive) cont.resume(result.token)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }.getOrNull()
        }
    }

    private suspend fun syncMenuFromAdminInternal(baseUrl: String, silent: Boolean) {
        if (_menuSyncState.value is AiTaskState.Loading) return
        lastAutoSyncAttemptAt = System.currentTimeMillis()
        _menuSyncState.value = AiTaskState.Loading
        try {
            val appCheckToken = fetchOptionalAppCheckToken()
            when (val result = AdminMenuSyncClient.fetchReadOnlyMenu(baseUrl, appCheckToken = appCheckToken)) {
                is AdminMenuSyncResult.Success -> {
                    menuRepository.replaceSyncedMenu(result.items)
                    _adminSyncDiagnostic.value = null
                    menuSyncPrefs.recordSyncSuccess(
                        itemCount = result.items.size,
                        message = "Synced ${result.items.size} items from ${result.sourceUrl}"
                    )
                    _menuSyncState.value = AiTaskState.Success(result.items.size)
                    if (!silent) {
                        showMessage("Synced ${result.items.size} real items from Magic Brew Admin!")
                    }
                }
                is AdminMenuSyncResult.ApiRequired -> {
                    menuSyncPrefs.recordSyncDiagnostic(result.diagnostic.summary)
                    _menuSyncState.value = if (silent) {
                        AiTaskState.Idle
                    } else {
                        _adminSyncDiagnostic.value = result.diagnostic
                        AiTaskState.Error(result.diagnostic.summary)
                    }
                    if (!silent) {
                        val toast = when (result.diagnostic.issueType) {
                            AdminSyncIssueType.UNREACHABLE_OR_INVALID_URL ->
                                "Enter a valid public HTTPS website link."
                            else ->
                                "Website sync is optional — you can add items manually or try again later."
                        }
                        showMessage(toast)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Admin menu sync failed", e)
            val msg = e.localizedMessage ?: "Unable to connect to Magic Brew Admin backend."
            _menuSyncState.value = AiTaskState.Error(msg)
            menuSyncPrefs.recordSyncDiagnostic(msg)
            if (!silent) {
                showMessage(msg)
            }
        }
    }

    fun addMenuItem(
        name: String,
        category: String,
        description: String,
        price: String,
        imageUrl: String = ""
    ) {
        val cleanName = name.trim()
        val cleanPrice = price.trim()
        val cleanCategory = category.trim().ifBlank { "Menu" }
        val cleanDescription = description.trim()
        val cleanImage = if (imageUrl.isBlank()) {
            ""
        } else {
            AdminMenuSyncClient.sanitizePublicHttpsUrl(imageUrl) ?: ""
        }
        if (cleanName.isBlank() || cleanPrice.isBlank()) {
            showMessage("Please enter both item name and price.")
            return
        }
        viewModelScope.launch {
            val newId = menuRepository.addMenuItem(
                MenuItemEntity(
                    name = cleanName,
                    category = cleanCategory,
                    description = cleanDescription,
                    price = cleanPrice,
                    imageUrl = cleanImage
                )
            )
            val created = MenuItemEntity(
                id = newId,
                name = cleanName,
                category = cleanCategory,
                description = cleanDescription,
                price = cleanPrice,
                imageUrl = cleanImage
            )
            if (_studioForm.value.productName.isBlank()) {
                selectMenuItemForStudio(created)
            }
            if (_posterState.value.productName.isBlank()) {
                selectMenuItemForPoster(created)
            }
            showMessage("Added \"$cleanName\" locally.")
        }
    }

    fun updateMenuItem(item: MenuItemEntity) {
        val cleanName = item.name.trim()
        val cleanPrice = item.price.trim()
        if (cleanName.isBlank() || cleanPrice.isBlank()) {
            showMessage("Item name and price cannot be empty.")
            return
        }
        val cleanImage = if (item.imageUrl.isBlank()) {
            ""
        } else {
            AdminMenuSyncClient.sanitizePublicHttpsUrl(item.imageUrl) ?: ""
        }
        val updated = item.copy(
            name = cleanName,
            category = item.category.trim().ifBlank { "Menu" },
            description = item.description.trim(),
            price = cleanPrice,
            imageUrl = cleanImage,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            menuRepository.updateMenuItem(updated)
            if (_studioForm.value.selectedMenuItemId == updated.id) {
                selectMenuItemForStudio(updated)
            }
            if (_posterState.value.selectedMenuItemId == updated.id) {
                selectMenuItemForPoster(updated)
            }
            showMessage("Updated \"${updated.name}\" locally.")
        }
    }

    fun deleteMenuItem(id: Long) {
        viewModelScope.launch {
            menuRepository.deleteMenuItem(id)
            if (_studioForm.value.selectedMenuItemId == id) {
                _studioForm.update { it.copy(selectedMenuItemId = null) }
            }
            if (_posterState.value.selectedMenuItemId == id) {
                _posterState.update { it.copy(selectedMenuItemId = null) }
            }
            showMessage("Removed item from local app cache (admin data unchanged).")
        }
    }

    // Meta OAuth & Graph API Actions
    fun isMetaAppConfigured(): Boolean = MetaOAuthHelper.isAppIdConfigured()

    fun isMetaIntegrationEnabled(): Boolean = MetaOAuthHelper.isIntegrationEnabled()

    suspend fun buildMetaOAuthLaunchIntent(): Intent? {
        if (!MetaOAuthHelper.isIntegrationEnabled()) {
            return null
        }
        val state = metaRepository.createPendingOAuthState()
        val authUri = MetaOAuthHelper.buildOAuthUri(state)
        return Intent(Intent.ACTION_VIEW, authUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
    }

    fun handleMetaOAuthRedirect(uri: Uri?) {
        if (!MetaOAuthHelper.isIntegrationEnabled()) return
        if (!MetaOAuthHelper.isMetaCallbackUri(uri) || uri == null) return
        when (val parsed = MetaOAuthHelper.parseCallbackUri(uri)) {
            is MetaOAuthCallbackResult.Error -> {
                _metaSyncState.value = AiTaskState.Error(parsed.message)
                showMessage("Meta sign-in cancelled or failed: ${parsed.message}")
            }
            is MetaOAuthCallbackResult.Success -> {
                viewModelScope.launch {
                    _metaSyncState.value = AiTaskState.Loading
                    metaRepository.completeOAuthAndSync(
                        accessToken = parsed.accessToken,
                        expiresInSeconds = parsed.expiresInSeconds,
                        returnedState = parsed.state
                    ).onSuccess { newState ->
                        _metaSyncState.value = AiTaskState.Success(Unit)
                        val targetName = newState.selectedPage?.name ?: newState.userProfile?.name ?: "Meta"
                        showMessage("Connected to Meta: $targetName")
                        newState.selectedPage?.let { refreshMetaInsightsForPage(it) }
                    }.onFailure { err ->
                        Log.e(TAG, "Meta OAuth sync failed", err)
                        val msg = err.localizedMessage ?: "Failed to connect Meta account."
                        _metaSyncState.value = AiTaskState.Error(msg)
                        showMessage(msg)
                    }
                }
            }
        }
    }

    fun selectMetaPage(pageId: String) {
        viewModelScope.launch {
            metaRepository.selectPage(pageId)
            val selected = metaState.value.pages.firstOrNull { it.id == pageId }
            if (selected != null) {
                refreshMetaInsightsForPage(selected)
                showMessage("Active Meta Page: ${selected.name}")
            }
        }
    }

    fun refreshMetaConnection() {
        val current = metaState.value
        if (!current.isConnected) return
        viewModelScope.launch {
            _metaSyncState.value = AiTaskState.Loading
            metaRepository.refreshAccount(current)
                .onSuccess { updated ->
                    _metaSyncState.value = AiTaskState.Success(Unit)
                    updated.selectedPage?.let { refreshMetaInsightsForPage(it) }
                    showMessage("Meta Pages & accounts synced.")
                }
                .onFailure { err ->
                    Log.e(TAG, "Failed refreshing Meta account", err)
                    _metaSyncState.value = AiTaskState.Error(
                        err.localizedMessage ?: "Unable to sync Meta account."
                    )
                }
        }
    }

    fun refreshMetaInsights() {
        val page = metaState.value.selectedPage ?: return
        viewModelScope.launch {
            refreshMetaInsightsForPage(page)
        }
    }

    private suspend fun refreshMetaInsightsForPage(page: com.example.meta.MetaPageAccount) {
        _metaInsightsState.value = AiTaskState.Loading
        metaRepository.fetchLiveInsights(page)
            .onSuccess { insights ->
                _metaInsightsState.value = AiTaskState.Success(insights)
            }
            .onFailure { err ->
                Log.e(TAG, "Failed fetching Meta insights", err)
                _metaInsightsState.value = AiTaskState.Error(
                    err.localizedMessage ?: "Unable to load Meta insights."
                )
            }
    }

    fun disconnectMetaAccount() {
        viewModelScope.launch {
            metaRepository.disconnect()
            _metaSyncState.value = AiTaskState.Idle
            _metaInsightsState.value = AiTaskState.Idle
            _metaPublishState.value = AiTaskState.Idle
            showMessage("Meta account disconnected.")
        }
    }

    fun publishTextToFacebookPage(message: String) {
        val page = metaState.value.selectedPage
        if (page == null) {
            showMessage("Connect a Meta Facebook Page first.")
            return
        }
        if (message.isBlank()) {
            showMessage("Generate or write post content first.")
            return
        }
        viewModelScope.launch {
            _metaPublishState.value = AiTaskState.Loading
            metaRepository.publishTextToFacebookPage(page, message)
                .onSuccess { result ->
                    _metaPublishState.value = AiTaskState.Success(result)
                    showMessage("Published to ${result.targetName} on Facebook!")
                }
                .onFailure { err ->
                    Log.e(TAG, "Facebook Page publish failed", err)
                    val msg = err.localizedMessage ?: "Failed to publish post to Facebook Page."
                    _metaPublishState.value = AiTaskState.Error(msg)
                    showMessage(msg)
                }
        }
    }

    fun publishPosterToFacebookPage(bitmap: Bitmap, caption: String) {
        val page = metaState.value.selectedPage
        if (page == null) {
            showMessage("Connect a Meta Facebook Page first.")
            return
        }
        viewModelScope.launch {
            _metaPublishState.value = AiTaskState.Loading
            metaRepository.publishPosterToFacebookPage(page, bitmap, caption)
                .onSuccess { result ->
                    _metaPublishState.value = AiTaskState.Success(result)
                    showMessage("Poster uploaded to ${result.targetName} on Facebook!")
                }
                .onFailure { err ->
                    Log.e(TAG, "Facebook Page photo publish failed", err)
                    val msg = err.localizedMessage ?: "Failed to upload poster to Facebook Page."
                    _metaPublishState.value = AiTaskState.Error(msg)
                    showMessage(msg)
                }
        }
    }

    // Studio Form Controls
    fun selectStudioTool(tool: StudioToolType) {
        _studioForm.update { it.copy(activeTool = tool) }
    }

    fun selectMenuItemForStudio(item: MenuItemEntity) {
        _studioForm.update {
            it.copy(
                selectedMenuItemId = item.id,
                selectedCategoryName = item.category,
                productName = item.name,
                productDescription = item.description,
                productImageUrl = item.imageUrl,
                price = item.price
            )
        }
    }

    fun updateStudioCategory(category: String) {
        _studioForm.update { it.copy(selectedCategoryName = category) }
    }

    fun updateProductName(value: String) {
        _studioForm.update { it.copy(productName = value, selectedMenuItemId = null) }
    }

    fun updateProductDescription(value: String) {
        _studioForm.update { it.copy(productDescription = value) }
    }

    fun updatePrice(value: String) {
        _studioForm.update { it.copy(price = value) }
    }

    fun updateOffer(value: String) {
        _studioForm.update { it.copy(offer = value) }
    }

    fun updateTone(tone: ContentTone) {
        _studioForm.update { it.copy(tone = tone) }
    }

    fun updateEditableOutput(text: String) {
        _studioForm.update { it.copy(editableOutput = text) }
        val form = _studioForm.value
        viewModelScope.launch {
            studioContentPrefs.saveContent(
                toolId = form.activeTool.id,
                productName = form.productName,
                price = form.price,
                offer = form.offer,
                editableTitle = form.editableTitle,
                editableOutput = text
            )
        }
    }

    fun generateStudioContent() {
        val form = _studioForm.value
        if (form.productName.isBlank()) {
            showMessage("Please select a menu item or enter an item name first.")
            return
        }
        val language = selectedLanguage.value
        val currentMenu = menuItems.value
        viewModelScope.launch {
            _studioAiState.value = AiTaskState.Loading
            try {
                val result = aiService.generateStudioContent(
                    toolType = form.activeTool,
                    categoryName = form.selectedCategoryName,
                    productName = form.productName,
                    productDescription = form.productDescription,
                    price = form.price,
                    offer = form.offer,
                    tone = form.tone,
                    language = language,
                    menuItems = currentMenu
                )
                _studioForm.update {
                    it.copy(
                        editableTitle = result.title,
                        editableOutput = result.primaryEditableText,
                        quickTags = result.quickTags,
                        bestTimeHint = result.bestTimeHint,
                        suggestedPosterHeadline = result.suggestedPosterHeadline
                    )
                }
                _studioAiState.value = AiTaskState.Success(result)
                val updatedForm = _studioForm.value
                studioContentPrefs.saveContent(
                    toolId = updatedForm.activeTool.id,
                    productName = updatedForm.productName,
                    price = updatedForm.price,
                    offer = updatedForm.offer,
                    editableTitle = result.title,
                    editableOutput = result.primaryEditableText
                )
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Studio AI generation timed out; applying instant fallback content.", e)
                val fallbackText = buildString {
                    appendLine("✨ **${form.productName}** • ${form.price.ifBlank { "Special" }}")
                    appendLine()
                    appendLine(form.productDescription.ifBlank { "Freshly crafted daily at Magic Brew Cafe & More. Experience the ultimate cafe vibe!" })
                    if (form.offer.isNotBlank()) {
                        appendLine()
                        appendLine("🔥 Offer: ${form.offer}")
                    }
                    appendLine()
                    appendLine("📍 Visit Magic Brew Cafe & More — Brewed with magic ☕")
                }
                val fallbackOutput = StudioAiOutput(
                    title = "${form.productName} Promo",
                    primaryEditableText = fallbackText,
                    quickTags = listOf("#MagicBrew", "#CafeVibes", "#SpecialCoffee", "#Foodie"),
                    bestTimeHint = "6:00 PM",
                    suggestedPosterHeadline = form.productName
                )
                _studioForm.update {
                    it.copy(
                        editableTitle = fallbackOutput.title,
                        editableOutput = fallbackOutput.primaryEditableText,
                        quickTags = fallbackOutput.quickTags,
                        bestTimeHint = fallbackOutput.bestTimeHint,
                        suggestedPosterHeadline = fallbackOutput.suggestedPosterHeadline
                    )
                }
                _studioAiState.value = AiTaskState.Success(fallbackOutput)
                showMessage("AI took a moment; generated marketing copy instantly!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio AI generation failed", e)
                _studioAiState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate marketing content."
                )
            }
        }
    }

    fun saveStudioDraft() {
        val form = _studioForm.value
        if (form.editableOutput.isBlank()) {
            showMessage("Generate or write content before saving a draft.")
            return
        }
        val lang = selectedLanguage.value
        viewModelScope.launch {
            repository.saveDraft(
                DraftEntity(
                    title = form.editableTitle.ifBlank { "${form.productName.ifBlank { "Magic Brew" }} • ${form.activeTool.titleEn}" },
                    toolType = form.activeTool.id,
                    categoryId = form.selectedCategoryName.ifBlank { "Menu" },
                    productName = form.productName.ifBlank { "Cafe Item" },
                    price = form.price,
                    offer = form.offer,
                    languageCode = lang.code,
                    content = form.editableOutput,
                    secondaryContent = form.quickTags.joinToString(" ")
                )
            )
            showMessage("Draft saved locally!")
        }
    }

    fun transferStudioToPoster() {
        val form = _studioForm.value
        _posterState.update {
            it.copy(
                selectedMenuItemId = form.selectedMenuItemId,
                categoryName = form.selectedCategoryName,
                productName = form.productName,
                productDescription = form.productDescription,
                imageUrl = form.productImageUrl,
                price = form.price,
                offerBadge = form.offer,
                headline = form.suggestedPosterHeadline.ifBlank { form.productName },
                subheadline = form.productDescription.ifBlank { it.subheadline }
            )
        }
    }

    // Poster Maker Controls
    fun updatePosterTemplate(template: PosterTemplate) {
        _posterState.update { it.copy(template = template) }
    }

    fun selectMenuItemForPoster(item: MenuItemEntity) {
        _posterState.update {
            it.copy(
                selectedMenuItemId = item.id,
                categoryName = item.category,
                productName = item.name,
                productDescription = item.description,
                imageUrl = item.imageUrl,
                price = item.price,
                headline = item.name,
                subheadline = item.description
            )
        }
    }

    fun updatePosterCategoryName(categoryName: String) {
        _posterState.update { it.copy(categoryName = categoryName) }
    }

    fun updatePosterFields(
        productName: String? = null,
        price: String? = null,
        offerBadge: String? = null,
        headline: String? = null,
        subheadline: String? = null,
        footerCta: String? = null
    ) {
        _posterState.update { cur ->
            cur.copy(
                productName = productName ?: cur.productName,
                selectedMenuItemId = if (productName != null) null else cur.selectedMenuItemId,
                price = price ?: cur.price,
                offerBadge = offerBadge ?: cur.offerBadge,
                headline = headline ?: cur.headline,
                subheadline = subheadline ?: cur.subheadline,
                footerCta = footerCta ?: cur.footerCta
            )
        }
    }

    fun generatePosterCopyWithAi() {
        val poster = _posterState.value
        if (poster.productName.isBlank()) {
            showMessage("Please select a menu item or enter an item name first.")
            return
        }
        val language = selectedLanguage.value
        viewModelScope.launch {
            _posterAiState.value = AiTaskState.Loading
            try {
                val copy = aiService.generatePosterCopy(
                    categoryName = poster.categoryName,
                    productName = poster.productName,
                    productDescription = poster.productDescription,
                    price = poster.price,
                    offer = poster.offerBadge,
                    language = language
                )
                _posterState.update {
                    it.copy(
                        headline = copy.headline,
                        subheadline = copy.subheadline,
                        offerBadge = copy.badgeText,
                        footerCta = copy.footerCta
                    )
                }
                _posterAiState.value = AiTaskState.Success(copy)
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Poster AI generation timed out; applying instant fallback copy.", e)
                val fallbackCopy = PosterAiCopy(
                    headline = poster.productName.ifBlank { "Magic Brew Special" },
                    subheadline = poster.productDescription.ifBlank { "Freshly prepared at Magic Brew Cafe & More • Brewed with magic" },
                    badgeText = poster.offerBadge.ifBlank { "CAFE SPECIAL" },
                    footerCta = "Visit Magic Brew Cafe & More Today"
                )
                _posterState.update {
                    it.copy(
                        headline = fallbackCopy.headline,
                        subheadline = fallbackCopy.subheadline,
                        offerBadge = fallbackCopy.badgeText,
                        footerCta = fallbackCopy.footerCta
                    )
                }
                _posterAiState.value = AiTaskState.Success(fallbackCopy)
                showMessage("AI took a moment; generated poster copy instantly!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Poster AI generation failed", e)
                _posterAiState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate poster copy."
                )
            }
        }
    }

    fun savePosterDraft() {
        val p = _posterState.value
        if (p.productName.isBlank() && p.headline.isBlank()) {
            showMessage("Select a menu item or enter a poster headline before saving.")
            return
        }
        val lang = selectedLanguage.value
        val combined = buildString {
            appendLine(p.headline.ifBlank { p.productName })
            val details = listOf(p.productName, p.price, p.offerBadge).filter { it.isNotBlank() }.joinToString(" • ")
            if (details.isNotBlank()) appendLine(details)
            if (p.subheadline.isNotBlank()) appendLine(p.subheadline)
            append(p.footerCta)
        }
        viewModelScope.launch {
            repository.saveDraft(
                DraftEntity(
                    title = "Poster: ${p.productName.ifBlank { p.headline }}",
                    toolType = "poster_maker",
                    categoryId = p.categoryName.ifBlank { "Menu" },
                    productName = p.productName,
                    price = p.price,
                    offer = p.offerBadge,
                    languageCode = lang.code,
                    content = combined,
                    secondaryContent = p.template.id
                )
            )
            showMessage("Poster draft saved locally!")
        }
    }

    // Calendar Actions
    fun toggleCalendarDay(item: CalendarEntity) {
        viewModelScope.launch {
            repository.toggleCalendarDay(item.id, !item.isCompleted)
        }
    }

    fun generateWeeklyCalendar() {
        val currentMenu = menuItems.value
        val lang = selectedLanguage.value
        viewModelScope.launch {
            _calendarAiState.value = AiTaskState.Loading
            try {
                val items = aiService.generateWeeklyCalendar(lang, currentMenu)
                repository.replaceCalendar(items)
                _calendarAiState.value = AiTaskState.Success(Unit)
                showMessage("7-Day AI Marketing Calendar updated!")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Calendar AI generation timed out", e)
                _calendarAiState.value = AiTaskState.Error("Calendar generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Calendar AI generation failed", e)
                _calendarAiState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate weekly calendar."
                )
            }
        }
    }

    fun applyCalendarDayToStudio(item: CalendarEntity) {
        val currentMenu = menuItems.value
        val matchedItem = currentMenu.firstOrNull { menu ->
            item.campaignTitle.contains(menu.name, ignoreCase = true) ||
                item.promoHook.contains(menu.name, ignoreCase = true)
        } ?: currentMenu.firstOrNull { menu ->
            menu.category.equals(item.categoryId, ignoreCase = true) ||
                menu.category.contains(item.categoryId, ignoreCase = true)
        } ?: currentMenu.firstOrNull()

        _studioForm.update {
            it.copy(
                activeTool = StudioToolType.SOCIAL_POST,
                selectedMenuItemId = matchedItem?.id,
                selectedCategoryName = matchedItem?.category ?: item.categoryId,
                productName = matchedItem?.name ?: "",
                productDescription = matchedItem?.description ?: "",
                productImageUrl = matchedItem?.imageUrl ?: "",
                price = matchedItem?.price ?: "",
                offer = item.suggestedOffer.ifBlank { item.campaignTitle }
            )
        }
    }

    // Analytics AI Insights
    fun generateAnalyticsInsight() {
        val lang = selectedLanguage.value
        val currentMenu = menuItems.value
        val connectedInsights = (_metaInsightsState.value as? AiTaskState.Success)?.data
        val statsSummary = if (connectedInsights != null) {
            buildString {
                appendLine("Connected Meta Page: ${connectedInsights.pageName}")
                appendLine("Facebook Page Followers: ${connectedInsights.pageFollowers}, Fans: ${connectedInsights.pageFans}")
                connectedInsights.igUsername?.let { igUser ->
                    appendLine("Instagram Account: @$igUser (${connectedInsights.igFollowers} followers, ${connectedInsights.igMediaCount} posts)")
                }
                connectedInsights.igReachRecent?.let { reach ->
                    appendLine("Recent Instagram Reach: $reach")
                }
            }
        } else {
            buildString {
                appendLine("Total Weekly Reach (Sample): ${SampleAnalyticsData.totalReachLabel}")
                appendLine("Avg Engagement Rate (Sample): ${SampleAnalyticsData.avgEngagementLabel}")
                appendLine("Offer Redemptions (Sample): ${SampleAnalyticsData.offerRedemptionsLabel}")
                appendLine("Best Window: ${SampleAnalyticsData.bestPostingWindow}")
                val menuCats = currentMenu.map { it.category }.distinct()
                if (menuCats.isNotEmpty()) {
                    appendLine("Active Cafe Menu Categories: ${menuCats.joinToString(", ")}")
                }
            }
        }
        viewModelScope.launch {
            _analyticsAiState.value = AiTaskState.Loading
            try {
                val insight = aiService.generateAnalyticsInsights(lang, statsSummary, currentMenu)
                _analyticsAiState.value = AiTaskState.Success(insight)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Analytics AI insight timed out", e)
                _analyticsAiState.value = AiTaskState.Error("Insight generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analytics AI insight failed", e)
                _analyticsAiState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate analytics insight."
                )
            }
        }
    }

    // Drafts CRUD
    fun updateDraftContent(draft: DraftEntity, newContent: String) {
        viewModelScope.launch {
            repository.updateDraft(draft.copy(content = newContent))
            showMessage("Draft updated.")
        }
    }

    fun deleteDraft(draft: DraftEntity) {
        viewModelScope.launch {
            repository.deleteDraft(draft.id)
            showMessage("Draft deleted.")
        }
    }

    fun loadDraftIntoStudio(draft: DraftEntity) {
        val tool = StudioToolType.entries.firstOrNull { it.id == draft.toolType } ?: StudioToolType.SOCIAL_POST
        val matchedItem = menuItems.value.firstOrNull { it.name.equals(draft.productName, ignoreCase = true) }
        _studioForm.update {
            it.copy(
                activeTool = tool,
                selectedMenuItemId = matchedItem?.id,
                selectedCategoryName = matchedItem?.category ?: draft.categoryId,
                productName = draft.productName,
                productDescription = matchedItem?.description ?: "",
                productImageUrl = matchedItem?.imageUrl ?: "",
                price = draft.price,
                offer = draft.offer,
                editableTitle = draft.title,
                editableOutput = draft.content,
                quickTags = draft.secondaryContent.split(" ").filter { tag -> tag.isNotBlank() }
            )
        }
    }

    fun updateMyCommandText(text: String) {
        _myCommandText.value = text
    }

    fun updateMyCommandPosterSize(size: String) {
        _selectedMyCommandPosterSize.value = size
    }

    fun updateMyCommandReferenceImage(uri: Uri?) {
        _myCommandReferenceImageUri.value = uri
    }

    fun updateMyCommandExactText(text: String) {
        _myCommandExactText.value = text
    }

    fun updateMyCommandOutput(
        headline: String,
        subheadline: String,
        badgeText: String,
        footerCta: String,
        socialCaption: String
    ) {
        val current = (_myCommandAiState.value as? AiTaskState.Success)?.data ?: return
        _myCommandAiState.value = AiTaskState.Success(
            current.copy(
                headline = headline.trim(),
                subheadline = subheadline.trim(),
                badgeText = badgeText.trim(),
                footerCta = footerCta.trim(),
                socialCaption = socialCaption.trim()
            )
        )
        showMessage("Post updated!")
    }

    fun generateMyCommandContent() {
        val instructions = _myCommandText.value.trim()
        if (instructions.isBlank()) {
            showMessage("Please enter or speak instructions in 'Describe Your Post'.")
            return
        }
        val size = _selectedMyCommandPosterSize.value
        val exact = _myCommandExactText.value
        val lang = selectedLanguage.value
        val currentMenu = menuItems.value
        val customization = brandCustomization.value

        viewModelScope.launch {
            _myCommandAiState.value = AiTaskState.Loading
            try {
                val result = aiService.generateMyCommandContent(
                    userInstructions = instructions,
                    posterSize = size,
                    exactText = exact,
                    language = lang,
                    menuItems = currentMenu,
                    brandCustomization = customization
                )
                _myCommandAiState.value = AiTaskState.Success(result)
                if (result.clarifyingQuestion.isNotBlank()) {
                    showMessage("AI asked a clarifying question. Review it below.")
                } else {
                    showMessage("Poster & caption generated from your command!")
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "My Command AI timed out; applying fallback.", e)
                val fallback = MyCommandAiOutput(
                    headline = exact.ifBlank { customization.cafeName },
                    subheadline = instructions.take(90),
                    badgeText = customization.defaultOfferText.ifBlank { "CUSTOM POST" },
                    footerCta = customization.defaultFooterCta.ifBlank { "Visit ${customization.cafeName}" },
                    socialCaption = "✨ $instructions\n\n📍 ${customization.cafeName} — ${customization.tagline} ☕\n\n#MagicBrew #CafeVibes #SpecialPost",
                    clarifyingQuestion = ""
                )
                _myCommandAiState.value = AiTaskState.Success(fallback)
                showMessage("AI took a moment; generated post instantly!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "My Command AI failed", e)
                _myCommandAiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate post from command.")
            }
        }
    }

    fun saveMyCommandDraft() {
        val aiOut = (_myCommandAiState.value as? AiTaskState.Success)?.data
        if (aiOut == null) {
            showMessage("Generate a post before saving a draft.")
            return
        }
        val lang = selectedLanguage.value
        viewModelScope.launch {
            repository.saveDraft(
                DraftEntity(
                    title = "My Command: ${aiOut.headline}",
                    toolType = "my_command",
                    categoryId = "Custom",
                    productName = aiOut.headline,
                    price = _myCommandExactText.value,
                    offer = aiOut.badgeText,
                    languageCode = lang.code,
                    content = aiOut.socialCaption,
                    secondaryContent = _myCommandText.value
                )
            )
            showMessage("My Command draft saved locally!")
        }
    }

    fun updateBrandCustomization(customization: BrandCustomization) {
        viewModelScope.launch {
            brandCustomizationPrefs.saveCustomization(customization)
            showMessage("Brand settings saved!")
        }
    }

    fun resetBrandCustomization() {
        viewModelScope.launch {
            brandCustomizationPrefs.resetToDefaults()
            showMessage("Brand settings reset to defaults.")
        }
    }

    fun updateVideoTopic(topic: String) {
        _videoTopic.value = topic
    }

    fun updateVideoStyle(style: String) {
        _videoStyle.value = style
    }

    fun updateVideoDuration(duration: String) {
        _videoDuration.value = duration
    }

    fun generateVideoStoryboard() {
        val topic = _videoTopic.value.trim().ifBlank {
            menuItems.value.firstOrNull()?.name ?: "Magic Brew Signature Blend"
        }
        val style = _videoStyle.value
        val duration = _videoDuration.value
        val lang = selectedLanguage.value
        val currentMenu = menuItems.value

        viewModelScope.launch {
            _videoAiState.value = AiTaskState.Loading
            try {
                val storyboard = aiService.generateVideoStoryboard(
                    topicOrProduct = topic,
                    videoStyle = style,
                    targetDuration = duration,
                    language = lang,
                    menuItems = currentMenu
                )
                _videoAiState.value = AiTaskState.Success(storyboard)
                showMessage("AI Video Storyboard & Script generated!")
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Video AI timed out; applying instant fallback storyboard.", e)
                val fallbackScenes = listOf(
                    com.example.model.VideoScene(1, "0s - 3s (The Hook)", "Dynamic macro close-up of fresh espresso swirling into golden crema", "Craving something magical? ☕", "Tired of ordinary coffee?"),
                    com.example.model.VideoScene(2, "3s - 7s (Sensory Pour)", "Slow motion pour of velvety cold milk over crystalline ice cubes", "Crafted fresh daily ✨", "Experience the magic at Magic Brew."),
                    com.example.model.VideoScene(3, "7s - 11s (The Offer)", "Beautiful plating with artisanal cafe ambience in background", "Special Cafe Deal 🔥", "Handcrafted drinks & bites made just for you."),
                    com.example.model.VideoScene(4, "11s - 15s (Call to Action)", "Cafe neon sign glowing with warm golden lights", "Visit Magic Brew Today 📍", "Visit us today — Brewed with magic.")
                )
                val fallback = VideoStoryboardAiOutput(
                    title = "$topic Reel",
                    conceptSummary = "High-energy sensory video highlighting fresh cafe craft and inviting local coffee lovers.",
                    recommendedAudio = "Upbeat Acoustic Cafe Chill (120 BPM)",
                    aspectRatio = "9:16 Vertical",
                    scenes = fallbackScenes,
                    apiPrompt = "Cinematic 4K 9:16 commercial, cozy luxury cafe ambiance, professional lighting, photorealistic $topic, rich textures."
                )
                _videoAiState.value = AiTaskState.Success(fallback)
                showMessage("Generated video storyboard instantly!")
            } catch (e: Exception) {
                Log.e(TAG, "Video AI generation failed", e)
                _videoAiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate video storyboard.")
            }
        }
    }

    fun saveVideoDraft() {
        val storyboard = (_videoAiState.value as? AiTaskState.Success)?.data
        if (storyboard == null) {
            showMessage("Generate a video storyboard before saving.")
            return
        }
        val lang = selectedLanguage.value
        val combinedContent = buildString {
            appendLine("🎬 **${storyboard.title}**")
            appendLine("Audio: ${storyboard.recommendedAudio}")
            appendLine()
            storyboard.scenes.forEach { scene ->
                appendLine("Scene ${scene.sceneNumber} (${scene.timeWindow}):")
                appendLine("Visual: ${scene.visualDescription}")
                appendLine("Text: ${scene.textOverlay}")
                appendLine("Voiceover: ${scene.voiceoverScript}")
                appendLine()
            }
            appendLine("Prompt: ${storyboard.apiPrompt}")
        }
        viewModelScope.launch {
            repository.saveDraft(
                DraftEntity(
                    title = "Video: ${storyboard.title}",
                    toolType = "video_creator",
                    categoryId = "Video",
                    productName = _videoTopic.value.ifBlank { storyboard.title },
                    price = "",
                    offer = storyboard.recommendedAudio,
                    languageCode = lang.code,
                    content = combinedContent,
                    secondaryContent = storyboard.apiPrompt
                )
            )
            showMessage("Video storyboard saved to drafts!")
        }
    }
}
