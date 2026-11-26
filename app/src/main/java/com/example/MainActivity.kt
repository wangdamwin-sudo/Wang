package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.GeneratedVideoEntity
import com.example.ui.AppLanguage
import com.example.ui.WangViewModel
import com.example.ui.screens.BackendSettingsDialog
import com.example.ui.screens.CreateVideoScreen
import com.example.ui.screens.MyVideosScreen
import com.example.ui.screens.ProfileAvatar
import com.example.ui.screens.ProfileDialog
import com.example.ui.screens.VideoPreviewScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WangAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WangAITheme {
                WangApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WangApp(viewModel: WangViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val myVideos by viewModel.myVideos.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showBackendDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var pendingSafExportVideo by remember { mutableStateOf<GeneratedVideoEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val safCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri ->
        val target = pendingSafExportVideo
        pendingSafExportVideo = null
        if (uri != null && target != null) {
            viewModel.exportMp4ToSafUri(target, uri)
        }
    }

    val handleExport: (GeneratedVideoEntity) -> Unit = { video ->
        if (viewModel.needsSafExport()) {
            pendingSafExportVideo = video
            safCreateDocLauncher.launch("WangAI_${video.id.take(8)}.mp4")
        } else {
            viewModel.exportMp4ToGallery(video)
        }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    val activePreview = state.previewVideo
    if (activePreview != null) {
        VideoPreviewScreen(
            video = activePreview,
            language = state.language,
            onBack = { viewModel.openPreview(null) },
            onExportMp4 = { handleExport(activePreview) }
        )
        return
    }

    val isHi = state.language == AppLanguage.HINDI

    if (showBackendDialog) {
        BackendSettingsDialog(
            currentUrl = state.backendUrl,
            healthState = state.backendHealth,
            language = state.language,
            onSaveAndTest = { viewModel.updateBackendUrl(it) },
            onDismiss = { showBackendDialog = false }
        )
    }

    if (showProfileDialog) {
        ProfileDialog(
            profileName = state.profileName,
            photoPath = state.profilePhotoPath,
            updatedAt = state.profilePhotoUpdatedAt,
            videoCount = myVideos.size,
            language = state.language,
            onPickPhoto = { viewModel.updateProfilePhoto(it) },
            onRemovePhoto = { viewModel.removeProfilePhoto() },
            onSaveName = { viewModel.updateProfileName(it) },
            onDismiss = { showProfileDialog = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.testTag("topbar_profile_button")
                        ) {
                            ProfileAvatar(
                                photoPath = state.profilePhotoPath,
                                updatedAt = state.profilePhotoUpdatedAt,
                                size = 34.dp
                            )
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(id = R.string.app_name),
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = viewModel::toggleLanguage,
                            modifier = Modifier.testTag("language_toggle_button")
                        ) {
                            Icon(
                                Icons.Rounded.Translate,
                                contentDescription = stringResource(id = R.string.cd_language_toggle),
                                tint = NeonCyan
                            )
                            Text(
                                text = if (isHi) " EN" else " हिं",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                showBackendDialog = true
                                viewModel.testBackendConnection()
                            },
                            modifier = Modifier.testTag("backend_settings_button")
                        ) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = stringResource(id = R.string.cd_backend_settings),
                                tint = TextPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(containerColor = SurfaceDark) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                            label = { Text(if (isHi) "बनाएं" else stringResource(id = R.string.tab_create)) },
                            modifier = Modifier.testTag("nav_create")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null) },
                            label = {
                                Text(
                                    if (isHi) "मेरे वीडियो (${myVideos.size})"
                                    else "${stringResource(id = R.string.tab_my_videos)} (${myVideos.size})"
                                )
                            },
                            modifier = Modifier.testTag("nav_my_videos")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(containerColor = SurfaceDark) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                            label = { Text(if (isHi) "बनाएं" else stringResource(id = R.string.tab_create)) },
                            modifier = Modifier.testTag("nav_create_rail")
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null) },
                            label = {
                                Text(
                                    if (isHi) "वीडियो (${myVideos.size})"
                                    else "Videos (${myVideos.size})"
                                )
                            },
                            modifier = Modifier.testTag("nav_my_videos_rail")
                        )
                    }
                }

                if (selectedTab == 0) {
                    CreateVideoScreen(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    MyVideosScreen(
                        videos = myVideos,
                        language = state.language,
                        onOpenVideo = { viewModel.openPreview(it) },
                        onExportVideo = handleExport,
                        onDeleteVideo = { viewModel.deleteVideo(it) },
                        onGoToCreate = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
