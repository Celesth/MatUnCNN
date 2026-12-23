package com.matuncnn.app.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.matuncnn.app.BuildConfig
import com.matuncnn.app.R
import com.matuncnn.app.ui.components.FloatingPillBottomBar
import com.matuncnn.app.ui.components.PillNavItem
import com.matuncnn.app.ui.screens.DownloadScreen
import com.matuncnn.app.ui.screens.HomeScreen
import com.matuncnn.app.ui.screens.SettingsScreen
import com.matuncnn.app.ui.theme.MatUnCnnTheme
import com.matuncnn.app.viewmodel.MainViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    private var pendingImageUri: Uri? = null

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { mainViewModel.setInputImage(it) }
        pendingImageUri?.let { mainViewModel.setInputImage(it) }
        pendingImageUri = null
    }

    private val batchPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            mainViewModel.setInputImages(uris)
        }
        pendingImageUri?.let { mainViewModel.setInputImage(it) }
        pendingImageUri = null
    }

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // Permission granted
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )

        requestStoragePermissions()
        handleIntent(intent)

        setContent {
            MatUnCnnTheme {
                MatUnCnnNavHost(
                    mainViewModel = mainViewModel,
                    onLaunchImagePicker = { launchImagePicker() },
                    onLaunchBatchPicker = { batchPickerLauncher.launch("image/*") }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        when {
            intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true -> {
                val imageUri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if (imageUri != null) {
                    pendingImageUri = imageUri
                }
            }
            intent.action == Intent.ACTION_SEND_MULTIPLE && intent.type?.startsWith("image/") == true -> {
                val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                if (!uris.isNullOrEmpty()) {
                    mainViewModel.setInputImages(uris)
                }
            }
        }
    }

    private fun requestStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val perms = arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
            for (p in perms) {
                if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                    storagePermissionLauncher.launch(p)
                }
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    private fun launchImagePicker() {
        imagePickerLauncher.launch("image/*")
    }
}

@Composable
fun MatUnCnnNavHost(
    mainViewModel: MainViewModel,
    onLaunchImagePicker: () -> Unit,
    onLaunchBatchPicker: () -> Unit
) {
    val navController = rememberNavController()
    var showWelcome by rememberSaveable { mutableStateOf(true) }

    val mainState by mainViewModel.uiState.collectAsState()
    if (mainState.downloadProgress != null) {
        DownloadScreen(
            progress = mainState.downloadProgress!!,
            isInitial = mainState.modelDownloaderInitial,
            isDownloading = mainState.isDownloadingModels,
            selectedPackIds = mainState.selectedModelPacks,
            installedPackIds = mainState.installedModelPacks,
            installedPackSizes = mainState.installedModelSizes,
            storageUsedBytes = mainState.modelStorageBytes,
            canCancel = mainState.isInitialized,
            onTogglePack = { mainViewModel.toggleModelPack(it) },
            onSelectRecommended = { mainViewModel.selectRecommendedModels() },
            onClearSelection = { mainViewModel.clearModelSelection() },
            onStartDownload = { mainViewModel.startModelDownload() },
            onRetry = { mainViewModel.retryDownload() },
            onResetError = { mainViewModel.resetModelDownloadError() },
            onCancel = { mainViewModel.cancelModelDownload() },
            onRemovePack = { mainViewModel.uninstallModelPack(it) }
        )
        return
    }

    val view = LocalView.current
    val keepScreenOn = mainState.settings.keepScreen && mainState.isProcessing
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val navItems = remember {
        Screen.items.map { screen ->
            PillNavItem(
                route = screen.route,
                title = screen.title,
                selectedIcon = screen.selectedIcon,
                unselectedIcon = screen.unselectedIcon,
            )
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.hierarchy
        ?.firstOrNull { destination -> Screen.items.any { it.route == destination.route } }
        ?.route

    val hazeState = remember { HazeState() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Draw the app edge-to-edge and let the content scroll behind the
        // floating glass dock. The background sits inside the Haze source so
        // the blur always has an opaque layer to sample instead of letting the
        // sharp page show through the transparent parts of the capture.
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    )
                )
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = mainViewModel,
                    onLaunchImagePicker = onLaunchImagePicker,
                    onLaunchBatchPicker = onLaunchBatchPicker
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(viewModel = mainViewModel)
            }
        }

        FloatingPillBottomBar(
            items = navItems,
            currentRoute = currentRoute,
            onSelect = { item ->
                navController.navigate(item.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showWelcome) {
        AlertDialog(
            onDismissRequest = { showWelcome = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Image(
                    painter = painterResource(R.drawable.ic_app_logo),
                    contentDescription = "MatUnCNN logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            },
            title = {
                Text(
                    "Welcome to MatUnCNN",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    "Version ${BuildConfig.VERSION_NAME}\n\nUpscale images using on-device AI models with ncnn and Vulkan acceleration.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showWelcome = false }) {
                    Text("Get started")
                }
            }
        )
    }
}
