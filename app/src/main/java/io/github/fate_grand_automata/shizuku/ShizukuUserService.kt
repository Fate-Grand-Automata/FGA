package io.github.fate_grand_automata.shizuku

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent
import android.view.Surface
import androidx.annotation.Keep
import io.github.fate_grand_automata.BuildConfig
import io.github.fate_grand_automata.util.FgaTree
import timber.log.Timber
import java.lang.reflect.Method
import kotlin.system.exitProcess

/**
 * Runs as the shell user in a separate process that Shizuku starts with `app_process`.
 *
 * Neither `AutomataApplication` nor Hilt exist in that process, so this class can't use
 * injected or app-wide objects; plain classes from the APK are fine. Hidden APIs are not
 * restricted in `app_process`.
 */
@Keep
@SuppressLint("PrivateApi")
class ShizukuUserService(private val context: Context?) : IShizukuService.Stub() {
    /**
     * Shizuku servers older than v13 don't pass a [Context], which only disables
     * [foregroundPackage].
     */
    constructor() : this(null)

    @Synchronized
    override fun configureFga(enable: Boolean): Boolean {
        fun runCommand(vararg args: String): Boolean {
            val process = ProcessBuilder(*args).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            return process.waitFor() == 0 && output.isBlank()
        }

        val user = "current"
        val app = BuildConfig.APPLICATION_ID
        val mode = if (enable) "allow" else "default"
        val permission = android.Manifest.permission.WRITE_SECURE_SETTINGS
        // Revocation can stop FGA. Restore the prompt first.
        if (!runCommand("cmd", "appops", "set", "--user", user, app, "PROJECT_MEDIA", mode)) return false
        return runCommand("pm", if (enable) "grant" else "revoke", "--user", user, app, permission)
    }

    private val inputManager: Any
    private val injectInputEvent: Method

    init {
        // AutomataApplication doesn't run in this process, so nothing else sets up logging
        if (Timber.treeCount == 0) {
            Timber.plant(FgaTree())
        }

        val inputManagerClass = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Class.forName("android.hardware.input.InputManagerGlobal")
        } else {
            InputManager::class.java
        }

        inputManager = inputManagerClass.getMethod("getInstance").invoke(null)!!
        injectInputEvent = inputManagerClass.getMethod(
            "injectInputEvent",
            InputEvent::class.java,
            Int::class.javaPrimitiveType,
        )
    }

    /**
     * Running mirrors by id, e.g. one for screenshots and one for screen recording.
     */
    private val mirrors = mutableMapOf<Int, MirrorDisplay>()
    private var nextMirrorId = 0

    @Synchronized
    override fun destroy() {
        mirrors.values.forEach { it.release() }
        exitProcess(0)
    }

    @Synchronized
    override fun startMirror(surface: Surface, width: Int, height: Int): Int = try {
        val id = nextMirrorId++
        mirrors[id] = MirrorDisplay.create(surface, width, height)
        id
    } catch (e: Throwable) {
        Timber.e(e, "Could not mirror the screen")
        -1
    }

    @Synchronized
    override fun stopMirror(id: Int) {
        mirrors.remove(id)?.release()
    }

    override fun injectTouch(action: Int, x: Float, y: Float, downTime: Long): Boolean {
        val pointer = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_FINGER
        }
        val coordinates = MotionEvent.PointerCoords().apply {
            this.x = x
            this.y = y
            pressure = 1f
            size = 1f
        }

        val event = MotionEvent.obtain(
            downTime,
            SystemClock.uptimeMillis(),
            action,
            1,
            arrayOf(pointer),
            arrayOf(coordinates),
            0,
            0,
            1f,
            1f,
            0,
            0,
            InputDevice.SOURCE_TOUCHSCREEN,
            0,
        )

        return try {
            injectInputEvent.invoke(inputManager, event, INJECT_INPUT_EVENT_MODE_ASYNC) as Boolean
        } finally {
            event.recycle()
        }
    }

    override fun foregroundPackage(): String? {
        val activityManager = context?.getSystemService(ActivityManager::class.java)
            ?: return null

        // The shell user holds REAL_GET_TASKS, so this lists other apps' tasks too.
        @Suppress("DEPRECATION")
        return activityManager.getRunningTasks(1)
            .firstOrNull()
            ?.topActivity
            ?.packageName
    }

    override fun screencap(output: ParcelFileDescriptor) {
        // Closing the pipe on any failure gives the reader an EOF instead of a hang
        ParcelFileDescriptor.AutoCloseOutputStream(output).use { pipe ->
            val process = ProcessBuilder("/system/bin/screencap").start()

            try {
                process.inputStream.use { it.copyTo(pipe, bufferSize = 64 * 1024) }
            } finally {
                process.destroy()
            }
        }
    }

    private companion object {
        // Hidden constant InputManager.INJECT_INPUT_EVENT_MODE_ASYNC
        const val INJECT_INPUT_EVENT_MODE_ASYNC = 0
    }
}
