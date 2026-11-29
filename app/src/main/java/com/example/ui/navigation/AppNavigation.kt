package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.local.SessionRole
import com.example.ui.screens.auth.ClientAuthScreen
import com.example.ui.screens.auth.PhotographerAuthScreen
import com.example.ui.screens.auth.RoleSelectionScreen
import com.example.ui.screens.client.ClientDashboardScreen
import com.example.ui.screens.client.ClientGalleryScreen
import com.example.ui.screens.client.ClientSelectionStatusScreen
import com.example.ui.screens.photographer.AddClientScreen
import com.example.ui.screens.photographer.ClientsScreen
import com.example.ui.screens.photographer.CreateEventScreen
import com.example.ui.screens.photographer.GoogleDriveScreen
import com.example.ui.screens.photographer.ManageGalleriesScreen
import com.example.ui.screens.photographer.NotificationsScreen
import com.example.ui.screens.photographer.PhotographerDashboardScreen
import com.example.ui.screens.photographer.PhotographerFinalPanelScreen
import com.example.ui.screens.photographer.PhotographerSettingsScreen
import com.example.ui.screens.photographer.UploadPhotosScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusError
import com.example.ui.theme.WarmSilver
import com.example.ui.viewmodel.PhotoSelectViewModel

object Routes {
    // Auth
    const val ROLE_SELECT = "role_select"
    const val PHOTOGRAPHER_AUTH = "photographer_auth"
    const val CLIENT_AUTH = "client_auth"

    // Photographer Shell
    const val P_DASHBOARD = "p_dashboard"
    const val P_CLIENTS = "p_clients"
    const val P_ADD_CLIENT = "p_add_client"
    const val P_CREATE_EVENT = "p_create_event?clientId={clientId}"
    const val P_UPLOAD = "p_upload?eventId={eventId}"
    const val P_DRIVE = "p_drive"
    const val P_GALLERIES = "p_galleries?completedOnly={completedOnly}"
    const val P_FINAL_PANEL = "p_final_panel/{eventId}"
    const val P_NOTIFICATIONS = "p_notifications"
    const val P_SETTINGS = "p_settings"

    // Client Shell
    const val C_DASHBOARD = "c_dashboard"
    const val C_GALLERY = "c_gallery/{eventId}?filter={filter}"
    const val C_SELECTIONS = "c_selections"
    const val C_STATUS = "c_status"
    const val C_NOTIFICATIONS = "c_notifications"

    fun createEvent(clientId: String = "") = "p_create_event?clientId=$clientId"
    fun upload(eventId: String = "") = "p_upload?eventId=$eventId"
    fun galleries(completedOnly: Boolean = false) = "p_galleries?completedOnly=$completedOnly"
    fun finalPanel(eventId: String) = "p_final_panel/$eventId"
    fun clientGallery(eventId: String, filter: String = "ALL") = "c_gallery/$eventId?filter=$filter"
}

private data class NavDestination(
    val route: String,
    val matchPrefix: String,
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun PhotoSelectProApp(viewModel: PhotoSelectViewModel) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        val current = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current.message)
        viewModel.clearFeedback()
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (feedback?.isError == true) StatusError else CharcoalSurface,
                    contentColor = IvoryWhite
                )
            }
        }
    ) { _ ->
        when (session.role) {
            SessionRole.NONE -> AuthNavigationHost(viewModel = viewModel)
            SessionRole.PHOTOGRAPHER -> PhotographerShell(viewModel = viewModel)
            SessionRole.CLIENT -> ClientShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun AuthNavigationHost(viewModel: PhotoSelectViewModel) {
    val navController = rememberNavController()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val hasPhotographer by viewModel.hasPhotographerAccount.collectAsStateWithLifecycle()
    val pendingOtp by viewModel.pendingOtpChallenge.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.ROLE_SELECT
    ) {
        composable(Routes.ROLE_SELECT) {
            RoleSelectionScreen(
                onSelectPhotographer = {
                    viewModel.refreshPhotographerAccountCheck()
                    navController.navigate(Routes.PHOTOGRAPHER_AUTH)
                },
                onSelectClient = {
                    navController.navigate(Routes.CLIENT_AUTH)
                }
            )
        }
        composable(Routes.PHOTOGRAPHER_AUTH) {
            PhotographerAuthScreen(
                hasExistingAccount = hasPhotographer,
                isBusy = isBusy,
                onBack = { navController.popBackStack() },
                onLogin = viewModel::loginPhotographer,
                onRegister = viewModel::registerPhotographer,
                onResetPassword = viewModel::resetPhotographerPassword
            )
        }
        composable(Routes.CLIENT_AUTH) {
            ClientAuthScreen(
                isBusy = isBusy,
                pendingOtp = pendingOtp,
                onBack = { navController.popBackStack() },
                onLoginWithId = viewModel::loginClientWithCredentials,
                onRequestOtp = viewModel::requestClientOtp,
                onVerifyOtp = viewModel::verifyClientOtp
            )
        }
    }
}

@Composable
private fun PhotographerShell(viewModel: PhotoSelectViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route.orEmpty()

    val photographer by viewModel.currentPhotographer.collectAsStateWithLifecycle()
    val stats by viewModel.photographerStats.collectAsStateWithLifecycle()
    val clients by viewModel.photographerClients.collectAsStateWithLifecycle()
    val events by viewModel.photographerEvents.collectAsStateWithLifecycle()
    val photos by viewModel.photographerPhotos.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val driveState by viewModel.driveConnectionState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val createdBundle by viewModel.lastCreatedClientBundle.collectAsStateWithLifecycle()
    val regeneratedPwd by viewModel.regeneratedPasswordBanner.collectAsStateWithLifecycle()

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

    val navItems = remember {
        listOf(
            NavDestination(Routes.P_DASHBOARD, Routes.P_DASHBOARD, R.string.nav_dashboard, Icons.Default.Dashboard),
            NavDestination(Routes.P_CLIENTS, Routes.P_CLIENTS, R.string.nav_clients, Icons.Default.Groups),
            NavDestination(Routes.upload(), "p_upload", R.string.nav_upload, Icons.Default.CloudUpload),
            NavDestination(Routes.galleries(), "p_galleries", R.string.nav_galleries, Icons.Default.Collections),
            NavDestination(Routes.P_SETTINGS, Routes.P_SETTINGS, R.string.nav_settings, Icons.Default.Settings)
        )
    }

    val showShellNav = navItems.any { currentRoute.startsWith(it.matchPrefix) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showShellNav && !useRail) {
                    NavigationBar(containerColor = CharcoalSurface) {
                        navItems.forEach { item ->
                            val selected = currentRoute.startsWith(item.matchPrefix)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(Routes.P_DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(item.icon, stringResource(item.labelRes)) },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = DeepBronzeContainer,
                                    unselectedIconColor = WarmSilver,
                                    unselectedTextColor = WarmSilver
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
                if (showShellNav && useRail) {
                    NavigationRail(
                        containerColor = CharcoalSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute.startsWith(item.matchPrefix)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(Routes.P_DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(item.icon, stringResource(item.labelRes)) },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = DeepBronzeContainer,
                                    unselectedIconColor = WarmSilver,
                                    unselectedTextColor = WarmSilver
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.P_DASHBOARD
                    ) {
                        composable(Routes.P_DASHBOARD) {
                            PhotographerDashboardScreen(
                                photographer = photographer,
                                stats = stats,
                                events = events,
                                clients = clients,
                                photos = photos,
                                unreadNotifications = unreadCount,
                                driveState = driveState,
                                onAddClient = { navController.navigate(Routes.P_ADD_CLIENT) },
                                onCreateEvent = { navController.navigate(Routes.createEvent()) },
                                onUploadPhotos = { navController.navigate(Routes.upload()) },
                                onGoogleDrive = { navController.navigate(Routes.P_DRIVE) },
                                onManageGalleries = { navController.navigate(Routes.galleries(false)) },
                                onViewClientSelections = { navController.navigate(Routes.galleries(true)) },
                                onNotifications = { navController.navigate(Routes.P_NOTIFICATIONS) },
                                onSettings = { navController.navigate(Routes.P_SETTINGS) },
                                onOpenEventDetail = { eventId -> navController.navigate(Routes.finalPanel(eventId)) }
                            )
                        }
                        composable(Routes.P_CLIENTS) {
                            ClientsScreen(
                                clients = clients,
                                events = events,
                                studioName = photographer?.studioName ?: "Photo Select Pro",
                                createdBundle = createdBundle,
                                regeneratedPassword = regeneratedPwd,
                                onDismissCreatedBundle = viewModel::clearCreatedClientBundle,
                                onDismissRegeneratedPassword = viewModel::clearRegeneratedPassword,
                                onOpenAddClientForm = { navController.navigate(Routes.P_ADD_CLIENT) },
                                onToggleClientAccess = viewModel::toggleClientAccess,
                                onRegeneratePassword = viewModel::regenerateClientPassword,
                                onCreateEventForClient = { cid -> navController.navigate(Routes.createEvent(cid)) }
                            )
                        }
                        composable(Routes.P_ADD_CLIENT) {
                            AddClientScreen(
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onCreateClient = { name, mobile, email, evName, evDate, evType, loginId, pwd, maxF, maxA, maxE ->
                                    viewModel.createClientAndEvent(
                                        clientName = name,
                                        mobileNumber = mobile,
                                        email = email,
                                        eventName = evName,
                                        eventDate = evDate,
                                        eventType = evType,
                                        customLoginId = loginId,
                                        customPassword = pwd,
                                        maxFavorites = maxF,
                                        maxAlbum = maxA,
                                        maxEditing = maxE,
                                        onCreated = {
                                            navController.navigate(Routes.P_CLIENTS) {
                                                popUpTo(Routes.P_DASHBOARD)
                                            }
                                        }
                                    )
                                }
                            )
                        }
                        composable(
                            route = Routes.P_CREATE_EVENT,
                            arguments = listOf(navArgument("clientId") { type = NavType.StringType; defaultValue = "" })
                        ) { entry ->
                            val cid = entry.arguments?.getString("clientId").orEmpty().ifBlank { null }
                            CreateEventScreen(
                                clients = clients,
                                preselectedClientId = cid,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onAddClientFirst = { navController.navigate(Routes.P_ADD_CLIENT) },
                                onCreateEvent = { selectedCid, evName, evDate, evType, maxF, maxA, maxE ->
                                    viewModel.createEventForClient(
                                        clientId = selectedCid,
                                        eventName = evName,
                                        eventDate = evDate,
                                        eventType = evType,
                                        maxFavorites = maxF,
                                        maxAlbum = maxA,
                                        maxEditing = maxE,
                                        onCreated = { navController.popBackStack() }
                                    )
                                }
                            )
                        }
                        composable(
                            route = Routes.P_UPLOAD,
                            arguments = listOf(navArgument("eventId") { type = NavType.StringType; defaultValue = "" })
                        ) { entry ->
                            val eid = entry.arguments?.getString("eventId").orEmpty().ifBlank { null }
                            UploadPhotosScreen(
                                events = events,
                                clients = clients,
                                allPhotos = photos,
                                driveState = driveState,
                                preselectedEventId = eid,
                                isBusy = isBusy,
                                onOpenDriveSettings = { navController.navigate(Routes.P_DRIVE) },
                                onCreateClientFirst = { navController.navigate(Routes.P_ADD_CLIENT) },
                                onPickPhotos = viewModel::uploadPickedPhotos,
                                onPauseUpload = viewModel::pauseUpload,
                                onResumeOrRetryUpload = viewModel::startDriveUploadJob,
                                onSyncAllPending = viewModel::retryAllPendingUploads
                            )
                        }
                        composable(Routes.P_DRIVE) {
                            GoogleDriveScreen(
                                driveState = driveState,
                                events = events,
                                clients = clients,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onConnectWithToken = viewModel::connectDriveWithToken,
                                onConnectViaBackend = viewModel::connectDriveViaBackend,
                                onDisconnect = viewModel::disconnectDrive,
                                onSyncEventFolders = viewModel::syncEventFoldersToDrive
                            )
                        }
                        composable(
                            route = Routes.P_GALLERIES,
                            arguments = listOf(navArgument("completedOnly") { type = NavType.BoolType; defaultValue = false })
                        ) { entry ->
                            val completedOnly = entry.arguments?.getBoolean("completedOnly") ?: false
                            ManageGalleriesScreen(
                                events = events,
                                clients = clients,
                                photos = photos,
                                initialOnlyCompletedSelections = completedOnly,
                                onCreateEvent = { navController.navigate(Routes.createEvent()) },
                                onOpenFinalPanel = { eid -> navController.navigate(Routes.finalPanel(eid)) }
                            )
                        }
                        composable(
                            route = Routes.P_FINAL_PANEL,
                            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
                        ) { entry ->
                            val eventId = entry.arguments?.getString("eventId").orEmpty()
                            val event by remember(eventId) { viewModel.observeEvent(eventId) }
                                .collectAsStateWithLifecycle(initialValue = null)
                            val eventPhotos by remember(eventId) { viewModel.observePhotosForEvent(eventId) }
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val messages by remember(eventId) { viewModel.observeMessages(eventId) }
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val client = clients.firstOrNull { it.id == event?.clientId }
                            PhotographerFinalPanelScreen(
                                event = event,
                                client = client,
                                photos = eventPhotos,
                                messages = messages,
                                onBack = { navController.popBackStack() },
                                onUploadPhotosForEvent = { uris, folder ->
                                    viewModel.uploadPickedPhotos(eventId, uris, folder)
                                },
                                onUpdateEventStatus = { st -> viewModel.setEventStatusByPhotographer(eventId, st) },
                                onUpdateLimits = { f, a, e -> viewModel.updateSelectionLimits(eventId, f, a, e) },
                                onSendMessage = { msg -> viewModel.sendEventMessage(eventId, msg) },
                                onGetShareUri = viewModel::getShareablePhotoUri
                            )
                        }
                        composable(Routes.P_NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = notifications,
                                onBack = { navController.popBackStack() },
                                onMarkRead = viewModel::markNotificationRead,
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onOpenEvent = { eid -> navController.navigate(Routes.finalPanel(eid)) }
                            )
                        }
                        composable(Routes.P_SETTINGS) {
                            PhotographerSettingsScreen(
                                photographer = photographer,
                                deviceAlertsEnabled = session.deviceNotificationsEnabled,
                                isBusy = isBusy,
                                onSaveProfile = viewModel::updatePhotographerProfile,
                                onToggleDeviceAlerts = viewModel::setDeviceAlertsEnabled,
                                onOpenGoogleDrive = { navController.navigate(Routes.P_DRIVE) },
                                onLogout = viewModel::logout
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientShell(viewModel: PhotoSelectViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route.orEmpty()

    val client by viewModel.currentClient.collectAsStateWithLifecycle()
    val events by viewModel.clientEvents.collectAsStateWithLifecycle()
    val allPhotos by viewModel.clientAllPhotos.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val primaryEvent = events.firstOrNull()

    val navItems = remember(primaryEvent?.id) {
        listOf(
            NavDestination(Routes.C_DASHBOARD, Routes.C_DASHBOARD, R.string.nav_client_home, Icons.Default.Home),
            NavDestination(
                Routes.clientGallery(primaryEvent?.id ?: "none", "ALL"),
                "c_gallery",
                R.string.nav_client_gallery,
                Icons.Default.PhotoLibrary
            ),
            NavDestination(Routes.C_SELECTIONS, Routes.C_SELECTIONS, R.string.nav_client_selected, Icons.Default.Favorite),
            NavDestination(Routes.C_STATUS, Routes.C_STATUS, R.string.nav_client_status, Icons.Default.TrackChanges)
        )
    }

    val showShellNav = !currentRoute.startsWith(Routes.C_NOTIFICATIONS)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showShellNav && !useRail) {
                    NavigationBar(containerColor = CharcoalSurface) {
                        navItems.forEach { item ->
                            val selected = currentRoute.startsWith(item.matchPrefix)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(Routes.C_DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(item.icon, stringResource(item.labelRes)) },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = DeepBronzeContainer,
                                    unselectedIconColor = WarmSilver,
                                    unselectedTextColor = WarmSilver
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
                if (showShellNav && useRail) {
                    NavigationRail(
                        containerColor = CharcoalSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute.startsWith(item.matchPrefix)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(Routes.C_DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(item.icon, stringResource(item.labelRes)) },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = DeepBronzeContainer,
                                    unselectedIconColor = WarmSilver,
                                    unselectedTextColor = WarmSilver
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.C_DASHBOARD
                    ) {
                        composable(Routes.C_DASHBOARD) {
                            ClientDashboardScreen(
                                client = client,
                                events = events,
                                allPhotos = allPhotos,
                                unreadNotifications = unreadCount,
                                onOpenGallery = { eid, filter ->
                                    navController.navigate(Routes.clientGallery(eid, filter))
                                },
                                onOpenNotifications = { navController.navigate(Routes.C_NOTIFICATIONS) },
                                onLogout = viewModel::logout
                            )
                        }
                        composable(
                            route = Routes.C_GALLERY,
                            arguments = listOf(
                                navArgument("eventId") { type = NavType.StringType },
                                navArgument("filter") { type = NavType.StringType; defaultValue = "ALL" }
                            )
                        ) { entry ->
                            val rawEventId = entry.arguments?.getString("eventId").orEmpty()
                            val filterKey = entry.arguments?.getString("filter").orEmpty().ifBlank { "ALL" }
                            val resolvedEventId = if (rawEventId == "none") primaryEvent?.id.orEmpty() else rawEventId
                            val event = events.firstOrNull { it.id == resolvedEventId }
                            val eventPhotos = remember(allPhotos, resolvedEventId) {
                                allPhotos.filter { it.eventId == resolvedEventId }
                            }
                            ClientGalleryScreen(
                                event = event,
                                photos = eventPhotos,
                                initialFilterKey = filterKey,
                                isBusy = isBusy,
                                onGalleryOpened = viewModel::onClientOpenedEvent,
                                onBack = { navController.popBackStack() },
                                onToggleSelection = viewModel::toggleClientSelection,
                                onSubmitFinalSelection = viewModel::submitFinalSelection
                            )
                        }
                        composable(Routes.C_SELECTIONS) {
                            val event = primaryEvent
                            val eventPhotos = remember(allPhotos, event?.id) {
                                allPhotos.filter { it.eventId == event?.id }
                            }
                            ClientGalleryScreen(
                                event = event,
                                photos = eventPhotos,
                                initialFilterKey = "ALBUM",
                                isBusy = isBusy,
                                onGalleryOpened = viewModel::onClientOpenedEvent,
                                onBack = null,
                                onToggleSelection = viewModel::toggleClientSelection,
                                onSubmitFinalSelection = viewModel::submitFinalSelection
                            )
                        }
                        composable(Routes.C_STATUS) {
                            val messagesMap = events.associate { ev ->
                                val list by remember(ev.id) { viewModel.observeMessages(ev.id) }
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                ev.id to list
                            }
                            ClientSelectionStatusScreen(
                                events = events,
                                allPhotos = allPhotos,
                                messagesByEvent = { eid -> messagesMap[eid].orEmpty() },
                                onSendMessage = viewModel::sendEventMessage,
                                onOpenGallery = { eid -> navController.navigate(Routes.clientGallery(eid, "ALL")) }
                            )
                        }
                        composable(Routes.C_NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = notifications,
                                onBack = { navController.popBackStack() },
                                onMarkRead = viewModel::markNotificationRead,
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onOpenEvent = { eid -> navController.navigate(Routes.clientGallery(eid, "ALL")) }
                            )
                        }
                    }
                }
            }
        }
    }
}
