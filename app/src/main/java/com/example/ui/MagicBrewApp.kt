package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.DashboardFeature
import com.example.model.LocalizedStrings
import com.example.model.StudioToolType
import com.example.ui.components.CompactLanguageDropdownButton
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DraftsScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MetaAccountScreen
import com.example.ui.screens.PosterMakerScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.MyCommandScreen
import com.example.ui.screens.CustomizationCenterScreen
import com.example.ui.screens.VideoCreatorScreen
import com.example.viewmodel.MagicBrewViewModel
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_MENU = "menu"
const val ROUTE_STUDIO = "studio"
const val ROUTE_POSTERS = "posters"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_DRAFTS = "drafts"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_META_ACCOUNT = "meta_account"
const val ROUTE_MY_COMMAND = "my_command"
const val ROUTE_CUSTOMIZATION = "customization"
const val ROUTE_VIDEO_CREATOR = "video_creator"

private data class TopLevelDestination(
    val route: String,
    val icon: ImageVector,
    val labelProvider: (com.example.model.UiCopy) -> String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(ROUTE_DASHBOARD, Icons.Rounded.Dashboard) { it.navHome },
    TopLevelDestination(ROUTE_MENU, Icons.Rounded.RestaurantMenu) { it.navMenu },
    TopLevelDestination(ROUTE_STUDIO, Icons.Rounded.AutoAwesome) { it.navStudio },
    TopLevelDestination(ROUTE_POSTERS, Icons.Rounded.PhotoLibrary) { it.navPosters },
    TopLevelDestination(ROUTE_CALENDAR, Icons.Rounded.CalendarMonth) { it.navCalendar }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagicBrewApp(
    viewModel: MagicBrewViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val menuSyncConfig by viewModel.menuSyncConfig.collectAsStateWithLifecycle()
    val menuSyncState by viewModel.menuSyncState.collectAsStateWithLifecycle()
    val adminSyncDiagnostic by viewModel.adminSyncDiagnostic.collectAsStateWithLifecycle()
    val calendarItems by viewModel.calendarItems.collectAsStateWithLifecycle()
    val studioForm by viewModel.studioForm.collectAsStateWithLifecycle()
    val studioAiState by viewModel.studioAiState.collectAsStateWithLifecycle()
    val posterState by viewModel.posterState.collectAsStateWithLifecycle()
    val posterAiState by viewModel.posterAiState.collectAsStateWithLifecycle()
    val calendarAiState by viewModel.calendarAiState.collectAsStateWithLifecycle()
    val analyticsAiState by viewModel.analyticsAiState.collectAsStateWithLifecycle()
    val metaState by viewModel.metaState.collectAsStateWithLifecycle()
    val metaSyncState by viewModel.metaSyncState.collectAsStateWithLifecycle()
    val metaInsightsState by viewModel.metaInsightsState.collectAsStateWithLifecycle()
    val metaPublishState by viewModel.metaPublishState.collectAsStateWithLifecycle()
    val myCommandText by viewModel.myCommandText.collectAsStateWithLifecycle()
    val myCommandPosterSize by viewModel.selectedMyCommandPosterSize.collectAsStateWithLifecycle()
    val myCommandRefImage by viewModel.myCommandReferenceImageUri.collectAsStateWithLifecycle()
    val myCommandExactText by viewModel.myCommandExactText.collectAsStateWithLifecycle()
    val myCommandAiState by viewModel.myCommandAiState.collectAsStateWithLifecycle()
    val brandCustomization by viewModel.brandCustomization.collectAsStateWithLifecycle()
    val videoTopic by viewModel.videoTopic.collectAsStateWithLifecycle()
    val videoStyle by viewModel.videoStyle.collectAsStateWithLifecycle()
    val videoDuration by viewModel.videoDuration.collectAsStateWithLifecycle()
    val videoAiState by viewModel.videoAiState.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val copy = LocalizedStrings.forLanguage(language)
    val snackbarHostState = remember { SnackbarHostState() }
    val isMetaEnabled = remember { viewModel.isMetaIntegrationEnabled() }

    // Automatically re-sync menu changes when returning to the app (read-only)
    LifecycleResumeEffect(Unit) {
        viewModel.onAppForeground()
        onPauseOrDispose { }
    }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(isMetaEnabled, metaState.isConnected, metaState.selectedPageId) {
        if (isMetaEnabled && metaState.isConnected && metaState.selectedPage != null) {
            viewModel.refreshMetaInsights()
        }
    }

    fun isSecondaryRoute(route: String?): Boolean =
        route == ROUTE_DRAFTS || route == ROUTE_ANALYTICS || route == ROUTE_META_ACCOUNT ||
            route == ROUTE_MY_COMMAND || route == ROUTE_CUSTOMIZATION || route == ROUTE_VIDEO_CREATOR

    fun navigateTopLevel(route: String) {
        val activeRoute = navController.currentBackStackEntry?.destination?.route
        if (activeRoute == route) return
        // Pop any open secondary route (Drafts/Analytics/Meta) before switching tabs so it is
        // never saved into another tab's backstack state.
        if (isSecondaryRoute(activeRoute)) {
            navController.popBackStack()
        }
        val afterPopRoute = navController.currentBackStackEntry?.destination?.route
        if (afterPopRoute == route) return
        navController.navigate(route) {
            popUpTo(ROUTE_DASHBOARD) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSecondaryRoute(route: String) {
        val activeRoute = navController.currentBackStackEntry?.destination?.route
        if (activeRoute == route) return
        if (isSecondaryRoute(activeRoute)) {
            navController.popBackStack()
        }
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun openMetaAccount() {
        openSecondaryRoute(ROUTE_META_ACCOUNT)
    }

    fun launchMetaOAuthFlow() {
        scope.launch {
            val intent = viewModel.buildMetaOAuthLaunchIntent()
            if (intent == null) {
                viewModel.showMessage("Meta integration is currently paused.")
                return@launch
            }
            runCatching {
                context.startActivity(intent)
            }.onFailure { err ->
                viewModel.showMessage("Unable to open browser for Meta sign-in: ${err.localizedMessage ?: "No browser found"}")
            }
        }
    }

    val isSecondaryScreen = isSecondaryRoute(currentRoute)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    windowInsets = WindowInsets.statusBars,
                    navigationIcon = {
                        if (isSecondaryScreen) {
                            IconButton(
                                onClick = {
                                    if (isSecondaryRoute(navController.currentBackStackEntry?.destination?.route)) {
                                        navController.popBackStack()
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Box(modifier = Modifier.padding(start = 10.dp, end = 4.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_magic_brew_logo),
                                    contentDescription = "Magic Brew Logo",
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    },
                    title = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Magic Brew AI Boss",
                                style = if (useNavRail) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = copy.tagline,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (isMetaEnabled) {
                            IconButton(
                                onClick = { openMetaAccount() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_meta_account_button")
                            ) {
                                Box {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = copy.metaAccountTitle,
                                        tint = when {
                                            currentRoute == ROUTE_META_ACCOUNT -> MaterialTheme.colorScheme.primary
                                            metaState.isConnected -> MaterialTheme.colorScheme.tertiary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    if (metaState.isConnected) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.tertiary)
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = { openSecondaryRoute(ROUTE_DRAFTS) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("topbar_drafts_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = copy.navDrafts,
                                tint = if (currentRoute == ROUTE_DRAFTS) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = { openSecondaryRoute(ROUTE_ANALYTICS) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("topbar_analytics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = copy.analyticsHeader,
                                tint = if (currentRoute == ROUTE_ANALYTICS) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = { openSecondaryRoute(ROUTE_CUSTOMIZATION) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("topbar_customization_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customization Center",
                                tint = if (currentRoute == ROUTE_CUSTOMIZATION) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (useNavRail) {
                            LanguageSelectorPill(
                                selectedLanguage = language,
                                onLanguageSelected = viewModel::setLanguage,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        } else {
                            CompactLanguageDropdownButton(
                                selectedLanguage = language,
                                onLanguageSelected = viewModel::setLanguage,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val labelText = dest.labelProvider(copy)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("bottom_nav_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = labelText
                                    )
                                },
                                label = {
                                    Text(
                                        text = labelText,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.size(8.dp))
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val labelText = dest.labelProvider(copy)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                modifier = Modifier.testTag("rail_nav_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = labelText
                                    )
                                },
                                label = {
                                    Text(
                                        text = labelText,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                language = language,
                                drafts = drafts,
                                menuItems = menuItems,
                                syncConfig = menuSyncConfig,
                                completedCalendarCount = calendarItems.count { it.isCompleted },
                                metaState = metaState,
                                isMetaEnabled = isMetaEnabled,
                                onFeatureClick = { feature ->
                                    when (feature) {
                                        DashboardFeature.MENU_MANAGER -> navigateTopLevel(ROUTE_MENU)
                                        DashboardFeature.SOCIAL_POST -> {
                                            viewModel.selectStudioTool(StudioToolType.SOCIAL_POST)
                                            navigateTopLevel(ROUTE_STUDIO)
                                        }
                                        DashboardFeature.IG_CAPTIONS -> {
                                            viewModel.selectStudioTool(StudioToolType.IG_CAPTIONS)
                                            navigateTopLevel(ROUTE_STUDIO)
                                        }
                                        DashboardFeature.HASHTAGS -> {
                                            viewModel.selectStudioTool(StudioToolType.HASHTAGS)
                                            navigateTopLevel(ROUTE_STUDIO)
                                        }
                                        DashboardFeature.OFFER_CREATOR -> {
                                            viewModel.selectStudioTool(StudioToolType.OFFER_CREATOR)
                                            navigateTopLevel(ROUTE_STUDIO)
                                        }
                                        DashboardFeature.REEL_IDEAS -> {
                                            viewModel.selectStudioTool(StudioToolType.REEL_IDEAS)
                                            navigateTopLevel(ROUTE_STUDIO)
                                        }
                                        DashboardFeature.POSTER_MAKER -> navigateTopLevel(ROUTE_POSTERS)
                                        DashboardFeature.CALENDAR -> navigateTopLevel(ROUTE_CALENDAR)
                                        DashboardFeature.ANALYTICS -> openSecondaryRoute(ROUTE_ANALYTICS)
                                        DashboardFeature.MY_COMMAND -> openSecondaryRoute(ROUTE_MY_COMMAND)
                                        DashboardFeature.CUSTOMIZATION_CENTER -> openSecondaryRoute(ROUTE_CUSTOMIZATION)
                                        DashboardFeature.VIDEO_CREATOR -> openSecondaryRoute(ROUTE_VIDEO_CREATOR)
                                    }
                                },
                                onMenuItemQuickLaunch = { item ->
                                    viewModel.selectMenuItemForStudio(item)
                                    navigateTopLevel(ROUTE_STUDIO)
                                },
                                onOpenMenu = { navigateTopLevel(ROUTE_MENU) },
                                onOpenDrafts = { openSecondaryRoute(ROUTE_DRAFTS) },
                                onOpenMetaAccount = { openMetaAccount() }
                            )
                        }

                    composable(ROUTE_MENU) {
                        MenuScreen(
                            language = language,
                            menuItems = menuItems,
                            syncConfig = menuSyncConfig,
                            syncState = menuSyncState,
                            diagnostic = adminSyncDiagnostic,
                            onSyncAdminMenu = { viewModel.syncMenuFromAdmin(silent = false) },
                            onDismissDiagnostic = viewModel::dismissSyncDiagnostic,
                            onToggleAutoSync = viewModel::setAutoSyncEnabled,
                            onUpdateSyncBaseUrl = viewModel::updateAdminSyncBaseUrl,
                            onAddItem = viewModel::addMenuItem,
                            onUpdateItem = viewModel::updateMenuItem,
                            onDeleteItem = viewModel::deleteMenuItem,
                            onPromoteItem = { item ->
                                viewModel.selectMenuItemForStudio(item)
                                viewModel.selectStudioTool(StudioToolType.SOCIAL_POST)
                                navigateTopLevel(ROUTE_STUDIO)
                            },
                            onPosterFromItem = { item ->
                                viewModel.selectMenuItemForPoster(item)
                                navigateTopLevel(ROUTE_POSTERS)
                            }
                        )
                    }

                    composable(ROUTE_STUDIO) {
                        StudioScreen(
                            language = language,
                            formState = studioForm,
                            menuItems = menuItems,
                            aiState = studioAiState,
                            metaState = metaState,
                            metaPublishState = metaPublishState,
                            isMetaEnabled = isMetaEnabled,
                            onSelectTool = viewModel::selectStudioTool,
                            onSelectMenuItem = viewModel::selectMenuItemForStudio,
                            onCategoryChange = viewModel::updateStudioCategory,
                            onProductChange = viewModel::updateProductName,
                            onDescriptionChange = viewModel::updateProductDescription,
                            onPriceChange = viewModel::updatePrice,
                            onOfferChange = viewModel::updateOffer,
                            onToneChange = viewModel::updateTone,
                            onGenerateClick = viewModel::generateStudioContent,
                            onEditableOutputChange = viewModel::updateEditableOutput,
                            onSaveDraftClick = viewModel::saveStudioDraft,
                            onOpenPosterMaker = {
                                viewModel.transferStudioToPoster()
                                navigateTopLevel(ROUTE_POSTERS)
                            },
                            onOpenMenuManager = { navigateTopLevel(ROUTE_MENU) },
                            onSyncMenu = { viewModel.syncMenuFromAdmin(silent = false) },
                            onPublishToFacebookPage = viewModel::publishTextToFacebookPage,
                            onOpenMetaAccount = { openMetaAccount() },
                            onNotify = viewModel::showMessage
                        )
                    }

                    composable(ROUTE_POSTERS) {
                        PosterMakerScreen(
                            language = language,
                            posterState = posterState,
                            menuItems = menuItems,
                            aiState = posterAiState,
                            metaState = if (isMetaEnabled) metaState else com.example.meta.MetaConnectionState(),
                            metaPublishState = metaPublishState,
                            brandCustomization = brandCustomization,
                            onTemplateChange = viewModel::updatePosterTemplate,
                            onSelectMenuItem = viewModel::selectMenuItemForPoster,
                            onCategoryNameChange = viewModel::updatePosterCategoryName,
                            onFieldsChange = viewModel::updatePosterFields,
                            onGeneratePosterCopy = viewModel::generatePosterCopyWithAi,
                            onSavePosterDraft = viewModel::savePosterDraft,
                            onOpenMenuManager = { navigateTopLevel(ROUTE_MENU) },
                            onSyncMenu = { viewModel.syncMenuFromAdmin(silent = false) },
                            onPublishPosterToFacebookPage = viewModel::publishPosterToFacebookPage,
                            onNotify = viewModel::showMessage
                        )
                    }

                    composable(ROUTE_CALENDAR) {
                        CalendarScreen(
                            language = language,
                            items = calendarItems,
                            menuItems = menuItems,
                            aiState = calendarAiState,
                            onGenerateWeekPlan = viewModel::generateWeeklyCalendar,
                            onToggleComplete = viewModel::toggleCalendarDay,
                            onCreateFromDay = { item ->
                                viewModel.applyCalendarDayToStudio(item)
                                navigateTopLevel(ROUTE_STUDIO)
                            },
                            onOpenMenuManager = { navigateTopLevel(ROUTE_MENU) }
                        )
                    }

                    composable(ROUTE_DRAFTS) {
                        DraftsScreen(
                            language = language,
                            drafts = drafts,
                            onUpdateDraft = viewModel::updateDraftContent,
                            onDeleteDraft = viewModel::deleteDraft,
                            onOpenDraftInStudio = { draft ->
                                viewModel.loadDraftIntoStudio(draft)
                                navigateTopLevel(ROUTE_STUDIO)
                            },
                            onNotify = viewModel::showMessage
                        )
                    }

                    composable(ROUTE_ANALYTICS) {
                        AnalyticsScreen(
                            language = language,
                            aiInsightState = analyticsAiState,
                            metaState = metaState,
                            metaInsightsState = metaInsightsState,
                            isMetaEnabled = isMetaEnabled,
                            onGenerateInsight = viewModel::generateAnalyticsInsight,
                            onRefreshMetaInsights = viewModel::refreshMetaInsights,
                            onOpenMetaAccount = { openMetaAccount() }
                        )
                    }

                    composable(ROUTE_META_ACCOUNT) {
                        MetaAccountScreen(
                            language = language,
                            metaState = metaState,
                            syncState = metaSyncState,
                            isAppIdConfigured = viewModel.isMetaAppConfigured(),
                            onConnectClick = { launchMetaOAuthFlow() },
                            onRefreshClick = viewModel::refreshMetaConnection,
                            onSelectPage = viewModel::selectMetaPage,
                            onDisconnectClick = viewModel::disconnectMetaAccount,
                            onNotify = viewModel::showMessage
                        )
                    }

                    composable(ROUTE_MY_COMMAND) {
                        MyCommandScreen(
                            language = language,
                            menuItems = menuItems,
                            commandText = myCommandText,
                            posterSize = myCommandPosterSize,
                            referenceImageUri = myCommandRefImage,
                            exactText = myCommandExactText,
                            aiState = myCommandAiState,
                            brandCustomization = brandCustomization,
                            onCommandChange = viewModel::updateMyCommandText,
                            onPosterSizeChange = viewModel::updateMyCommandPosterSize,
                            onReferenceImageSelected = viewModel::updateMyCommandReferenceImage,
                            onExactTextChange = viewModel::updateMyCommandExactText,
                            onGenerateClick = viewModel::generateMyCommandContent,
                            onRegenerateClick = viewModel::generateMyCommandContent,
                            onEditOutput = viewModel::updateMyCommandOutput,
                            onSaveDraft = viewModel::saveMyCommandDraft,
                            onOpenMenuManager = { navigateTopLevel(ROUTE_MENU) },
                            onNotify = viewModel::showMessage
                        )
                    }

                    composable(ROUTE_CUSTOMIZATION) {
                        CustomizationCenterScreen(
                            language = language,
                            customization = brandCustomization,
                            onSaveCustomization = viewModel::updateBrandCustomization,
                            onResetToDefaults = viewModel::resetBrandCustomization,
                            onNotify = viewModel::showMessage
                        )
                    }

                    composable(ROUTE_VIDEO_CREATOR) {
                        VideoCreatorScreen(
                            language = language,
                            menuItems = menuItems,
                            topic = videoTopic,
                            style = videoStyle,
                            duration = videoDuration,
                            aiState = videoAiState,
                            onTopicChange = viewModel::updateVideoTopic,
                            onStyleChange = viewModel::updateVideoStyle,
                            onDurationChange = viewModel::updateVideoDuration,
                            onGenerateClick = viewModel::generateVideoStoryboard,
                            onSaveDraft = viewModel::saveVideoDraft,
                            onNotify = viewModel::showMessage
                        )
                    }
                }
                }
            }
        }
    }
}
