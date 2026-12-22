package com.matuncnn.app.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.matuncnn.app.BuildConfig
import com.matuncnn.app.ui.components.IosIconBadge
import com.matuncnn.app.ui.theme.IosPalette
import com.matuncnn.app.ui.screens.DownloadScreen
import com.matuncnn.app.ui.screens.HomeScreen
import com.matuncnn.app.ui.screens.SettingsScreen
import com.matuncnn.app.ui.theme.MatUnCnnTheme
import com.matuncnn.app.viewmodel.MainViewModel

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination

                    Screen.items.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = if (selected) screen.selectedIcon else screen.unselectedIcon,
                                    contentDescription = screen.title
                                )
                            },
                            label = {
                                Text(
                                    screen.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            selected = selected,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (showWelcome) {
            AlertDialog(
                onDismissRequest = { showWelcome = false },
                shape = RoundedCornerShape(24.dp),
                icon = {
                    IosIconBadge(
                        icon = Icons.Filled.Image,
                        tint = IosPalette.blue,
                        badgeSize = 44.dp,
                        iconSize = 22.dp
                    )
                },
                title = { Text("Welcome to MatUnCNN") },
                text = {
                    Text(
                        "Version ${BuildConfig.VERSION_NAME}\n\nUpscale images using on-device AI models with ncnn and Vulkan acceleration."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showWelcome = false }) { Text("Get started") }
                }
            )
        }
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
    }
}
