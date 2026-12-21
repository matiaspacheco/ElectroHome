package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.util.DateFormatUtil
import com.example.data.local.DocumentEntity
import com.example.domain.model.ExperienceMode
import com.example.domain.model.RoadmapModules
import com.example.services.PdfReportGenerator
import com.example.services.PdfReportSections
import com.example.ui.navigation.ElectroHomeRoutes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.DocumentationScreen
import com.example.ui.screens.ElectricalScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PanelEditorScreen
import com.example.ui.screens.ProjectDetailScreen
import com.example.ui.screens.ProjectEditorScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RoadmapModuleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ElectroHomeTheme
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.EngineeringWorkspaceViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.PanelViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private val catalogViewModel: CatalogViewModel by viewModels()
    private val panelViewModel: PanelViewModel by viewModels()
    private val workspaceViewModel: EngineeringWorkspaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveFullscreen()

        setContent {
            val state by mainViewModel.uiState.collectAsStateWithLifecycle()
            ElectroHomeTheme(themeMode = state.preferences.themeMode) {
                ElectroHomeAppRoot(
                    viewModel = mainViewModel,
                    catalogViewModel = catalogViewModel,
                    panelViewModel = panelViewModel,
                    workspaceViewModel = workspaceViewModel
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveFullscreen()
        }
    }

    private fun configureImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topNavItems = listOf(
    TopNavItem(
        route = ElectroHomeRoutes.HOME,
        label = "Inicio",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopNavItem(
        route = ElectroHomeRoutes.PROJECTS,
        label = "Proyectos",
        selectedIcon = Icons.Rounded.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        testTag = "nav_projects"
    ),
    TopNavItem(
        route = ElectroHomeRoutes.PANEL,
        label = "Tablero",
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_panel"
    ),
    TopNavItem(
        route = ElectroHomeRoutes.CATALOG,
        label = "Catálogo",
        selectedIcon = Icons.Rounded.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_catalog"
    ),
    TopNavItem(
        route = ElectroHomeRoutes.SETTINGS,
        label = "Ajustes",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
private fun ElectroHomeAppRoot(
    viewModel: MainViewModel,
    catalogViewModel: CatalogViewModel,
    panelViewModel: PanelViewModel,
    workspaceViewModel: EngineeringWorkspaceViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val catalogState by catalogViewModel.uiState.collectAsStateWithLifecycle()
    val panelState by panelViewModel.uiState.collectAsStateWithLifecycle()
    val workspaceState by workspaceViewModel.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingPdfRecord by remember { mutableStateOf<DocumentEntity?>(null) }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(state.activeProject?.id) {
        state.activeProject?.id?.let { activeId ->
            workspaceViewModel.selectProject(activeId)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("No se pudo abrir el archivo destino.")
                    }
                }.onSuccess {
                    viewModel.notifyMessage("Copia de seguridad guardada correctamente")
                }.onFailure { err ->
                    viewModel.notifyMessage("Error al guardar respaldo: ${err.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("No se pudo leer el archivo seleccionado.")
                    }
                }.onSuccess { raw ->
                    viewModel.stageRestoreFromJson(raw)
                }.onFailure { err ->
                    viewModel.notifyMessage("Error al abrir respaldo: ${err.message}")
                }
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val bytes = pendingPdfBytes
        val record = pendingPdfRecord
        pendingPdfBytes = null
        pendingPdfRecord = null
        if (uri != null && bytes != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(bytes)
                        } ?: error("No se pudo abrir el archivo PDF destino.")
                    }
                }.onSuccess {
                    if (record != null) {
                        workspaceViewModel.recordGeneratedDocument(record)
                    } else {
                        workspaceViewModel.notifyMessage("Informe PDF guardado correctamente")
                    }
                }.onFailure { err ->
                    workspaceViewModel.notifyMessage("Error al guardar PDF: ${err.message}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        launch { viewModel.events.collect { snackbarHostState.showSnackbar(it) } }
        launch { catalogViewModel.events.collect { snackbarHostState.showSnackbar(it) } }
        launch { panelViewModel.events.collect { snackbarHostState.showSnackbar(it) } }
        launch { workspaceViewModel.events.collect { snackbarHostState.showSnackbar(it) } }
    }

    fun triggerFullBackupExport() {
        scope.launch {
            val json = viewModel.generateFullBackupJson()
            pendingExportJson = json
            exportLauncher.launch("electrohome_respaldo_${DateFormatUtil.formatFileTimestamp()}.json")
        }
    }

    fun triggerSingleProjectExport(projectId: String) {
        scope.launch {
            val json = viewModel.generateSingleProjectBackupJson(projectId)
            if (json != null) {
                pendingExportJson = json
                exportLauncher.launch("electrohome_proyecto_${DateFormatUtil.formatFileTimestamp()}.json")
            }
        }
    }

    fun triggerSavePdf(sections: PdfReportSections, versionTag: String) {
        if (isGeneratingPdf) return
        val project = workspaceState.activeProject ?: return
        isGeneratingPdf = true
        scope.launch {
            try {
                runCatching {
                    withContext(Dispatchers.Default) {
                        PdfReportGenerator.generate(
                            project = project,
                            rooms = workspaceState.rooms,
                            points = workspaceState.points,
                            circuits = workspaceState.circuits,
                            board = workspaceState.primaryBoard,
                            placements = workspaceState.primaryBoardPlacements,
                            connections = workspaceState.primaryBoardConnections,
                            devices = workspaceState.automationDevices,
                            rules = workspaceState.automationRules,
                            sections = sections,
                            versionTag = versionTag,
                            conduits = workspaceState.conduits,
                            circuitLinks = workspaceState.primaryBoardCircuitLinks
                        )
                    }
                }.onSuccess { result ->
                    val safeSlug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "proyecto" }
                    val fileName = "electrohome_${safeSlug}_${DateFormatUtil.formatFileTimestamp()}.pdf"
                    pendingPdfBytes = result.bytes
                    pendingPdfRecord = DocumentEntity(
                        id = UUID.randomUUID().toString(),
                        projectId = project.id,
                        title = "Informe Técnico — ${project.name}",
                        versionTag = versionTag,
                        sectionsCsv = sections.toCsv(),
                        pageCount = result.pageCount,
                        byteSize = result.bytes.size.toLong(),
                        notes = "Archivo: $fileName"
                    )
                    pdfExportLauncher.launch(fileName)
                }.onFailure { err ->
                    workspaceViewModel.notifyMessage("Error al generar PDF: ${err.message}")
                }
            } finally {
                isGeneratingPdf = false
            }
        }
    }

    fun triggerSharePdf(sections: PdfReportSections, versionTag: String) {
        if (isGeneratingPdf) return
        val project = workspaceState.activeProject ?: return
        isGeneratingPdf = true
        scope.launch {
            try {
                runCatching {
                    val generated = withContext(Dispatchers.Default) {
                        PdfReportGenerator.generate(
                            project = project,
                            rooms = workspaceState.rooms,
                            points = workspaceState.points,
                            circuits = workspaceState.circuits,
                            board = workspaceState.primaryBoard,
                            placements = workspaceState.primaryBoardPlacements,
                            connections = workspaceState.primaryBoardConnections,
                            devices = workspaceState.automationDevices,
                            rules = workspaceState.automationRules,
                            sections = sections,
                            versionTag = versionTag,
                            conduits = workspaceState.conduits,
                            circuitLinks = workspaceState.primaryBoardCircuitLinks
                        )
                    }
                    val safeSlug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "proyecto" }
                    val fileName = "electrohome_${safeSlug}_${DateFormatUtil.formatFileTimestamp()}.pdf"
                    val file = withContext(Dispatchers.IO) {
                        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
                        File(dir, fileName).apply { writeBytes(generated.bytes) }
                    }
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${BuildConfig.APPLICATION_ID}.fileprovider",
                        file
                    )
                    Triple(generated, fileName, uri)
                }.onSuccess { (generated, fileName, uri) ->
                    workspaceViewModel.recordGeneratedDocument(
                        DocumentEntity(
                            id = UUID.randomUUID().toString(),
                            projectId = project.id,
                            title = "Informe Técnico — ${project.name}",
                            versionTag = versionTag,
                            sectionsCsv = sections.toCsv(),
                            pageCount = generated.pageCount,
                            byteSize = generated.bytes.size.toLong(),
                            notes = "Compartido: $fileName"
                        )
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Informe Eléctrico — ${project.name}")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir informe PDF"))
                }.onFailure { err ->
                    workspaceViewModel.notifyMessage("Error al compartir PDF: ${err.message}")
                }
            } finally {
                isGeneratingPdf = false
            }
        }
    }

    fun navigateTopLevel(route: String) {
        if (currentRoute == route) return
        val startId = navController.graph.findStartDestination().id
        navController.navigate(route) {
            popUpTo(startId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun safePopBackStack() {
        val entry = navController.currentBackStackEntry
        if (entry != null &&
            entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            navController.previousBackStackEntry != null
        ) {
            navController.popBackStack()
        }
    }

    val showChrome = currentRoute in setOf(
        ElectroHomeRoutes.HOME,
        ElectroHomeRoutes.PROJECTS,
        ElectroHomeRoutes.PANEL,
        ElectroHomeRoutes.CATALOG,
        ElectroHomeRoutes.SETTINGS
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showChrome && useRail) {
                NavigationRail(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    topNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            topNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ElectroHomeRoutes.HOME,
                        enterTransition = { fadeIn(animationSpec = tween(200)) },
                        exitTransition = { fadeOut(animationSpec = tween(160)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                        popExitTransition = { fadeOut(animationSpec = tween(160)) }
                    ) {
                        composable(ElectroHomeRoutes.HOME) {
                            HomeScreen(
                                state = state,
                                onCreateProject = {
                                    navController.navigate(ElectroHomeRoutes.PROJECT_EDITOR_NEW)
                                },
                                onLoadDemoProject = { viewModel.createDemoProject() },
                                onOpenProjects = { navigateTopLevel(ElectroHomeRoutes.PROJECTS) },
                                onOpenProjectDetail = { id ->
                                    navController.navigate(ElectroHomeRoutes.projectDetail(id))
                                },
                                onOpenElectrical = { navController.navigate(ElectroHomeRoutes.ELECTRICAL) },
                                onOpenPanel = { navigateTopLevel(ElectroHomeRoutes.PANEL) },
                                onOpenAutomation = { navController.navigate(ElectroHomeRoutes.AUTOMATION) },
                                onOpenDocs = { navController.navigate(ElectroHomeRoutes.DOCUMENTATION) },
                                onOpenCatalog = { navigateTopLevel(ElectroHomeRoutes.CATALOG) },
                                onOpenSettings = { navigateTopLevel(ElectroHomeRoutes.SETTINGS) },
                                onOpenHelp = { navController.navigate(ElectroHomeRoutes.HELP) },
                                onOpenAbout = { navController.navigate(ElectroHomeRoutes.ABOUT) }
                            )
                        }

                        composable(ElectroHomeRoutes.PROJECTS) {
                            ProjectsScreen(
                                state = state,
                                onSearchChange = viewModel::setSearchQuery,
                                onFilterChange = viewModel::setSelectedFilter,
                                onCreateProject = {
                                    navController.navigate(ElectroHomeRoutes.PROJECT_EDITOR_NEW)
                                },
                                onLoadDemoProject = { viewModel.createDemoProject() },
                                onOpenDetail = { id ->
                                    navController.navigate(ElectroHomeRoutes.projectDetail(id))
                                },
                                onEditProject = { id ->
                                    navController.navigate(ElectroHomeRoutes.projectEditor(id))
                                },
                                onDuplicateProject = { id -> viewModel.duplicateProject(id) },
                                onToggleArchive = viewModel::toggleArchiveProject,
                                onDeleteProject = { id -> viewModel.deleteProject(id) }
                            )
                        }

                        composable(ElectroHomeRoutes.PANEL) {
                            PanelEditorScreen(
                                state = panelState,
                                onCreateProject = {
                                    navController.navigate(ElectroHomeRoutes.PROJECT_EDITOR_NEW)
                                },
                                onSelectBoard = panelViewModel::selectBoard,
                                onSaveBoard = panelViewModel::createOrUpdateBoard,
                                onDeleteBoard = panelViewModel::deleteBoard,
                                onAddCatalogComponent = panelViewModel::addComponentFromCatalog,
                                onSelectPlacement = panelViewModel::selectPlacement,
                                onMovePlacement = { id, r, m ->
                                    panelViewModel.movePlacement(id, r, m, pushUndo = true)
                                },
                                onRotateSelected = panelViewModel::rotateSelectedPlacement,
                                onDuplicateSelected = panelViewModel::duplicateSelectedPlacement,
                                onUpdatePlacementDetails = panelViewModel::updatePlacementDetails,
                                onDeleteSelected = panelViewModel::deleteSelectedPlacements,
                                onAlignRowLeft = panelViewModel::alignActiveRowLeft,
                                onDistributeRow = panelViewModel::distributeActiveRow,
                                onStartConnect = panelViewModel::startOrCancelConnectMode,
                                onAddConnection = panelViewModel::addConnection,
                                onUpdateConnection = panelViewModel::updateConnection,
                                onDeleteConnection = panelViewModel::deleteConnection,
                                onToggleShowConnectionPoints = panelViewModel::setShowConnectionPoints,
                                onUpdateTerminalAnchor = panelViewModel::updateSingleTerminalAnchor,
                                onResetTerminalAnchor = panelViewModel::resetSingleTerminalAnchor,
                                onResetAllTerminalAnchors = panelViewModel::resetAllTerminalAnchors,
                                onNotifyTerminalsSaved = panelViewModel::notifyTerminalsSaved,
                                onIncorporateCircuit = { c -> panelViewModel.incorporateCircuitToBoard(c) },
                                onUpdateCircuitLink = panelViewModel::updateCircuitLink,
                                onRemoveCircuitLink = panelViewModel::removeCircuitLink,
                                onSaveConduit = panelViewModel::saveConduit,
                                onDeleteConduit = panelViewModel::deleteConduit,
                                onSetEarthingScheme = panelViewModel::setEarthingScheme,
                                onUndo = panelViewModel::undo,
                                onRedo = panelViewModel::redo
                            )
                        }

                        composable(ElectroHomeRoutes.ELECTRICAL) {
                            ElectricalScreen(
                                state = workspaceState,
                                isGuidedMode = state.preferences.experienceMode == ExperienceMode.GUIADO,
                                onBack = ::safePopBackStack,
                                onCreateProject = {
                                    navController.navigate(ElectroHomeRoutes.PROJECT_EDITOR_NEW)
                                },
                                onDemandFactorChange = workspaceViewModel::setDemandFactor,
                                onSaveRoom = workspaceViewModel::saveRoom,
                                onDeleteRoom = workspaceViewModel::deleteRoom,
                                onSaveCircuit = workspaceViewModel::saveCircuit,
                                onDeleteCircuit = workspaceViewModel::deleteCircuit,
                                onSavePoint = workspaceViewModel::savePoint,
                                onDeletePoint = workspaceViewModel::deletePoint,
                                onSaveConduit = workspaceViewModel::saveConduit,
                                onDeleteConduit = workspaceViewModel::deleteConduit
                            )
                        }

                        composable(ElectroHomeRoutes.AUTOMATION) {
                            AutomationScreen(
                                state = workspaceState,
                                isGuidedMode = state.preferences.experienceMode == ExperienceMode.GUIADO,
                                onBack = ::safePopBackStack,
                                onCreateProject = {
                                    navController.navigate(ElectroHomeRoutes.PROJECT_EDITOR_NEW)
                                },
                                onSaveDevice = workspaceViewModel::saveAutomationDevice,
                                onDeleteDevice = workspaceViewModel::deleteAutomationDevice,
                                onSaveRule = workspaceViewModel::saveAutomationRule,
                                onToggleRule = workspaceViewModel::toggleAutomationRule,
                                onDuplicateRule = workspaceViewModel::duplicateAutomationRule,
                                onDeleteRule = workspaceViewModel::deleteAutomationRule
                            )
                        }

                        composable(ElectroHomeRoutes.DOCUMENTATION) {
                            DocumentationScreen(
                                state = workspaceState,
                                onBack = ::safePopBackStack,
                                onCreateProject = {
                                    navController.navigate(ElectroHomeRoutes.PROJECT_EDITOR_NEW)
                                },
                                onSavePdf = ::triggerSavePdf,
                                onSharePdf = ::triggerSharePdf
                            )
                        }

                        composable(ElectroHomeRoutes.CATALOG) {
                            CatalogScreen(
                                state = catalogState,
                                isGuidedMode = state.preferences.experienceMode == ExperienceMode.GUIADO,
                                onSearchChange = catalogViewModel::setSearchQuery,
                                onFamilySelect = catalogViewModel::setSelectedFamily,
                                onOriginFilterSelect = catalogViewModel::setOriginFilter,
                                onSaveComponent = { catalogViewModel.saveComponent(it) },
                                onDuplicateAsCustom = catalogViewModel::duplicateAsCustom,
                                onDeleteComponent = catalogViewModel::deleteComponent,
                                onUpdateFamilyAliases = catalogViewModel::updateFamilyAliases
                            )
                        }

                        composable(ElectroHomeRoutes.PROJECT_EDITOR_NEW) {
                            ProjectEditorScreen(
                                existingProject = null,
                                preferences = state.preferences,
                                onBack = ::safePopBackStack,
                                onSave = { project, silent, onSaved ->
                                    viewModel.saveProject(project, silent = silent, onSaved = onSaved)
                                }
                            )
                        }

                        composable(
                            route = ElectroHomeRoutes.PROJECT_EDITOR_PATTERN,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(240))
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(220))
                            }
                        ) { entry ->
                            val projectId = entry.arguments?.getString("projectId").orEmpty()
                            val project by viewModel.observeProject(projectId).collectAsState(initial = state.projects.firstOrNull { it.id == projectId })
                            ProjectEditorScreen(
                                existingProject = project,
                                preferences = state.preferences,
                                onBack = ::safePopBackStack,
                                onSave = { updated, silent, onSaved ->
                                    viewModel.saveProject(updated, silent = silent, onSaved = onSaved)
                                }
                            )
                        }

                        composable(
                            route = ElectroHomeRoutes.PROJECT_DETAIL_PATTERN,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(240))
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(220))
                            }
                        ) { entry ->
                            val projectId = entry.arguments?.getString("projectId").orEmpty()
                            val project by viewModel.observeProject(projectId).collectAsState(initial = state.projects.firstOrNull { it.id == projectId })
                            val history by viewModel.observeHistory(projectId).collectAsState(initial = emptyList())
                            ProjectDetailScreen(
                                project = project,
                                history = history,
                                isActiveProject = state.activeProject?.id == projectId,
                                onBack = ::safePopBackStack,
                                onSetActive = {
                                    viewModel.setActiveProject(projectId)
                                    viewModel.notifyMessage("Proyecto fijado como activo en Inicio")
                                },
                                onEdit = {
                                    navController.navigate(ElectroHomeRoutes.projectEditor(projectId))
                                },
                                onDuplicate = {
                                    viewModel.duplicateProject(projectId) { copy ->
                                        navController.navigate(ElectroHomeRoutes.projectDetail(copy.id))
                                    }
                                },
                                onToggleArchive = { viewModel.toggleArchiveProject(projectId) },
                                onExportJson = { triggerSingleProjectExport(projectId) },
                                onDelete = {
                                    viewModel.deleteProject(projectId) {
                                        safePopBackStack()
                                    }
                                }
                            )
                        }

                        composable(ElectroHomeRoutes.SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onThemeModeChange = viewModel::setThemeMode,
                                onExperienceModeChange = viewModel::setExperienceMode,
                                onSaveJurisdiction = viewModel::setDefaultJurisdiction,
                                onExportFullBackup = ::triggerFullBackupExport,
                                onImportBackup = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain"))
                                },
                                pendingRestore = state.pendingRestorePayload,
                                onConfirmRestore = viewModel::confirmPendingRestore,
                                onCancelRestore = viewModel::cancelPendingRestore,
                                onOpenHelp = { navController.navigate(ElectroHomeRoutes.HELP) },
                                onOpenAbout = { navController.navigate(ElectroHomeRoutes.ABOUT) }
                            )
                        }

                        composable(ElectroHomeRoutes.HELP) {
                            HelpScreen(onBack = ::safePopBackStack)
                        }

                        composable(ElectroHomeRoutes.ABOUT) {
                            AboutScreen(
                                preferences = state.preferences,
                                onBack = ::safePopBackStack
                            )
                        }

                        composable(
                            route = ElectroHomeRoutes.ROADMAP_PATTERN,
                            arguments = listOf(navArgument("moduleId") { type = NavType.StringType })
                        ) { entry ->
                            val moduleId = entry.arguments?.getString("moduleId").orEmpty()
                            RoadmapModuleScreen(
                                module = RoadmapModules.findById(moduleId),
                                hasActiveProject = state.projects.isNotEmpty(),
                                onBack = ::safePopBackStack,
                                onGoToProjects = { navigateTopLevel(ElectroHomeRoutes.PROJECTS) },
                                onCreateProject = {
                                    navController.navigate(ElectroHomeRoutes.PROJECT_EDITOR_NEW)
                                }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(animationSpec = tween(1)),
            exit = fadeOut(animationSpec = tween(260))
        ) {
            SplashScreen(
                appName = state.preferences.appDisplayName,
                onFinished = { showSplash = false }
            )
        }
    }
}
