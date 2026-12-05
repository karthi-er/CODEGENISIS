package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.CodeGenesisRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.data.model.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CentersHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EngineerStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkspaceIdeScreen
import com.example.ui.theme.CodeGenesisTheme
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CodeGenesisViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val DASHBOARD = "dashboard"
    const val ENGINEER = "engineer"
    const val WORKSPACE = "workspace"
    const val CENTERS = "centers"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

private val TOP_DESTINATIONS = listOf(
    NavDestination(Routes.DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, "nav_dashboard"),
    NavDestination(Routes.ENGINEER, R.string.nav_engineer, Icons.Filled.AutoAwesome, "nav_engineer"),
    NavDestination(Routes.WORKSPACE, R.string.nav_workspace, Icons.Filled.Code, "nav_workspace"),
    NavDestination(Routes.CENTERS, R.string.nav_centers, Icons.Filled.Hub, "nav_centers"),
    NavDestination(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent BEFORE any UI or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CodeGenesisTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MidnightNavy
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            CodeGenesisShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userName = user.displayName.orEmpty()
            )
        }
    }
}

@Composable
fun CodeGenesisShell(
    currentUserId: String,
    userEmail: String,
    userName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CodeGenesisViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CodeGenesisViewModel(CodeGenesisRepository(db), currentUserId)
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
    val selectedFileId by viewModel.selectedFileId.collectAsStateWithLifecycle()
    val files by viewModel.activeFiles.collectAsStateWithLifecycle()
    val agentTasks by viewModel.activeAgentTasks.collectAsStateWithLifecycle()
    val agentLogs by viewModel.activeAgentLogs.collectAsStateWithLifecycle()
    val executionLogs by viewModel.activeExecutionLogs.collectAsStateWithLifecycle()
    val debugHistory by viewModel.activeDebugHistory.collectAsStateWithLifecycle()
    val testResults by viewModel.activeTestResults.collectAsStateWithLifecycle()
    val requirements by viewModel.activeRequirements.collectAsStateWithLifecycle()
    val versions by viewModel.activeVersions.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val liveStream by viewModel.liveAgentStream.collectAsStateWithLifecycle()
    val isActionRunning by viewModel.isActionRunning.collectAsStateWithLifecycle()
    val statusMessage by viewModel.actionStatusMessage.collectAsStateWithLifecycle()

    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val activeProject = projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 820.dp

        Scaffold(
            containerColor = MidnightNavy,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = DeepSlateNavy,
                        tonalElevation = 0.dp
                    ) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MidnightNavy,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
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
                        containerColor = DeepSlateNavy
                    ) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MidnightNavy,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            projectsState = projectsState,
                            selectedProjectId = selectedProjectId,
                            agentTasks = agentTasks,
                            onQuickBuild = { name, prompt, stack ->
                                viewModel.startAutonomousBuild(name, prompt, stack)
                            },
                            onSelectProject = { viewModel.selectProject(it) },
                            onOpenWorkspace = {
                                viewModel.selectProject(it)
                                navigateTo(Routes.WORKSPACE)
                            },
                            onNavigateToEngineer = { navigateTo(Routes.ENGINEER) }
                        )
                    }
                    composable(Routes.ENGINEER) {
                        EngineerStudioScreen(
                            activeProject = activeProject,
                            agentTasks = agentTasks,
                            liveAgentStream = liveStream,
                            isActionRunning = isActionRunning,
                            onStartBuild = { name, prompt, stack ->
                                viewModel.startAutonomousBuild(name, prompt, stack)
                            },
                            onApproveGate = { viewModel.approveBuildGate() },
                            onCancelGate = { viewModel.cancelBuildGate() },
                            onOpenWorkspace = { navigateTo(Routes.WORKSPACE) }
                        )
                    }
                    composable(Routes.WORKSPACE) {
                        WorkspaceIdeScreen(
                            activeProject = activeProject,
                            files = files,
                            selectedFileId = selectedFileId,
                            agentLogs = agentLogs,
                            executionLogs = executionLogs,
                            testResults = testResults,
                            isActionRunning = isActionRunning,
                            onSelectFile = { viewModel.selectFile(it) },
                            onSaveFile = { file, content -> viewModel.saveEditedFile(file, content) },
                            onRunSandbox = { viewModel.runSandboxValidation() },
                            onDebugFile = { file, err -> viewModel.debugActiveFile(file, err) },
                            onRunTests = { viewModel.runAutomatedTests() },
                            onExportZip = { ctx, name -> viewModel.exportCurrentProjectZip(ctx, name) }
                        )
                    }
                    composable(Routes.CENTERS) {
                        CentersHubScreen(
                            activeProject = activeProject,
                            projectsState = projectsState,
                            files = files,
                            requirements = requirements,
                            debugHistory = debugHistory,
                            testResults = testResults,
                            agentTasks = agentTasks,
                            agentLogs = agentLogs,
                            versions = versions,
                            onDebugPrimaryFile = { file -> viewModel.debugActiveFile(file, "Manual Center Audit") },
                            onRunTests = { viewModel.runAutomatedTests() },
                            onSelectProject = { viewModel.selectProject(it) },
                            onDeleteProject = { viewModel.deleteProject(it) }
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            userEmail = userEmail,
                            userName = userName,
                            settings = settings,
                            onSaveSettings = { model, timeout, mem, gate, autoDbg ->
                                viewModel.saveSettings(model, timeout, mem, gate, autoDbg)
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
