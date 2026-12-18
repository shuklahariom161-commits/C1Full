package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CommunitiesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.screens.YouScreen
import com.example.ui.state.CampusOneUiState
import com.example.ui.state.CampusOneViewModel
import com.example.ui.state.MainTab
import com.example.ui.theme.CampusOneTheme

object CampusRoutes {
  const val CHATS = "chats"
  const val UPDATES = "updates"
  const val COMMUNITIES = "communities"
  const val NOTIFICATIONS = "notifications"
  const val YOU = "you"
}

private data class NavDestinationMeta(
  val tab: MainTab,
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val mainDestinations = listOf(
  NavDestinationMeta(
    tab = MainTab.CHATS,
    route = CampusRoutes.CHATS,
    label = "Chats",
    selectedIcon = Icons.Rounded.ChatBubble,
    unselectedIcon = Icons.Outlined.ChatBubbleOutline,
  ),
  NavDestinationMeta(
    tab = MainTab.UPDATES,
    route = CampusRoutes.UPDATES,
    label = "Updates",
    selectedIcon = Icons.Rounded.Campaign,
    unselectedIcon = Icons.Outlined.Campaign,
  ),
  NavDestinationMeta(
    tab = MainTab.COMMUNITIES,
    route = CampusRoutes.COMMUNITIES,
    label = "Communities",
    selectedIcon = Icons.Rounded.Groups,
    unselectedIcon = Icons.Outlined.Groups,
  ),
  NavDestinationMeta(
    tab = MainTab.NOTIFICATIONS,
    route = CampusRoutes.NOTIFICATIONS,
    label = "Notifications",
    selectedIcon = Icons.Rounded.Notifications,
    unselectedIcon = Icons.Outlined.Notifications,
  ),
  NavDestinationMeta(
    tab = MainTab.YOU,
    route = CampusRoutes.YOU,
    label = "You",
    selectedIcon = Icons.Rounded.Person,
    unselectedIcon = Icons.Outlined.PersonOutline,
  ),
)

@Composable
fun CampusOneApp(
  viewModel: CampusOneViewModel = viewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.snackbarMessage) {
    val msg = state.snackbarMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.consumeSnackbar()
    }
  }

  CampusOneTheme(themeMode = state.themeMode) {
    val isAuthenticatedOrPreview = state.session != null && state.currentUser != null

    val activeCall = state.activeCall
    Crossfade(
      targetState = when {
        !isAuthenticatedOrPreview -> "auth"
        activeCall != null -> "call"
        state.isAdminDashboardOpen -> "admin"
        else -> "main"
      },
      label = "root_shell_transition",
    ) { shellMode ->
      when (shellMode) {
        "auth" -> {
          AuthScreen(
            state = state,
            onEmailChange = viewModel::updateAuthEmail,
            onSubmitEmail = viewModel::submitCollegeEmail,
            onOtpChange = viewModel::updateOtpInput,
            onSubmitOtp = viewModel::submitEmailVerificationCode,
            onCompleteOnboarding = viewModel::completeFirstTimeOnboarding,
            onBackToEmail = viewModel::backToEmailEntry,
            onThemeModeChange = viewModel::setThemeMode,
            onEnterPreviewMode = { viewModel.enterUiPreviewMode() },
          )
        }
        "call" -> {
          if (activeCall != null) {
            CallScreen(
              session = activeCall,
              onEndCall = viewModel::endCall,
            )
          }
        }
        "admin" -> {
          AdminDashboardScreen(
            state = state,
            onBack = viewModel::closeAdminDashboard,
            onToggleUserStatus = viewModel::adminToggleUserStatus,
            onPublishBroadcast = viewModel::adminPublishBroadcast,
            onResolveReport = viewModel::adminResolveReport,
          )
        }
        else -> {
          MainNavigationShell(
            state = state,
            snackbarHostState = snackbarHostState,
            viewModel = viewModel,
          )
        }
      }
    }
  }
}

@Composable
private fun MainNavigationShell(
  state: CampusOneUiState,
  snackbarHostState: SnackbarHostState,
  viewModel: CampusOneViewModel,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: CampusRoutes.CHATS

  fun navigateToTab(dest: NavDestinationMeta) {
    viewModel.selectTab(dest.tab)
    navController.navigate(dest.route) {
      popUpTo(CampusRoutes.CHATS) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp
    val isInPhoneChatDetail = !useNavigationRail &&
      currentRoute == CampusRoutes.CHATS &&
      state.selectedChatId != null

    Scaffold(
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useNavigationRail && !isInPhoneChatDetail) {
          NavigationBar(
            windowInsets = WindowInsets.navigationBars,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
          ) {
            mainDestinations.forEach { dest ->
              val selected = currentRoute == dest.route
              val badgeCount = when (dest.tab) {
                MainTab.CHATS -> state.totalUnreadChats
                MainTab.NOTIFICATIONS -> state.totalUnreadNotifications
                else -> 0
              }
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(dest) },
                icon = {
                  NavIconWithBadge(
                    icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    label = dest.label,
                    badgeCount = badgeCount,
                  )
                },
                label = {
                  Text(
                    text = dest.label,
                    maxLines = 1,
                  )
                },
                modifier = Modifier.testTag("bottom_nav_${dest.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            header = {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
              ) {
                Image(
                  painter = painterResource(id = R.drawable.ic_campus_one_logo),
                  contentDescription = stringResource(id = R.string.cd_app_logo),
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "MITS",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            },
          ) {
            mainDestinations.forEach { dest ->
              val selected = currentRoute == dest.route
              val badgeCount = when (dest.tab) {
                MainTab.CHATS -> state.totalUnreadChats
                MainTab.NOTIFICATIONS -> state.totalUnreadNotifications
                else -> 0
              }
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(dest) },
                icon = {
                  NavIconWithBadge(
                    icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    label = dest.label,
                    badgeCount = badgeCount,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("rail_nav_${dest.route}"),
              )
            }
          }
          HorizontalDivider(
            modifier = Modifier
              .width(1.dp)
              .fillMaxHeight(),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
          )
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = CampusRoutes.CHATS,
          ) {
            composable(CampusRoutes.CHATS) {
              ChatsScreen(
                state = state,
                onSearchChange = viewModel::updateChatSearch,
                onFilterSelect = viewModel::selectChatFilter,
                onOpenChat = viewModel::openChat,
                onCloseChat = viewModel::closeChatDetail,
                onTogglePin = viewModel::togglePinChat,
                onToggleArchive = viewModel::toggleArchiveChat,
                onSendMessage = viewModel::sendChatMessage,
                onStartCall = viewModel::startCall,
                onStartNewChat = viewModel::startNewConnectionChat,
                onOpenAdminPreview = viewModel::openAdminDashboard,
                onRefresh = { viewModel.refreshSection(MainTab.CHATS) },
              )
            }
            composable(CampusRoutes.UPDATES) {
              UpdatesScreen(
                state = state,
                onSelectCategory = viewModel::selectUpdateCategory,
                onPostMyStatus = viewModel::postMyStatus,
                onViewStory = viewModel::markStoryViewed,
                onToggleAcknowledge = viewModel::toggleAcknowledgeUpdate,
                onRefresh = { viewModel.refreshSection(MainTab.UPDATES) },
              )
            }
            composable(CampusRoutes.COMMUNITIES) {
              CommunitiesScreen(
                state = state,
                onSearchChange = viewModel::updateCommunitySearch,
                onSelectDiscoverTab = viewModel::setCommunityDiscoverTab,
                onToggleJoin = viewModel::toggleJoinCommunity,
                onCreateCommunity = viewModel::createCommunity,
                onRefresh = { viewModel.refreshSection(MainTab.COMMUNITIES) },
              )
            }
            composable(CampusRoutes.NOTIFICATIONS) {
              NotificationsScreen(
                state = state,
                onSelectFilter = viewModel::selectNotificationFilter,
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onHandleInvite = viewModel::handleGroupInvite,
                onRefresh = { viewModel.refreshSection(MainTab.NOTIFICATIONS) },
              )
            }
            composable(CampusRoutes.YOU) {
              YouScreen(
                state = state,
                onThemeModeChange = viewModel::setThemeMode,
                onUpdateProfile = viewModel::updateUserProfile,
                onUpdatePrivacy = viewModel::updatePrivacySettings,
                onToggleMentorship = viewModel::toggleAlumniMentorship,
                onSwitchPreviewRole = viewModel::switchPreviewRoleLayout,
                onOpenPreviewOnboarding = viewModel::openPreviewOnboarding,
                onOpenAdminDashboard = viewModel::openAdminDashboard,
                onSignOut = viewModel::signOut,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NavIconWithBadge(
  icon: ImageVector,
  label: String,
  badgeCount: Int,
) {
  if (badgeCount > 0) {
    BadgedBox(
      badge = {
        Badge {
          Text(text = if (badgeCount > 99) "99+" else badgeCount.toString())
        }
      },
    ) {
      Icon(imageVector = icon, contentDescription = label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = label)
  }
}
