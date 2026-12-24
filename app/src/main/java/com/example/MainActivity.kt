package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.KlipBoothDatabase
import com.example.data.PhotoSessionEntity
import com.example.ui.KlipBoothViewModel
import com.example.ui.screens.BoothCaptureScreen
import com.example.ui.screens.BoothHomeScreen
import com.example.ui.screens.BusinessScreen
import com.example.ui.screens.FramesScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.SessionDetailScreen
import com.example.ui.screens.StripEditorScreen
import com.example.ui.theme.KlipBoothTheme

private enum class MainTab(
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    BOOTH(R.string.nav_booth, Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt),
    FRAMES(R.string.nav_frames, Icons.Rounded.AutoAwesomeMosaic, Icons.Outlined.AutoAwesomeMosaic),
    GALLERY(R.string.nav_gallery, Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    BUSINESS(R.string.nav_business, Icons.Rounded.Storefront, Icons.Outlined.Storefront),
}

private sealed interface AppDestination {
    data class Tabs(val tab: MainTab) : AppDestination
    data object Capture : AppDestination
    data object Editor : AppDestination
    data class SessionDetail(val session: PhotoSessionEntity) : AppDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KlipBoothTheme(darkTheme = false) {
                KlipBoothApp()
            }
        }
    }
}

@Composable
private fun KlipBoothApp(vm: KlipBoothViewModel = viewModel()) {
    val templates by vm.templates.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val vouchers by vm.vouchers.collectAsStateWithLifecycle()
    val packages by vm.packages.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val boothState by vm.boothState.collectAsStateWithLifecycle()

    val activeTemplate = remember(templates, boothState.selectedTemplateId, boothState.selectedLayout) {
        templates.firstOrNull { it.id == boothState.selectedTemplateId }
            ?: templates.firstOrNull { it.layoutType == boothState.selectedLayout.name }
            ?: templates.firstOrNull()
            ?: KlipBoothDatabase.defaultTemplates().first()
    }

    var currentTab by remember { mutableStateOf(MainTab.BOOTH) }
    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Tabs(MainTab.BOOTH)) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val liveSessionDetail = (destination as? AppDestination.SessionDetail)?.let { dest ->
        sessions.firstOrNull { it.id == dest.session.id } ?: dest.session
    }

    when (destination) {
        AppDestination.Capture -> {
            BoothCaptureScreen(
                boothState = boothState,
                settings = settings,
                onSelectFilter = vm::selectFilter,
                onSelectCameraSource = vm::updateCameraSourceMode,
                onPhotoCaptured = vm::setCapturedPhoto,
                onPhotosImported = { uris ->
                    vm.setImportedPhotos(uris)
                    destination = AppDestination.Editor
                },
                onRequestRetake = vm::requestRetake,
                onFinishToEditor = {
                    vm.clearRetake()
                    destination = AppDestination.Editor
                },
                onBack = { destination = AppDestination.Tabs(currentTab) },
            )
        }

        AppDestination.Editor -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    StripEditorScreen(
                        boothState = boothState,
                        templates = templates.ifEmpty { KlipBoothDatabase.defaultTemplates() },
                        activeTemplate = activeTemplate,
                        settings = settings,
                        onSelectTemplate = vm::selectTemplate,
                        onSelectLayout = vm::selectLayout,
                        onSelectFilter = vm::selectFilter,
                        onSaveSession = vm::saveSessionComposite,
                        onMarkPrinted = vm::markPrinted,
                        onNotify = vm::notify,
                        onNewSession = {
                            vm.startFreshSession()
                            destination = AppDestination.Capture
                        },
                        onBack = { destination = AppDestination.Tabs(currentTab) },
                    )
                }
            }
        }

        is AppDestination.SessionDetail -> {
            liveSessionDetail?.let { session ->
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        SessionDetailScreen(
                            session = session,
                            onExportToGallery = { vm.exportExistingToGallery(session) },
                            onMarkPrinted = { vm.markPrinted(session.id) },
                            onDelete = {
                                vm.deleteSession(session)
                                destination = AppDestination.Tabs(MainTab.GALLERY)
                            },
                            onBack = { destination = AppDestination.Tabs(currentTab) },
                        )
                    }
                }
            }
        }

        is AppDestination.Tabs -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            currentTab = tab
                                            destination = AppDestination.Tabs(tab)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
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
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            currentTab = tab
                                            destination = AppDestination.Tabs(tab)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Crossfade(
                                targetState = currentTab,
                                label = "main_tab_crossfade",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 920.dp),
                            ) { tab ->
                                when (tab) {
                                    MainTab.BOOTH -> BoothHomeScreen(
                                        boothState = boothState,
                                        activeTemplate = activeTemplate,
                                        settings = settings,
                                        recentSessions = sessions,
                                        onSelectLayout = vm::selectLayout,
                                        onUpdateTimer = vm::updateTimer,
                                        onToggleMirror = vm::updateMirrorFront,
                                        onToggleFlash = vm::updateScreenFlash,
                                        onSelectCameraSource = vm::updateCameraSourceMode,
                                        onUpdateEventBranding = vm::updateEventBranding,
                                        onValidateVoucher = vm::validateAndApplyVoucher,
                                        onStartCapture = {
                                            vm.startFreshSession()
                                            destination = AppDestination.Capture
                                        },
                                        onPhotosImported = { uris ->
                                            vm.setImportedPhotos(uris)
                                            destination = AppDestination.Editor
                                        },
                                        onOpenFramesTab = {
                                            currentTab = MainTab.FRAMES
                                            destination = AppDestination.Tabs(MainTab.FRAMES)
                                        },
                                        onOpenSessionDetail = { session ->
                                            destination = AppDestination.SessionDetail(session)
                                        },
                                    )

                                    MainTab.FRAMES -> FramesScreen(
                                        templates = templates.ifEmpty { KlipBoothDatabase.defaultTemplates() },
                                        activeTemplateId = activeTemplate.id,
                                        settings = settings,
                                        onSelectTemplate = vm::selectTemplate,
                                        onSaveCustomTemplate = vm::saveCustomTemplate,
                                        onDeleteTemplate = vm::deleteTemplate,
                                        onUseTemplateNow = {
                                            vm.startFreshSession()
                                            destination = AppDestination.Capture
                                        },
                                    )

                                    MainTab.GALLERY -> GalleryScreen(
                                        sessions = sessions,
                                        onOpenDetail = { session ->
                                            destination = AppDestination.SessionDetail(session)
                                        },
                                        onStartCapture = {
                                            vm.startFreshSession()
                                            destination = AppDestination.Capture
                                        },
                                    )

                                    MainTab.BUSINESS -> BusinessScreen(
                                        sessions = sessions,
                                        packages = packages,
                                        vouchers = vouchers,
                                        settings = settings,
                                        onSelectActivePackage = vm::updateActivePackage,
                                        onAddVoucher = vm::addVoucher,
                                        onToggleVoucher = vm::toggleVoucherActive,
                                        onDeleteVoucher = vm::deleteVoucher,
                                        onUpdateAutoSave = vm::updateAutoSave,
                                        onUpdateMirror = vm::updateMirrorFront,
                                        onUpdateFlash = vm::updateScreenFlash,
                                        onUpdateRequireVoucher = vm::updateRequireVoucherMode,
                                        onSelectCameraSource = vm::updateCameraSourceMode,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
