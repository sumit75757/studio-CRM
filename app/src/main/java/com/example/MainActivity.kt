package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.signOutUser
import com.example.data.CrmRepository
import com.example.ui.CrmViewModel
import com.example.ui.components.TeamInviteSheet
import com.example.ui.screens.AccessoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InquiriesScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.theme.AptAuraTheme
import com.example.ui.theme.Rose50
import com.example.ui.theme.Rose700
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object InquiriesRoute

@Serializable
data object OrdersRoute

@Serializable
data object AccessoriesRoute

private data class NavTab(
    val labelRes: Int,
    val route: Any,
    val routeClass: kotlin.reflect.KClass<*>,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab(R.string.nav_dashboard, DashboardRoute, DashboardRoute::class, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavTab(R.string.nav_inquiries, InquiriesRoute, InquiriesRoute::class, Icons.Filled.Forum, Icons.Outlined.Forum, "nav_inquiries"),
    NavTab(R.string.nav_orders, OrdersRoute, OrdersRoute::class, Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag, "nav_orders"),
    NavTab(R.string.nav_accessories, AccessoriesRoute, AccessoriesRoute::class, Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt, "nav_accessories")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AptAuraTheme {
                AppRoot()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun AppRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        LoginScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedCrmShell(user = user)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCrmShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    var showTeamSheet by remember { mutableStateOf(false) }

    val viewModel: CrmViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CrmViewModel(
                    repository = CrmRepository(db),
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    fun navigateTo(route: Any) {
        navController.navigate(route) {
            popUpTo<DashboardRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_apt_aura_logo),
                                contentDescription = stringResource(R.string.brand_title),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column {
                                Text(
                                    text = uiState.activeStudio?.name ?: stringResource(R.string.brand_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.brand_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showTeamSheet = true },
                            enabled = uiState.activeStudio != null,
                            modifier = Modifier.testTag("team_invite_action_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GroupAdd,
                                contentDescription = stringResource(R.string.team_title),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                signOutUser(credentialManager, scope)
                            },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = stringResource(R.string.sign_out)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.routeClass) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NAV_TABS.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.routeClass) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    uiState.errorMessage?.let { err ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = Rose50,
                            border = BorderStroke(1.dp, Rose700.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Rose700,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.clearError() }) {
                                    Text("Dismiss", color = Rose700)
                                }
                            }
                        }
                    }

                    if (uiState.isBootstrapping) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = stringResource(R.string.loading_crm),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = DashboardRoute,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable<DashboardRoute> {
                                DashboardScreen(
                                    state = uiState,
                                    onNavigateToInquiries = { navigateTo(InquiriesRoute) },
                                    onNavigateToOrders = { navigateTo(OrdersRoute) },
                                    onAcceptInvite = { viewModel.acceptInvite(it) },
                                    onDismissInvite = { viewModel.dismissInvite(it) },
                                    onOpenTeamSheet = {
                                        if (uiState.activeStudio != null) showTeamSheet = true
                                    }
                                )
                            }
                            composable<InquiriesRoute> {
                                InquiriesScreen(
                                    inquiries = uiState.inquiries,
                                    isBusy = uiState.isBusy,
                                    onSaveInquiry = { inq, done -> viewModel.saveInquiry(inq, done) },
                                    onDeleteInquiry = { viewModel.deleteInquiry(it) },
                                    onConvertToOrder = { payload ->
                                        viewModel.queueConvertInquiry(payload)
                                        navigateTo(OrdersRoute)
                                    },
                                    onOpenLinkedOrder = { navigateTo(OrdersRoute) }
                                )
                            }
                            composable<OrdersRoute> {
                                OrdersScreen(
                                    orders = uiState.orders,
                                    isBusy = uiState.isBusy,
                                    pendingConvertInquiry = uiState.pendingConvertInquiry,
                                    onConsumeConvertInquiry = { viewModel.consumeConvertInquiry() },
                                    onSaveOrder = { ord, done -> viewModel.saveOrder(ord, done) },
                                    onToggleExpenseStatus = { ord, idx, updated ->
                                        viewModel.toggleExpenseStatus(ord, idx, updated)
                                    },
                                    onDeleteOrder = { viewModel.deleteOrder(it) }
                                )
                            }
                            composable<AccessoriesRoute> {
                                AccessoriesScreen(
                                    accessories = uiState.accessories,
                                    isBusy = uiState.isBusy,
                                    onSaveAccessory = { acc, done -> viewModel.saveAccessory(acc, done) },
                                    onDeleteAccessory = { viewModel.deleteAccessory(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTeamSheet) {
        uiState.activeStudio?.let { studio ->
            TeamInviteSheet(
                activeStudio = studio,
                allStudios = uiState.studios,
                isBusy = uiState.isBusy,
                onSelectStudio = { viewModel.selectStudio(it) },
                onInviteEmail = { email, done -> viewModel.inviteMember(email, done) },
                onRevokeInvite = { viewModel.revokeInvite(it) },
                onRemoveMember = { viewModel.removeMember(it) },
                onRenameStudio = { name, done -> viewModel.renameStudio(name, done) },
                onDismiss = { showTeamSheet = false }
            )
        }
    }
}
