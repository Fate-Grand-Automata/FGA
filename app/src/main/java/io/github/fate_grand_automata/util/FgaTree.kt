package io.github.fate_grand_automata.util

import android.util.Log
import io.github.fate_grand_automata.BuildConfig
import timber.log.Timber

/**
 * FGA's Timber tree: everything in debug builds, only warnings and errors in release builds.
 *
 * Planted by [AutomataApplication] and, in its own process, by the Shizuku user service.
 */
class FgaTree : Timber.DebugTree() {
    override fun isLoggable(tag: String?, priority: Int): Boolean = if (BuildConfig.DEBUG) true else priority > Log.INFO
}
