package io.github.fate_grand_automata.scripts.modules

import io.github.fate_grand_automata.IStorageProvider
import io.github.fate_grand_automata.scripts.IFgoAutomataApi
import io.github.fate_grand_automata.scripts.Images
import io.github.lib_automata.Pattern
import io.github.lib_automata.ScreenshotService
import io.github.lib_automata.dagger.ScriptScope
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@ScriptScope
class ScreenshotDrops @Inject constructor(
    api: IFgoAutomataApi,
    private val screenshotService: ScreenshotService,
    private val storageProvider: IStorageProvider,
) : IFgoAutomataApi by api {
    fun screenshotDrops() {
        if (!prefs.screenshotDrops) {
            return
        }

        val drops = mutableListOf<Pattern>()

        try {
            for (i in 0..1) {
                useColor {
                    if (prefs.screenshotDropsUnmodified) {
                        drops.add(screenshotService.takeScreenshot().copy())
                    } else {
                        drops.add(locations.scriptArea.getPattern())
                    }
                }

                // check if we need to scroll to see more drops
                if (i == 0 && images[Images.DropScrollbar] in locations.resultDropScrollbarRegion) {
                    // scroll to end
                    locations.resultDropScrollEndClick.click()
                } else {
                    break
                }
            }
        } catch (e: Exception) {
            // Storage only takes ownership of the copies once they are handed over
            drops.forEach { it.close() }
            throw e
        }

        storageProvider.dropScreenshot(drops)
    }

    fun screenshotBond() {
        if (!prefs.screenshotBond) {
            return
        }

        useColor {
            try {
                prefs.hidePlayButton = true
                1.seconds.wait()
                val pattern = screenshotService.takeScreenshot().copy()

                storageProvider.dropBondScreenShot(pattern, server = prefs.gameServer)
            } finally {
                prefs.hidePlayButton = false
            }
        }
    }
}
