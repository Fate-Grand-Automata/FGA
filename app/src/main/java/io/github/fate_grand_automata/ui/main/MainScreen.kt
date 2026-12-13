package io.github.fate_grand_automata.ui.main

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.launch
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import io.github.fate_grand_automata.BuildConfig
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.accessibility.TapperService
import io.github.fate_grand_automata.runner.ScriptRunnerService
import io.github.fate_grand_automata.scripts.prefs.wantsMediaProjectionToken
import io.github.fate_grand_automata.shizuku.isShizukuReady
import io.github.fate_grand_automata.shizuku.shizukuUnavailableReason
import io.github.fate_grand_automata.ui.Heading
import io.github.fate_grand_automata.ui.OnResume
import io.github.fate_grand_automata.ui.StartMediaProjection
import io.github.fate_grand_automata.ui.dialog.FgaDialog
import io.github.fate_grand_automata.ui.prefs.remember
import io.github.fate_grand_automata.util.OpenDocTreePersistable
import rikka.shizuku.Shizuku

@Composable
@OptIn(ExperimentalPermissionsApi::class)
fun MainScreen(vm: MainScreenViewModel = viewModel(), navigate: (MainScreenDestinations) -> Unit) {
    var dirPicker: ActivityResultLauncher<Uri?>? by remember { mutableStateOf(null) }
    val permissionState = rememberPermissionState(permission = POST_NOTIFICATIONS)

    var toggling by rememberSaveable { mutableStateOf(false) }

    val accessibilityDisabledDialog = FgaDialog()
    accessibilityDisabledDialog.build {
        title(stringResource(R.string.accessibility_disabled_title))
        message(stringResource(R.string.accessibility_disabled_message))

        buttons(
            okLabel = stringResource(R.string.accessibility_disabled_go_to_settings),
            onSubmit = {
                navigate(MainScreenDestinations.AccessibilitySettings)
                toggling = true
            },
        )
    }

    val overlayDisabledDialog = FgaDialog()
    overlayDisabledDialog.build {
        title(stringResource(R.string.draw_overlay_disabled_title))
        message(stringResource(R.string.draw_overlay_disabled_message))

        buttons(
            okLabel = stringResource(R.string.accessibility_disabled_go_to_settings),
            onSubmit = {
                navigate(MainScreenDestinations.OverlaySettings)
                toggling = true
            },
        )
    }

    var shizukuError by rememberSaveable { mutableStateOf<Int?>(null) }
    val shizukuErrorDialog = FgaDialog()
    shizukuErrorDialog.build {
        title(stringResource(R.string.setup_shizuku))
        shizukuError?.let { message(stringResource(it)) }

        buttons(
            onSubmit = {},
            showCancel = false,
        )
    }

    val context = LocalContext.current

    val startMediaProjection = rememberLauncherForActivityResult(StartMediaProjection()) {
        vm.onStartMediaProjectionResult(context, it)
    }

    // Picking the folder from the Start Service flow continues starting afterwards
    var startAfterPickingFolder by rememberSaveable { mutableStateOf(false) }

    val pickDirectory: () -> Unit = {
        startAfterPickingFolder = true
        dirPicker?.launch(Uri.EMPTY)
    }

    val chooseFolder: () -> Unit = {
        startAfterPickingFolder = false
        dirPicker?.launch(Uri.EMPTY)
    }

    // Android has no callbacks for these, so they are checked again whenever FGA comes back
    var hasUsableFolder by remember { mutableStateOf(vm.hasUsableRootDir(context)) }
    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var shizukuRunning by remember { mutableStateOf(Shizuku.pingBinder()) }
    var shizukuReady by remember { mutableStateOf(isShizukuReady()) }

    // Asking for Shizuku's permission from the Start Service flow continues starting once it's allowed
    var startAfterShizukuPermission by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            shizukuReady = isShizukuReady()

            if (grantResult != PackageManager.PERMISSION_GRANTED) {
                startAfterShizukuPermission = false
            }
        }

        // Shizuku can be started or stopped while FGA stays open
        val refreshShizuku = {
            shizukuRunning = Shizuku.pingBinder()
            shizukuReady = isShizukuReady()
        }
        val binderReceivedListener = Shizuku.OnBinderReceivedListener(refreshShizuku)
        val binderDeadListener = Shizuku.OnBinderDeadListener(refreshShizuku)

        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListener(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)

        onDispose {
            Shizuku.removeRequestPermissionResultListener(permissionListener)
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !permissionState.status.isGranted
        ) {
            permissionState.launchPermissionRequest()
        }
    }

    val showShizukuError = {
        shizukuError = shizukuUnavailableReason().resId
        shizukuErrorDialog.show()
    }

    fun toggleOverlayService() {
        toggling = false

        toggleOverlayService(
            context = context,
            vm = vm,
            pickDirectory = pickDirectory,
            requestNotifications = requestNotifications,
            showOverlayDisabled = { overlayDisabledDialog.show() },
            showAccessibilityDisabled = { accessibilityDisabledDialog.show() },
            showShizukuNotRunning = showShizukuError,
            requestShizukuPermission = {
                startAfterShizukuPermission = true
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            },
            startMediaProjection = { startMediaProjection.launch() },
        )
    }

    dirPicker = rememberLauncherForActivityResult(OpenDocTreePersistable()) {
        if (it != null) {
            vm.storageProvider.setRoot(it)
            hasUsableFolder = true

            if (startAfterPickingFolder) {
                toggleOverlayService()
            }
        }
    }

    LaunchedEffect(shizukuReady) {
        if (shizukuReady && startAfterShizukuPermission) {
            startAfterShizukuPermission = false
            toggleOverlayService()
        }
    }

    OnResume {
        hasUsableFolder = vm.hasUsableRootDir(context)
        canDrawOverlays = Settings.canDrawOverlays(context)
        shizukuRunning = Shizuku.pingBinder()
        shizukuReady = isShizukuReady()

        if (toggling || vm.autoStartService) {
            toggleOverlayService()
        }
    }

    val overlayServiceStarted by ScriptRunnerService.serviceStarted
    val accessibilityServiceStarted by TapperService.serviceStarted
    val useShizuku by vm.prefsCore.useShizuku.remember()

    val setupSteps = buildList {
        add(
            SetupStep(
                title = stringResource(R.string.setup_folder),
                done = hasUsableFolder,
                action = SetupAction(stringResource(R.string.p_choose_folder_action), chooseFolder),
            ),
        )

        add(
            SetupStep(
                title = stringResource(R.string.setup_overlay),
                done = canDrawOverlays,
                action = SetupAction(stringResource(R.string.setup_allow)) {
                    navigate(MainScreenDestinations.OverlaySettings)
                },
            ),
        )

        if (useShizuku) {
            add(
                SetupStep(
                    title = stringResource(R.string.setup_shizuku),
                    done = shizukuReady,
                    hint = if (shizukuRunning) null else stringResource(R.string.setup_shizuku_not_running),
                    action = if (shizukuRunning) {
                        SetupAction(stringResource(R.string.setup_allow)) {
                            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
                        }
                    } else {
                        null
                    },
                ),
            )
        } else {
            add(
                SetupStep(
                    title = stringResource(R.string.setup_accessibility),
                    done = accessibilityServiceStarted,
                    action = SetupAction(stringResource(R.string.setup_turn_on)) {
                        navigate(MainScreenDestinations.AccessibilitySettings)
                    },
                ),
            )
        }
    }

    MainScreenContent(
        navigate = navigate,
        overlayServiceStarted = overlayServiceStarted,
        toggleOverlayService = { toggleOverlayService() },
        setupSteps = setupSteps,
    )
}

private const val SHIZUKU_PERMISSION_REQUEST_CODE = 1

private fun toggleOverlayService(
    context: Context,
    vm: MainScreenViewModel,
    pickDirectory: () -> Unit,
    requestNotifications: () -> Unit,
    showOverlayDisabled: () -> Unit,
    showAccessibilityDisabled: () -> Unit,
    showShizukuNotRunning: () -> Unit,
    requestShizukuPermission: () -> Unit,
    startMediaProjection: () -> Unit,
) {
    if (!Settings.canDrawOverlays(context)) {
        showOverlayDisabled()
        return
    }

    if (vm.prefsCore.useShizuku.get()) {
        // Only starting needs Shizuku; a running service must stay stoppable after Shizuku died
        if (!ScriptRunnerService.serviceStarted.value && !isShizukuReady()) {
            if (Shizuku.pingBinder()) {
                requestShizukuPermission()
            } else {
                showShizukuNotRunning()
            }
            return
        }
    } else if (!TapperService.serviceStarted.value) {
        showAccessibilityDisabled()
        return
    }

    if (!vm.ensureRootDir(context, pickDirectory)) {
        return
    }

    requestNotifications()

    if (ScriptRunnerService.serviceStarted.value) {
        ScriptRunnerService.stopService(context)
    } else {
        if (vm.prefs.wantsMediaProjectionToken) {
            if (ScriptRunnerService.mediaProjectionToken == null) {
                startMediaProjection()
                return
            }
        }

        // if we already have a token or are using root mode
        ScriptRunnerService.startService(context)
    }
}

sealed class MainScreenDestinations {
    object Releases : MainScreenDestinations()
    class WikiPage(val page: String) : MainScreenDestinations()
    object AccessibilitySettings : MainScreenDestinations()
    object OverlaySettings : MainScreenDestinations()
}

@Composable
private fun MainScreenContent(
    navigate: (MainScreenDestinations) -> Unit,
    overlayServiceStarted: Boolean,
    toggleOverlayService: () -> Unit,
    setupSteps: List<SetupStep>,
) {
    val setupDone = setupSteps.all { it.done }
    val openWikiPage: (String) -> Unit = { navigate(MainScreenDestinations.WikiPage(it)) }

    // Lets the last tiles scroll out from under the Start Service button
    val buttonClearance = 88.dp

    /*
     * On landscape phones, foldables and tablets, the setup checklist gets its own column beside
     * the scripts. Without the checklist, the scripts use the full width instead.
     */
    val sideBySide = !setupDone && LocalConfiguration.current.screenWidthDp >= 600

    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        if (sideBySide) {
            Row(
                modifier = Modifier
                    .fillMaxSize(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                ) {
                    MainHeading(navigate)
                    SetupChecklist(setupSteps, Modifier.padding(horizontal = 16.dp))
                }

                ScriptGuideGrid(
                    openWikiPage = openWikiPage,
                    contentPadding = PaddingValues(top = 16.dp, end = 16.dp, bottom = buttonClearance),
                    header = { ScriptGuideIntro(Modifier.padding(horizontal = 4.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize(),
            ) {
                MainHeading(navigate)

                ScriptGuideGrid(
                    openWikiPage = openWikiPage,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = buttonClearance),
                    header = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (!setupDone) {
                                SetupChecklist(setupSteps)
                            }

                            ScriptGuideIntro(Modifier.padding(horizontal = 4.dp))
                        }
                    },
                    modifier = Modifier
                        .weight(1f),
                )
            }
        }

        OverlayServiceToggleButton(
            serviceStarted = overlayServiceStarted,
            toggleService = toggleOverlayService,
            modifier = Modifier
                .align(Alignment.BottomEnd),
        )
    }
}

@Composable
private fun MainHeading(navigate: (MainScreenDestinations) -> Unit) {
    Heading(
        text = stringResource(R.string.app_name),
        trailing = {
            Text(
                text = "Build: ${BuildConfig.VERSION_CODE}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { navigate(MainScreenDestinations.Releases) }
                    .padding(12.dp),
            )
        },
    )
}

@Composable
private fun OverlayServiceToggleButton(
    serviceStarted: Boolean,
    toggleService: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor by animateColorAsState(
        if (serviceStarted) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.secondary
        },
    )

    val foregroundColor =
        if (serviceStarted) {
            MaterialTheme.colorScheme.onError
        } else {
            MaterialTheme.colorScheme.onSecondary
        }

    ExtendedFloatingActionButton(
        text = {
            Text(
                stringResource(if (serviceStarted) R.string.stop_service else R.string.start_service),
                color = foregroundColor,
            )
        },
        onClick = toggleService,
        icon = {
            Icon(
                painterResource(if (serviceStarted) R.drawable.ic_close else R.drawable.ic_launch),
                contentDescription = "Toggle service",
                tint = foregroundColor,
            )
        },
        containerColor = backgroundColor,
        modifier = modifier
            .padding(16.dp),
    )
}
