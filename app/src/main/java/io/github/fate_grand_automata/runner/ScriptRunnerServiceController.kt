package io.github.fate_grand_automata.runner

import android.app.Service
import android.content.Context
import androidx.compose.runtime.snapshotFlow
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ServiceScoped
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.accessibility.TapperService
import io.github.fate_grand_automata.di.service.ServiceCoroutineScope
import io.github.fate_grand_automata.prefs.core.GameAreaMode
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.fate_grand_automata.scripts.enums.GameServers
import io.github.fate_grand_automata.scripts.prefs.IPreferences
import io.github.fate_grand_automata.scripts.prefs.wantsMediaProjectionToken
import io.github.fate_grand_automata.shizuku.ShizukuConnection
import io.github.fate_grand_automata.ui.runner.ScriptRunnerUIState
import io.github.fate_grand_automata.ui.runner.ScriptRunnerUIStateHolder
import io.github.fate_grand_automata.util.DisplayHelper
import io.github.fate_grand_automata.util.ImageLoader
import io.github.fate_grand_automata.util.KnownException
import io.github.fate_grand_automata.util.ScreenOffReceiver
import io.github.fate_grand_automata.util.ScriptMessages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@ServiceScoped
class ScriptRunnerServiceController @Inject constructor(
    private val service: Service,
    @param:ApplicationContext private val context: Context,
    private val scriptManager: ScriptManager,
    private val screenshotServiceHolder: ScreenshotServiceHolder,
    private val imageLoader: ImageLoader,
    private val overlay: ScriptRunnerOverlay,
    private val prefs: IPreferences,
    private val prefsCore: PrefsCore,
    private val notification: ScriptRunnerNotification,
    private val displayHelper: DisplayHelper,
    private val messages: ScriptMessages,
    private val messageBox: ScriptRunnerMessageBox,
    private val shizukuConnection: ShizukuConnection,
    private val uiStateHolder: ScriptRunnerUIStateHolder,
    @param:ServiceCoroutineScope private val scope: CoroutineScope,
) {
    private val screenOffReceiver = ScreenOffReceiver()

    // Off until screenshots work, which can wait for the user's screen capture consent
    private var playButtonReady = false

    private var playButtonWanted = false

    fun onDestroy() {
        Timber.i("Script runner service destroyed")

        scriptManager.stopScript()
        // A run being prepared or a stopping script frees its resources itself; otherwise nothing else will
        scriptManager.releaseRunResourcesUnlessRunning()
        screenshotServiceHolder.close()
        shizukuConnection.disconnect()

        imageLoader.clearImageCache()

        overlay.hide()
        scope.cancel()

        screenOffReceiver.unregister(service)
    }

    fun onCreate() {
        Timber.i("Script runner service created")

        // Only claim the mediaProjection FGS type while we actually hold consent for it,
        // otherwise Android 14+ throws a SecurityException out of Service.onCreate().
        val hasMediaProjectionToken = ScriptRunnerService.mediaProjectionToken != null

        if (!notification.show(withMediaProjection = hasMediaProjectionToken)) {
            // We're not allowed to be a foreground service, and the system kills us within
            // 5s if we stay up without one. Go away quietly instead.
            Timber.e("Stopping the service because it couldn't be promoted to the foreground")
            service.stopSelf()
            return
        }

        screenOffReceiver.register(service) {
            Timber.v("SCREEN OFF")

            scriptManager.pause(ScriptManager.PauseAction.Pause).let { success ->
                if (success) {
                    val title = context.getString(R.string.script_paused)
                    val msg = context.getString(R.string.screen_turned_off)
                    messages.notify(msg)

                    scope.launch {
                        messageBox.show(title, msg)
                    }
                }
            }
        }

        scope.launch(Dispatchers.Main) {
            combine(
                watchForegroundApp(),
                snapshotFlow { uiStateHolder.uiState != ScriptRunnerUIState.Idle },
            ) { foregroundAllows, scriptActive ->
                // A running or paused script keeps its pause and stop buttons in any app
                foregroundAllows || scriptActive
            }.collect {
                playButtonWanted = it
                updatePlayButton()
            }
        }

        val willAskForToken = prefs.wantsMediaProjectionToken && !hasMediaProjectionToken

        if (!willAskForToken) {
            playButtonReady = true
            updatePlayButton()

            screenshotServiceHolder.prepareScreenshotService()
        }
    }

    fun onScreenConfigChanged() {
        updatePlayButton()

        if (!orientationAllowsPlayButton()) {
            // Pause if script is running
            scope.launch {
                // This delay is to avoid race-condition with screen turn OFF listener
                delay(1.seconds)

                scriptManager.pause(ScriptManager.PauseAction.Pause).let { success ->
                    if (success) {
                        val msg = context.getString(R.string.script_paused)
                        messages.toast(msg)
                    }
                }
            }
        }
    }

    private fun updatePlayButton() {
        if (playButtonReady && orientationAllowsPlayButton() && playButtonWanted) {
            overlay.show()
        } else {
            overlay.hide()
        }
    }

    private fun orientationAllowsPlayButton(): Boolean {
        val isLandscape = displayHelper.metrics.let { it.widthPixels >= it.heightPixels }

        Timber.v(if (isLandscape) "LANDSCAPE" else "PORTRAIT")

        // Hide overlay in Portrait orientation (unless Surface Duo)
        return isLandscape || prefsCore.gameAreaMode.get() == GameAreaMode.Duo
    }

    /**
     * Whether the app in the foreground may show the play button. With an auto-detected server
     * that is only FGO, since FGA can't run a script anywhere else; with a server chosen in the
     * settings it is any app, for FGO versions that FGA doesn't recognize.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun watchForegroundApp(): Flow<Boolean> = combine(
        prefsCore.gameServerRaw.asFlow(),
        prefsCore.useShizuku.asFlow(),
    ) { server, useShizuku -> server to useShizuku }
        .flatMapLatest { (server, useShizuku) ->
            when {
                server != PrefsCore.GAME_SERVER_AUTO_DETECT -> flowOf(true)
                useShizuku -> pollShizukuForFgo()
                else -> TapperService.fgoInForeground
            }
        }

    /**
     * Asks Shizuku for the foreground app every second. When Shizuku can't tell or fails, the
     * play button shows, so that tapping it reports what is wrong with Shizuku.
     */
    private fun pollShizukuForFgo() = flow {
        while (true) {
            val foregroundPackage = withContext(Dispatchers.IO) {
                try {
                    shizukuConnection.call { it.foregroundPackage() }
                } catch (e: KnownException) {
                    // Shizuku isn't running or permitted, which tapping the play button reports
                    null
                } catch (e: Exception) {
                    Timber.w(e, "Couldn't get the foreground app from Shizuku")
                    null
                }
            }

            emit(foregroundPackage == null || GameServers.fromPackageName(foregroundPackage) != null)
            delay(1.seconds)
        }
    }.distinctUntilChanged()

    fun onNewMediaProjectionToken() {
        // We came up without a token, so the service is only running as specialUse. Android 14+
        // wants the mediaProjection type active before getMediaProjection() is called, and now
        // that consent has been granted we're allowed to add it.
        if (!notification.show(withMediaProjection = true)) {
            Timber.e("Stopping the service because the mediaProjection type was rejected")
            service.stopSelf()
            return
        }

        screenshotServiceHolder.prepareScreenshotService()

        playButtonReady = true
        updatePlayButton()
    }
}
