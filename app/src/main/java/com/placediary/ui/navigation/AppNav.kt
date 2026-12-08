package com.placediary.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.placediary.data.repository.AuthState
import com.placediary.ui.appViewModel
import com.placediary.ui.auth.LoginScreen
import com.placediary.ui.auth.PermissionsScreen
import com.placediary.ui.checkin.CheckInScreen
import com.placediary.ui.checkin.CheckInSuccessScreen
import com.placediary.ui.checkin.CheckInViewModel
import com.placediary.ui.checkin.PlaceNameScreen
import com.placediary.ui.checkin.PlacePickerScreen
import com.placediary.ui.checkin.PlacePin
import com.placediary.ui.components.BottomNavBar
import com.placediary.ui.components.MainTab
import com.placediary.ui.components.PdSnackbarHost
import com.placediary.ui.groups.GroupDetailScreen
import com.placediary.ui.groups.GroupFormScreen
import com.placediary.ui.groups.GroupSettingsScreen
import com.placediary.ui.groups.GroupsScreen
import com.placediary.ui.groups.JoinGroupScreen
import com.placediary.ui.home.HomeScreen
import com.placediary.ui.journal.JournalScreen
import com.placediary.ui.journal.JournalTab
import com.placediary.ui.journal.MemoryDetailScreen
import com.placediary.ui.notifications.NotificationsScreen
import com.placediary.ui.profile.ProfileScreen
import com.placediary.ui.profile.SettingsScreen
import com.placediary.ui.rememberContainer
import com.placediary.ui.theme.BgCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private object Routes {
    const val LOGIN = "login"
    const val PERMISSIONS = "permissions"
    const val HOME = "home"
    const val GROUPS = "groups"
    const val PROFILE = "profile"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val JOURNAL = "journal/{tab}"
    const val MEMORY = "memory/{id}"
    const val GROUP_FORM = "group_form?editId={editId}"
    const val GROUP_JOIN = "group_join?code={code}"
    const val GROUP_DETAIL = "group/{id}"
    const val GROUP_SETTINGS = "group_settings/{id}"
    const val CHECKIN_FLOW = "checkin_flow"
    const val CHECKIN = "checkin?editId={editId}&groupId={groupId}&placeId={placeId}"
    const val PLACE_PICKER = "place_picker"
    const val PLACE_NAME = "place_name"
    const val CHECKIN_SUCCESS = "checkin_success/{id}"

    fun journal(tab: JournalTab = JournalTab.All) = "journal/${tab.name}"
    fun memory(id: String) = "memory/$id"
    fun groupForm(editId: String? = null) = if (editId == null) "group_form" else "group_form?editId=$editId"
    fun groupJoin() = "group_join"
    fun groupDetail(id: String) = "group/$id"
    fun groupSettings(id: String) = "group_settings/$id"
    fun checkIn(editId: String? = null, groupId: String? = null, placeId: String? = null): String {
        val query = listOfNotNull(
            editId?.let { "editId=$it" }, groupId?.let { "groupId=$it" }, placeId?.let { "placeId=$it" },
        ).joinToString("&")
        return if (query.isEmpty()) "checkin" else "checkin?$query"
    }
}

/** Tab của thanh điều hướng dưới tương ứng với màn hình hiện tại; null = ẩn thanh dưới. */
private fun tabFor(route: String?): MainTab? = when (route) {
    Routes.HOME, Routes.JOURNAL, Routes.NOTIFICATIONS -> MainTab.Home
    Routes.GROUPS, Routes.GROUP_DETAIL -> MainTab.Groups
    Routes.PROFILE -> MainTab.Profile
    else -> null
}

private sealed interface Startup {
    data object SignedOut : Startup
    data object NeedsPermissions : Startup
    data object Ready : Startup
}

@Composable
fun AppRoot() {
    val container = rememberContainer()
    val startup by produceState<Startup?>(null, container) {
        combine(container.authRepository.state, container.sessionStore.onboardingDone) { auth, onboarded ->
            when {
                auth is AuthState.SignedOut -> Startup.SignedOut
                !onboarded -> Startup.NeedsPermissions
                else -> Startup.Ready
            }
        }.collect { value = it }
    }

    val state = startup
    if (state == null) {
        Box(Modifier.fillMaxSize().background(BgCanvas))
        return
    }
    val initial = remember { state }
    AppNavHost(initial, state)
}

@Composable
private fun AppNavHost(initial: Startup, current: Startup) {
    val navController = rememberNavController()
    val container = rememberContainer()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val startDestination = when (initial) {
        Startup.SignedOut -> Routes.LOGIN
        Startup.NeedsPermissions -> Routes.PERMISSIONS
        Startup.Ready -> Routes.HOME
    }

    // Đăng nhập / đăng xuất / xong màn xin quyền đều đổi trạng thái → chuyển màn tương ứng
    LaunchedEffect(current) {
        val target = when (current) {
            Startup.SignedOut -> Routes.LOGIN
            Startup.NeedsPermissions -> Routes.PERMISSIONS
            Startup.Ready -> Routes.HOME
        }
        val isOnboardingRoute = route == Routes.LOGIN || route == Routes.PERMISSIONS
        val needsMove = when (current) {
            Startup.SignedOut -> route != Routes.LOGIN
            Startup.NeedsPermissions -> route != Routes.PERMISSIONS
            Startup.Ready -> isOnboardingRoute
        }
        if (route != null && needsMove) navController.navigate(target) { popUpTo(0) { inclusive = true } }
    }

    /** Xóa kỷ niệm có 5 giây hoàn tác; hết giờ thì mới gửi việc xóa lên máy chủ. */
    fun onMemoryDeleted(id: String, previousState: Int) {
        navController.popBackStack()
        scope.launch {
            val timer = launch { delay(5_000); snackbar.currentSnackbarData?.dismiss() }
            val result = snackbar.showSnackbar("Đã xóa kỷ niệm", "Hoàn tác", duration = SnackbarDuration.Indefinite)
            timer.cancel()
            if (result == SnackbarResult.ActionPerformed) container.diaryRepository.undoDelete(id, previousState)
            else container.diaryRepository.commitDelete()
        }
    }

    Scaffold(
        containerColor = BgCanvas,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
        snackbarHost = { PdSnackbarHost(snackbar, Modifier.padding(bottom = if (tabFor(route) != null) 0.dp else 8.dp)) },
        bottomBar = {
            tabFor(route)?.let { tab ->
                BottomNavBar(tab) { target -> navController.openTab(target) }
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = startDestination, modifier = Modifier.padding(padding)) {
            composable(Routes.LOGIN) { LoginScreen() }
            composable(Routes.PERMISSIONS) { PermissionsScreen() }

            composable(Routes.HOME) {
                HomeScreen(
                    onCheckIn = { navController.navigate(Routes.checkIn()) },
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                    onOpenProfile = { navController.openTab(MainTab.Profile) },
                    onOpenJournal = { navController.navigate(Routes.journal()) },
                    onOpenMemory = { navController.navigate(Routes.memory(it)) },
                )
            }
            composable(Routes.JOURNAL, arguments = listOf(navArgument("tab") { type = NavType.StringType })) { entry ->
                val tab = entry.arguments?.getString("tab")?.let { runCatching { JournalTab.valueOf(it) }.getOrNull() } ?: JournalTab.All
                JournalScreen(
                    initialTab = tab,
                    onBack = { navController.popBackStack() },
                    onOpenMemory = { navController.navigate(Routes.memory(it)) },
                    onCheckIn = { navController.navigate(Routes.checkIn()) },
                )
            }
            composable(Routes.MEMORY, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                MemoryDetailScreen(
                    id = entry.arguments!!.getString("id")!!,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.checkIn(editId = it)) },
                    onDeleted = ::onMemoryDeleted,
                )
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenMemory = { navController.navigate(Routes.memory(it)) },
                    onOpenGroup = { navController.navigate(Routes.groupDetail(it)) },
                    onCheckInAt = { navController.navigate(Routes.checkIn(placeId = it)) },
                )
            }

            composable(Routes.GROUPS) {
                GroupsScreen(
                    onCreate = { navController.navigate(Routes.groupForm()) },
                    onJoin = { navController.navigate(Routes.groupJoin()) },
                    onOpenGroup = { navController.navigate(Routes.groupDetail(it)) },
                )
            }
            composable(
                Routes.GROUP_FORM,
                arguments = listOf(navArgument("editId") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                val editId = entry.arguments?.getString("editId")
                GroupFormScreen(
                    editId = editId,
                    onBack = { navController.popBackStack() },
                    onDone = { id ->
                        if (editId != null) navController.popBackStack()
                        else navController.navigate(Routes.groupDetail(id)) { popUpTo(Routes.GROUPS) }
                    },
                )
            }
            composable(
                Routes.GROUP_JOIN,
                arguments = listOf(navArgument("code") { type = NavType.StringType; defaultValue = "" }),
            ) { entry ->
                JoinGroupScreen(
                    initialCode = entry.arguments?.getString("code").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onJoined = { id -> navController.navigate(Routes.groupDetail(id)) { popUpTo(Routes.GROUPS) } },
                )
            }
            composable(Routes.GROUP_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val id = entry.arguments!!.getString("id")!!
                GroupDetailScreen(
                    groupId = id,
                    onBack = { navController.popBackStack() },
                    onSettings = { navController.navigate(Routes.groupSettings(id)) },
                    onOpenMemory = { navController.navigate(Routes.memory(it)) },
                    onCheckIn = { navController.navigate(Routes.checkIn(groupId = id)) },
                )
            }
            composable(Routes.GROUP_SETTINGS, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val id = entry.arguments!!.getString("id")!!
                GroupSettingsScreen(
                    groupId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.groupForm(editId = id)) },
                    onLeftGroup = { navController.popBackStack(Routes.GROUPS, inclusive = false) },
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    onOpenGroups = { navController.openTab(MainTab.Groups) },
                    onOpenJournal = { navController.navigate(Routes.journal()) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                )
            }
            composable(Routes.SETTINGS) { SettingsScreen(onBack = { navController.popBackStack() }) }

            checkInGraph(navController)
        }
    }
}

/** Luồng Check-in: các màn hình dùng chung một CheckInViewModel gắn với graph. */
private fun androidx.navigation.NavGraphBuilder.checkInGraph(
    navController: NavController,
) {
    navigation(startDestination = Routes.CHECKIN, route = Routes.CHECKIN_FLOW) {
        composable(
            Routes.CHECKIN,
            arguments = listOf("editId", "groupId", "placeId").map {
                navArgument(it) { type = NavType.StringType; nullable = true; defaultValue = null }
            },
        ) { entry ->
            val vm = entry.flowViewModel(navController)
            androidx.compose.runtime.LaunchedEffect(Unit) {
                vm.start(entry.arguments?.getString("editId"), entry.arguments?.getString("groupId"), entry.arguments?.getString("placeId"))
            }
            CheckInScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onPickPlace = { navController.navigate(Routes.PLACE_PICKER) },
                onSaved = { id, isEdit ->
                    if (isEdit) navController.popBackStack(Routes.CHECKIN_FLOW, inclusive = true)
                    else navController.navigate("checkin_success/$id") { popUpTo(Routes.CHECKIN) { inclusive = true } }
                },
            )
        }
        composable(Routes.PLACE_PICKER) { entry ->
            val vm = entry.flowViewModel(navController)
            PlacePickerScreen(
                onBack = { navController.popBackStack() },
                onPlaceChosen = { vm.setPlace(it); navController.popBackStack() },
                onCreatePlace = { point ->
                    vm.pin = PlacePin(point?.latitude, point?.longitude, "")
                    navController.navigate(Routes.PLACE_NAME)
                },
            )
        }
        composable(Routes.PLACE_NAME) { entry ->
            val vm = entry.flowViewModel(navController)
            PlaceNameScreen(
                pin = vm.pin,
                onBack = { navController.popBackStack() },
                onConfirm = { vm.setPlace(it); navController.popBackStack(Routes.CHECKIN, inclusive = false) },
            )
        }
        composable(Routes.CHECKIN_SUCCESS, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
            val vm = entry.flowViewModel(navController)
            val id = entry.arguments!!.getString("id")!!
            CheckInSuccessScreen(
                checkInId = id,
                savedOffline = vm.savedOffline,
                onViewMemory = { navController.navigate(Routes.memory(it)) { popUpTo(Routes.HOME) } },
                onHome = { navController.popBackStack(Routes.HOME, inclusive = false) },
            )
        }
    }
}

@Composable
private fun NavBackStackEntry.flowViewModel(navController: NavController): CheckInViewModel {
    val parent = remember(this) { navController.getBackStackEntry(Routes.CHECKIN_FLOW) }
    return appViewModel(owner = parent) { CheckInViewModel(it) }
}

private fun NavController.openTab(tab: MainTab) {
    val route = when (tab) {
        MainTab.Home -> Routes.HOME
        MainTab.Groups -> Routes.GROUPS
        MainTab.Profile -> Routes.PROFILE
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
