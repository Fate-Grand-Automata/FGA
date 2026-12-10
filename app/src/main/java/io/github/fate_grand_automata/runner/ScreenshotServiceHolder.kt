package io.github.fate_grand_automata.runner

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ServiceScoped
import io.github.fate_grand_automata.imaging.ImageReaderScreenshotService
import io.github.fate_grand_automata.imaging.MediaProjectionMirror
import io.github.fate_grand_automata.imaging.ScreencapScreenshotService
import io.github.fate_grand_automata.imaging.ScreencapSource
import io.github.fate_grand_automata.root.RootScreencapSource
import io.github.fate_grand_automata.root.SuperUser
import io.github.fate_grand_automata.scripts.FgoGameAreaManager
import io.github.fate_grand_automata.scripts.prefs.IPreferences
import io.github.fate_grand_automata.shizuku.ShizukuConnection
import io.github.fate_grand_automata.shizuku.ShizukuScreencapSource
import io.github.fate_grand_automata.shizuku.ShizukuScreenshotService
import io.github.fate_grand_automata.util.DisplayHelper
import io.github.fate_grand_automata.util.StorageProvider
import io.github.fate_grand_automata.util.makeLandscape
import io.github.lib_automata.ColorManager
import io.github.lib_automata.Location
import io.github.lib_automata.PlatformImpl
import io.github.lib_automata.RealScale
import io.github.lib_automata.ResizedScreenshotProvider
import io.github.lib_automata.ScreenshotService
import io.github.lib_automata.Size
import timber.log.Timber
import javax.inject.Inject
import kotlin.math.roundToInt

@ServiceScoped
class ScreenshotServiceHolder @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val prefs: IPreferences,
    private val storageProvider: StorageProvider,
    private val display: DisplayHelper,
    private val colorManager: ColorManager,
    private val mediaProjectionManager: MediaProjectionManager,
    private val platformImpl: PlatformImpl,
    private val shizukuConnection: ShizukuConnection,
) : AutoCloseable {
    var screenshotService: ScreenshotService? = null
        private set

    fun prepareScreenshotService() {
        val landscapeMetrics = display.metrics.makeLandscape()
        val size = Size(landscapeMetrics.widthPixels, landscapeMetrics.heightPixels)
        val scale = RealScale(
            gameAreaManager = FgoGameAreaManager(
                size,
                offset = { Location() },
            ),
        ).screenToImage

        // Mirrored displays render straight at this size, screencap gets resized to it
        val scaledSize = size * (scale ?: 1.0)

        screenshotService = try {
            when {
                prefs.useShizuku -> ShizukuScreenshotService(
                    context,
                    storageProvider,
                    shizukuConnection,
                    colorManager,
                    scaledSize,
                    fallback = { screencapService(ShizukuScreencapSource(shizukuConnection), scale) },
                )

                prefs.useRootForScreenshots -> screencapService(RootScreencapSource(SuperUser()), scale)

                else -> mediaProjectionService(scaledSize, scale, landscapeMetrics.densityDpi)
            }
        } catch (e: Exception) {
            Timber.e(e, "Error preparing screenshot service")
            null
        }
    }

    private fun screencapService(source: ScreencapSource, scale: Double?): ScreenshotService {
        val service = ScreencapScreenshotService(source, colorManager)

        return if (scale != null) {
            ResizedScreenshotProvider(service, scale, platformImpl)
        } else {
            service
        }
    }

    private fun mediaProjectionService(scaledSize: Size, scale: Double?, densityDpi: Int): ScreenshotService? {
        // Cloning the Intent allows reuse.
        // Otherwise, the Intent gets consumed and MediaProjection cannot be started multiple times.
        val token = ScriptRunnerService.mediaProjectionToken?.clone() as Intent

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // not allowed to reuse tokens on Android 14
            ScriptRunnerService.mediaProjectionToken = null
        }

        val mediaProjection =
            mediaProjectionManager.getMediaProjection(Activity.RESULT_OK, token)

        if (mediaProjection == null) {
            Timber.e("MediaProjection is null, cannot prepare screenshot service")

            return null
        }

        val scaledDensity = (densityDpi / (scale ?: 1.0)).roundToInt()

        return ImageReaderScreenshotService(
            colorManager,
            MediaProjectionMirror(context, mediaProjection, scaledSize, scaledDensity, storageProvider),
        )
    }

    override fun close() {
        screenshotService?.close()
        screenshotService = null
    }
}
