package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.firebase.PosRepository
import com.example.data.model.StaffRole
import com.example.ui.components.LiveSyncPulseBadge
import com.example.ui.components.PostSubmitDispatchDialog
import com.example.ui.components.RoleSwitcherSheet
import com.example.ui.screens.AnalyticsHistoryScreen
import com.example.ui.screens.GatehouseInputScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.PackagesTrackingScreen
import com.example.ui.screens.PatrolQrScreen
import com.example.ui.theme.PosSekolahTheme
import com.example.viewmodel.PosViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_PATROL = "patrol"
const val ROUTE_GATEHOUSE = "gatehouse"
const val ROUTE_PACKAGES = "packages"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_NOTIFICATIONS = "notifications"

private data class PosNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val posDestinations = listOf(
    PosNavDestination(ROUTE_PATROL, "Patroli", Icons.Rounded.QrCodeScanner, Icons.Outlined.QrCodeScanner),
    PosNavDestination(ROUTE_GATEHOUSE, "Pos Input", Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    PosNavDestination(ROUTE_PACKAGES, "Paket", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    PosNavDestination(ROUTE_ANALYTICS, "Analitik", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    PosNavDestination(ROUTE_NOTIFICATIONS, "Notif", Icons.Rounded.Notifications, Icons.Outlined.Notifications)
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PosSekolahTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            PosMainScaffold(
                currentUserId = user.uid,
                userEmail = user.email ?: "",
                userDisplayName = user.displayName ?: "Petugas Sekolah"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosMainScaffold(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val posViewModel: PosViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PosViewModel(
                    repository = PosRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val profileState by posViewModel.userProfileState.collectAsStateWithLifecycle()
    val patrolLogsState by posViewModel.patrolLogsState.collectAsStateWithLifecycle()
    val packagesState by posViewModel.packagesState.collectAsStateWithLifecycle()
    val guestLogsState by posViewModel.guestLogsState.collectAsStateWithLifecycle()
    val employeeLogsState by posViewModel.employeeLogsState.collectAsStateWithLifecycle()
    val notificationsState by posViewModel.notificationsState.collectAsStateWithLifecycle()
    val isSubmitting by posViewModel.isSubmitting.collectAsStateWithLifecycle()
    val postSubmitAction by posViewModel.postSubmitAction.collectAsStateWithLifecycle()
    val feedbackMessage by posViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val userProfile = (profileState as? UiState.Success)?.data
    val activeRole = userProfile?.roleEnum() ?: StaffRole.SATPAM

    val unreadCount = remember(notificationsState, activeRole) {
        val list = (notificationsState as? UiState.Success)?.data ?: emptyList()
        list.count { n ->
            !n.acknowledged && (activeRole.name in n.targetRoles || activeRole.name in n.ccRoles)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            posViewModel.clearFeedbackMessage()
        }
    }

    var showRoleSwitcher by remember { mutableStateOf(false) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Pos Sekolah",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LiveSyncPulseBadge()
                        }
                    },
                    actions = {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { showRoleSwitcher = true }
                                .testTag("role_switcher_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeRole.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Ganti peran stakeholder",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        posDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    val iconVec = if (selected) dest.selectedIcon else dest.unselectedIcon
                                    if (dest.route == ROUTE_NOTIFICATIONS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                            Icon(iconVec, contentDescription = dest.label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = dest.label)
                                    }
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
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
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        posDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    val iconVec = if (selected) dest.selectedIcon else dest.unselectedIcon
                                    if (dest.route == ROUTE_NOTIFICATIONS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                            Icon(iconVec, contentDescription = dest.label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_PATROL,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(ROUTE_PATROL) {
                                PatrolQrScreen(
                                    patrolLogsState = patrolLogsState,
                                    userProfile = userProfile,
                                    isSubmitting = isSubmitting,
                                    onSubmitPatrol = { code, name, status, chrono, photo, onDone ->
                                        posViewModel.submitPatrol(
                                            checkpointCode = code,
                                            checkpointName = name,
                                            status = status,
                                            chronology = chrono,
                                            photoBase64 = photo,
                                            profile = userProfile,
                                            onDone = onDone
                                        )
                                    }
                                )
                            }

                            composable(ROUTE_GATEHOUSE) {
                                GatehouseInputScreen(
                                    activeRole = activeRole,
                                    isSubmitting = isSubmitting,
                                    onSubmitPackages = { drafts, onDone ->
                                        posViewModel.submitPackages(drafts, activeRole, onDone)
                                    },
                                    onSubmitGuests = { drafts, onDone ->
                                        posViewModel.submitGuests(drafts, activeRole, onDone)
                                    },
                                    onSubmitEmployees = { drafts, onDone ->
                                        posViewModel.submitEmployees(drafts, activeRole, onDone)
                                    }
                                )
                            }

                            composable(ROUTE_PACKAGES) {
                                PackagesTrackingScreen(
                                    packagesState = packagesState,
                                    activeRole = activeRole,
                                    userProfile = userProfile,
                                    isSubmitting = isSubmitting,
                                    onHandoverPackage = { pkg, pickedBy, photo, onDone ->
                                        posViewModel.handoverPackage(pkg, pickedBy, photo, onDone)
                                    }
                                )
                            }

                            composable(ROUTE_ANALYTICS) {
                                AnalyticsHistoryScreen(
                                    activeRole = activeRole,
                                    patrolLogsState = patrolLogsState,
                                    packagesState = packagesState,
                                    guestLogsState = guestLogsState,
                                    employeeLogsState = employeeLogsState
                                )
                            }

                            composable(ROUTE_NOTIFICATIONS) {
                                NotificationsSettingsScreen(
                                    notificationsState = notificationsState,
                                    userProfile = userProfile,
                                    activeRole = activeRole,
                                    isSubmitting = isSubmitting,
                                    onAcknowledge = { notifId ->
                                        posViewModel.acknowledgeNotification(notifId)
                                    },
                                    onSaveSettings = { name, wa, email, groupUrl, role, levels ->
                                        posViewModel.saveSettings(name, wa, email, groupUrl, role, levels)
                                    },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRoleSwitcher) {
        RoleSwitcherSheet(
            currentRole = activeRole,
            onSelectRole = { newRole -> posViewModel.switchRole(newRole, userProfile) },
            onDismiss = { showRoleSwitcher = false }
        )
    }

    postSubmitAction?.let { action ->
        PostSubmitDispatchDialog(
            action = action,
            profile = userProfile,
            onMarkGaEmailSent = { patrolId ->
                posViewModel.markPatrolEmailDispatched(patrolId)
            },
            onDismiss = { posViewModel.clearPostSubmitAction() }
        )
    }
}
