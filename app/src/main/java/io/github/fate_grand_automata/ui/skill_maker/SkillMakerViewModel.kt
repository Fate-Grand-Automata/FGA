package io.github.fate_grand_automata.ui.skill_maker

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.fate_grand_automata.scripts.models.AutoSkillAction
import io.github.fate_grand_automata.scripts.models.EnemyTarget
import io.github.fate_grand_automata.scripts.models.OrderChangeMember
import io.github.fate_grand_automata.scripts.models.ServantTarget
import io.github.fate_grand_automata.scripts.models.Skill
import io.github.fate_grand_automata.scripts.prefs.IPreferences

@HiltViewModel(assistedFactory = SkillMakerViewModel.Factory::class)
class SkillMakerViewModel @AssistedInject constructor(
    val prefs: IPreferences,
    val savedState: SavedStateHandle,
    @Assisted id: String,
) : ViewModel() {
    val battleConfig = prefs.forBattleConfig(id)

    @AssistedFactory
    interface Factory {
        fun create(id: String): SkillMakerViewModel
    }

    val navigation = mutableStateOf<SkillMakerNav>(SkillMakerNav.Main)

    val state = savedState[::savedState.name]
        ?: SkillMakerSavedState()

    private val model: SkillMakerModel = if (state.skillString != null) {
        SkillMakerModel(state.skillString)
    } else {
        val skillString = battleConfig.skillCommand
        val m = try {
            SkillMakerModel(skillString)
        } catch (e: Exception) {
            SkillMakerModel("")
        }

        if (skillString.isNotEmpty()) {
            m.skillCommand.last().let { l ->
                if (l is SkillMakerEntry.Action && l.action is AutoSkillAction.Atk) {
                    // openjdk problem with android 15
                    // https://developer.android.com/about/versions/15/behavior-changes-15#openjdk-api-changes
                    m.skillCommand.removeAt(m.skillCommand.lastIndex)
                    m.skillCommand.add(SkillMakerEntry.Next.Wave(l.action))
                }
            }
        }

        m
    }

    // A hand-edited skill command can contain more command spells than a quest actually grants.
    private val _commandSpellRemaining = mutableIntStateOf(
        (
            MAX_COMMAND_SPELLS - model.skillCommand.count {
                it is SkillMakerEntry.Action && it.action is AutoSkillAction.CommandSpell
            }
            ).coerceIn(0..MAX_COMMAND_SPELLS),
    )
    val commandSpellRemaining: State<Int> = _commandSpellRemaining

    /**
     * The only command spell FGA supports is the NP charge, so the button on the main screen goes
     * straight to picking the servant to charge instead of offering a list of one.
     */
    fun initCommandSpell() {
        if (_commandSpellRemaining.intValue <= 0) {
            navigation.value = SkillMakerNav.CommandSpellUnavailable
            return
        }

        currentSkill = Skill.CommandSpell.NpCharge.autoSkillCode

        navigation.value = SkillMakerNav.CommandSpellTarget
    }

    private val _wave = mutableIntStateOf(
        if (state.skillString != null) {
            state.wave
        } else {
            model.skillCommand.count { it is SkillMakerEntry.Next.Wave } + 1
        },
    )
    private val _turn = mutableIntStateOf(
        if (state.skillString != null) {
            state.turn
        } else {
            model.skillCommand.count { it is SkillMakerEntry.Next } + 1
        },
    )

    private val _currentIndex = mutableIntStateOf(
        if (state.skillString != null) {
            state.currentIndex
        } else {
            model.skillCommand.lastIndex
        },
    )
    val currentIndex: State<Int> = _currentIndex

    private var currentSkill = state.currentSkill

    fun saveState() {
        val saveState = SkillMakerSavedState(
            skillString = model.toString(),
            enemyTarget = enemyTarget.value,
            wave = wave.value,
            turn = turn.value,
            currentSkill = currentSkill,
            currentIndex = currentIndex.value,
        )

        savedState[::savedState.name] = saveState
    }

    override fun onCleared() {
        saveState()
    }

    val skillCommand get() = model.skillCommand

    private fun getSkillCmdString() = model.toString()

    fun setCurrentIndex(index: Int) {
        _currentIndex.intValue = index

        revertToPreviousEnemyTarget()
    }

    private fun add(entry: SkillMakerEntry) {
        model.skillCommand.add(currentIndex.value + 1, entry)
        ++_currentIndex.intValue
    }

    private fun deleteSelected() {
        model.skillCommand.removeAt(currentIndex.value)
        --_currentIndex.intValue
    }

    private fun isEmpty() = currentIndex.value == 0

    private var last: SkillMakerEntry
        get() = model.skillCommand[currentIndex.value]
        set(value) {
            model.skillCommand[currentIndex.value] = value
        }

    private fun reverseIterate(): List<SkillMakerEntry> = model.skillCommand
        .take(currentIndex.value + 1)
        .reversed()

    private val _enemyTarget = mutableStateOf(state.enemyTarget)

    val enemyTarget: State<Int?> = _enemyTarget

    fun setEnemyTarget(target: Int?) {
        _enemyTarget.value = target

        if (target == null) {
            return
        }

        val targetCmd = SkillMakerEntry.Action(
            AutoSkillAction.TargetEnemy(
                EnemyTarget.list[target - 1],
            ),
        )

        val l = last

        // Merge consecutive target changes
        if (!isEmpty() && l is SkillMakerEntry.Action && l.action is AutoSkillAction.TargetEnemy) {
            last = targetCmd
        } else {
            add(targetCmd)
        }
    }

    fun unSelectTargets() = setEnemyTarget(null)

    val wave: State<Int> = _wave
    private fun prevStage() = --_wave.intValue

    val turn: State<Int> = _turn

    private fun prevTurn() = --_turn.intValue

    fun initSkill(skill: Skill) {
        currentSkill = skill.autoSkillCode

        navigation.value = SkillMakerNav.SkillTarget(skill)
    }

    fun noTargetSkill(skill: Skill) {
        currentSkill = skill.autoSkillCode

        targetSkill(null)
    }

    fun back() {
        navigation.value = SkillMakerNav.Main
    }

    fun targetSkill(target: ServantTarget?) {
        targetSkill(listOfNotNull(target))
    }

    fun targetSkill(targets: List<ServantTarget>) {
        val skill = (Skill.Servant.list + Skill.Master.list + Skill.CommandSpell.list)
            .first { it.autoSkillCode == currentSkill }

        add(
            SkillMakerEntry.Action(
                when (skill) {
                    is Skill.Servant -> AutoSkillAction.ServantSkill(skill, targets)

                    is Skill.Master -> AutoSkillAction.MasterSkill(skill, targets.firstOrNull())

                    is Skill.CommandSpell -> {
                        --_commandSpellRemaining.intValue
                        AutoSkillAction.CommandSpell(skill, targets.firstOrNull())
                    }
                },
            ),
        )

        back()
    }

    fun finish(): String {
        _currentIndex.intValue = model.skillCommand.lastIndex

        while (last.let { l -> l is SkillMakerEntry.Next && l.action == AutoSkillAction.Atk.noOp() }) {
            deleteSelected()
        }

        return getSkillCmdString()
    }

    fun nextTurn(atk: AutoSkillAction.Atk) {
        ++_turn.intValue

        add(SkillMakerEntry.Next.Turn(atk))

        back()
    }

    fun nextWave(atk: AutoSkillAction.Atk) {
        ++_wave.intValue
        ++_turn.intValue

        // Uncheck selected targets
        unSelectTargets()

        add(SkillMakerEntry.Next.Wave(atk))

        back()
    }

    fun commitOrderChange(starting: OrderChangeMember.Starting, sub: OrderChangeMember.Sub) {
        // some users first click on l and then on order change
        // removes the last action if it was l
        if (_currentIndex.intValue > 0) {
            val lastAction = model.skillCommand[_currentIndex.intValue]
            if (lastAction is SkillMakerEntry.Action &&
                lastAction.action is AutoSkillAction.MasterSkill &&
                lastAction.action.skill == Skill.Master.C
            ) {
                deleteSelected()
            }
        }

        add(
            SkillMakerEntry.Action(
                AutoSkillAction.OrderChange(
                    starting,
                    sub,
                ),
            ),
        )

        back()
    }

    private fun revertToPreviousEnemyTarget() {
        // Find the previous target, but within the same wave
        val previousTarget = reverseIterate()
            .asSequence()
            .takeWhile { it !is SkillMakerEntry.Next.Wave }
            .filterIsInstance<SkillMakerEntry.Action>()
            .map { it.action }
            .filterIsInstance<AutoSkillAction.TargetEnemy>()
            .firstOrNull()

        if (previousTarget == null) {
            unSelectTargets()
            return
        }

        val target = when (previousTarget.enemy.autoSkillCode) {
            '1' -> 1
            '2' -> 2
            '3' -> 3
            else -> return
        }

        _enemyTarget.value = target
    }

    private fun deleteStageOrTurn() {
        // Decrement Battle/Turn count
        if (last is SkillMakerEntry.Next.Wave) {
            prevStage()
            prevTurn()
        }
        if (last is SkillMakerEntry.Next.Turn) {
            prevTurn()
        }

        // Undo the Battle/Turn change
        deleteSelected()

        revertToPreviousEnemyTarget()
    }

    fun clearAll() {
        _currentIndex.intValue = model.skillCommand.lastIndex

        while (!isEmpty()) {
            onDeleteSelected()
        }
    }

    fun onDeleteSelected() {
        if (!isEmpty()) {
            // Un-select target
            when (val last = last) {
                // Battle/Turn change
                is SkillMakerEntry.Next -> {
                    deleteStageOrTurn()
                }

                is SkillMakerEntry.Action -> {
                    when (last.action) {
                        is AutoSkillAction.TargetEnemy -> {
                            deleteSelected()
                            revertToPreviousEnemyTarget()
                        }

                        is AutoSkillAction.CommandSpell -> {
                            ++_commandSpellRemaining.intValue
                            deleteSelected()
                        }

                        else -> deleteSelected()
                    }
                }

                is SkillMakerEntry.Start -> {
                    // Do nothing
                }
            }
        }
    }

    init {
        revertToPreviousEnemyTarget()
    }

    companion object {
        private const val MAX_COMMAND_SPELLS = 3
    }
}
