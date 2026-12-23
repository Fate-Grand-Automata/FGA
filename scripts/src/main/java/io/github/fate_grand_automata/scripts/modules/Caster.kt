package io.github.fate_grand_automata.scripts.modules

import io.github.fate_grand_automata.scripts.IFgoAutomataApi
import io.github.fate_grand_automata.scripts.Images
import io.github.fate_grand_automata.scripts.entrypoints.AutoBattle
import io.github.fate_grand_automata.scripts.enums.SpamEnum
import io.github.fate_grand_automata.scripts.models.AutoSkillAction
import io.github.fate_grand_automata.scripts.models.CommandCard
import io.github.fate_grand_automata.scripts.models.EnemyTarget
import io.github.fate_grand_automata.scripts.models.FieldSlot
import io.github.fate_grand_automata.scripts.models.ServantTarget
import io.github.fate_grand_automata.scripts.models.Skill
import io.github.fate_grand_automata.scripts.models.battle.BattleState
import io.github.lib_automata.Location
import io.github.lib_automata.dagger.ScriptScope
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@ScriptScope
class Caster @Inject constructor(
    api: IFgoAutomataApi,
    private val state: BattleState,
    private val servantTracker: ServantTracker,
) : IFgoAutomataApi by api {
    private var skillConfirmation: Boolean? = null

    // TODO: Shouldn't be here ideally.
    //  Once we add more spam modes, Skill spam and NP spam can have their own variants.
    fun canSpam(spam: SpamEnum): Boolean {
        val weCanSpam = spam == SpamEnum.Spam
        val weAreInDanger = spam == SpamEnum.Danger &&
            state.chosenTarget != null

        return weCanSpam || weAreInDanger
    }

    /**
     * @return true if the battle screen is shown within [timeout].
     * A short animation can end before the screen is seen to vanish, so only the screen's return is checked.
     */
    private fun waitForAnimationToFinish(timeout: Duration = 5.seconds): Boolean {
        val img = images[Images.BattleScreen]
        // slow devices need this. do not remove.
        locations.battle.screenCheckRegion.waitVanish(img, 2.seconds)
        return locations.battle.screenCheckRegion.exists(img, timeout)
    }

    private fun confirmCommandSpell(): Boolean = locations.battle.master.cancelCommandSpellRegion.exists(
        images[Images.Cancel],
        timeout = 2.seconds,
    )

    private fun confirmSkillUse() {
        if (skillConfirmation == null) {
            skillConfirmation = locations.battle.skillUseRegion.exists(images[Images.SkillUse], 0.5.seconds)
        }
        if (skillConfirmation == true) {
            locations.battle.skillOkClick.click()
        }
    }

    private fun castSkill(skill: Skill, target: ServantTarget?) = castSkill(skill, listOfNotNull(target))

    private fun castSkill(skill: Skill, targets: List<ServantTarget>) {
        when (skill) {
            is Skill.Master -> locations.battle.master.locate(skill)
            is Skill.Servant -> locations.battle.locate(skill)
            is Skill.CommandSpell -> locations.battle.master.locate(skill)
        }.click()

        if (skill is Skill.CommandSpell) {
            // has an extra confirmation window

            0.5.seconds.wait()
            val isCommandSpellExist = confirmCommandSpell()
            if (isCommandSpellExist) {
                locations.battle.skillOkClick.click()
            } else {
                throw AutoBattle.BattleExitException(AutoBattle.ExitReason.OutOfCommandSpells)
            }

            0.5.seconds.wait()
        } else {
            confirmSkillUse()
        }

        targets.forEach { target ->
            prefs.skillDelay.wait()

            selectSkillTarget(target)
        }

        // Close the window that opens up if skill is on cool-down
        // Also triggers skill speedup for FGO servers with that feature
        // If we wait for too long here, the vanishing Attack button will not be detected in waitForAnimationToFinish()
        locations.battle.extraInfoWindowCloseClick.click()

        if (targets.contains(ServantTarget.Transform)) {
            // The transformation animation is long
            waitForAnimationToFinish(15.seconds)
            val slot = when (skill) {
                Skill.Servant.B3 -> FieldSlot.B
                Skill.Servant.C3 -> FieldSlot.C
                else -> FieldSlot.A
            }
            servantTracker.servantTransformed(slot)
        } else {
            val isBattleScreenBack = waitForAnimationToFinish()

            // A skill with a choice can change the NP type (e.g. Emiya's or BB Dubai's).
            // The details dialog can only be opened once the battle screen is back.
            if (skill is Skill.Servant && targets.any { it.isChoice() }) {
                if (isBattleScreenBack) {
                    servantTracker.refreshNpCardType(skill.fieldSlot())
                } else {
                    servantTracker.npCardTypeMayHaveChanged(skill.fieldSlot())
                }
            }
        }
    }

    private fun ServantTarget.isChoice() = when (this) {
        ServantTarget.A, ServantTarget.B, ServantTarget.C, ServantTarget.Transform -> false
        else -> true
    }

    private fun Skill.Servant.fieldSlot() = when (this) {
        in Skill.Servant.list.take(3) -> FieldSlot.A
        in Skill.Servant.list.slice(3..5) -> FieldSlot.B
        else -> FieldSlot.C
    }

    fun castServantSkill(skill: Skill.Servant, target: ServantTarget?) = castSkill(skill, target)

    fun castServantSkill(skill: Skill.Servant, targets: List<ServantTarget>) = castSkill(skill, targets)

    fun selectSkillTarget(target: ServantTarget) {
        val actualTarget = when (target) {
            ServantTarget.A, ServantTarget.B, ServantTarget.C -> {
                val deployed = servantTracker.deployed

                // How many servants on field?
                when (deployed.size) {
                    1 -> ServantTarget.B

                    2 -> {
                        when (target) {
                            ServantTarget.A -> ServantTarget.Left

                            ServantTarget.C -> ServantTarget.Right

                            ServantTarget.B -> {
                                when (null) {
                                    deployed[FieldSlot.A] -> ServantTarget.Left
                                    deployed[FieldSlot.C] -> ServantTarget.Right
                                    else -> ServantTarget.Left // Assume Left when Slot B is empty
                                }
                            }
                        }
                    }

                    else -> target
                }
            }

            else -> target
        }

        locations.battle.locate(actualTarget)?.click()
    }

    private fun openCommandSpellMenu() {
        val commandSpellMatch = locations.battle.master.commandSpellSearchRegion.find(
            images[Images.CommandSpell],
        )
        if (commandSpellMatch != null) {
            Location(commandSpellMatch.region.x, 150).click()
        } else {
            throw AutoBattle.BattleExitException(AutoBattle.ExitReason.OutOfCommandSpells)
        }

        0.5.seconds.wait()
    }

    fun castCommandSpell(skill: Skill.CommandSpell, target: ServantTarget?) {
        openCommandSpellMenu()

        castSkill(skill, target)
    }

    private fun openMasterSkillMenu() {
        locations.battle.master.masterSkillOpenClick.click()

        // Increased from 0.5 to 1.5 seconds to account for slower devices and ensure the menu opens reliably.
        1.5.seconds.wait()
    }

    fun castMasterSkill(skill: Skill.Master, target: ServantTarget? = null) {
        openMasterSkillMenu()

        castSkill(skill, target)
    }

    fun orderChange(action: AutoSkillAction.OrderChange) {
        openMasterSkillMenu()

        // Click on order change skill
        locations.battle.master.locate(Skill.Master.C).click()

        confirmSkillUse()

        0.3.seconds.wait()

        locations.battle.locate(action.starting).click()
        locations.battle.locate(action.sub).click()

        0.3.seconds.wait()

        locations.battle.orderChangeOkClick.click()

        // Extra wait to allow order change dialog to close
        0.3.seconds.wait()
        // speed up animation
        locations.battle.extraInfoWindowCloseClick.click()

        waitForAnimationToFinish(15.seconds)

        // Extra wait for the lag introduced by Order change
        prefs.waitAfterOrderChange.wait()

        servantTracker.orderChanged(action.starting, action.sub)
    }

    fun selectEnemyTarget(enemy: EnemyTarget) {
        locations.battle.locate(enemy).click()

        0.5.seconds.wait()

        // Exit any extra menu
        locations.battle.extraInfoWindowCloseClick.click()
    }

    fun use(np: CommandCard.NP) {
        locations.attack.clickLocation(np).click()

        // click in top right to exit any cooldown/stun warning
        (locations.battle.extraInfoWindowCloseClick - Location(0, 400)).click()
    }

    fun use(card: CommandCard.Face) {
        locations.attack.clickLocation(card).click()
    }
}
