package io.github.fate_grand_automata.scripts.supportSelection
import io.github.fate_grand_automata.scripts.IFgoAutomataApi
import io.github.fate_grand_automata.scripts.Images
import io.github.lib_automata.Region
import io.github.lib_automata.dagger.ScriptScope
import javax.inject.Inject

@ScriptScope
class SupportSelectionGrandChecker @Inject constructor(
    api: IFgoAutomataApi
): IFgoAutomataApi by api {
    fun isGrandPresent(region: Region): Boolean {
        return region.exists(images[Images.GrandCeLabel])
    }

    /**
     * Checks whether the support in [bounds] is a Grand Servant by looking for the label
     * above its Grand CE slots.
     */
    fun isGrand(bounds: SupportBounds): Boolean {
        val grandCeListRegion = bounds.region.clip(locations.support.grandCeListRegion)
        val labelRegion = locations.support.grandCeLabelRegion
            .copy(y = grandCeListRegion.y + 40)

        return isGrandPresent(labelRegion)
    }
}
