package io.github.fate_grand_automata.root

import io.github.fate_grand_automata.imaging.ScreencapSource
import java.io.DataInputStream

/**
 * Runs `screencap` in a [SuperUser] shell that stays open between screenshots.
 */
class RootScreencapSource(private val superUser: SuperUser) : ScreencapSource {
    override fun capture(read: (DataInputStream) -> Unit) {
        superUser.writeLine("/system/bin/screencap")
        read(superUser.inStream)
    }

    override fun close() = superUser.close()
}
