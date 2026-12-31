package io.github.fate_grand_automata.scripts.models

import assertk.all
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasMessage
import assertk.assertions.hasSize
import assertk.assertions.index
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.prop
import io.github.fate_grand_automata.scripts.entrypoints.AutoBattle
import kotlin.test.Test

class AutoSkillCommandTest {
    private fun parseFirstAction(command: String) = AutoSkillCommand.parse(command)[0, 0].single()

    private fun parseServantTargets(command: String) =
        (parseFirstAction(command) as AutoSkillAction.ServantSkill).targets

    @Test
    fun `plain Servant targets stay Servant targets`() {
        assertThat(parseFirstAction("e2"))
            .isInstanceOf<AutoSkillAction.ServantSkill>()
            .all {
                prop(AutoSkillAction.ServantSkill::skill).isEqualTo(Skill.Servant.B2)
                prop(AutoSkillAction.ServantSkill::targets).containsExactly(ServantTarget.B)
            }
    }

    @Test
    fun `skill without target has no targets`() {
        assertThat(parseServantTargets("a")).isEmpty()
    }

    @Test
    fun `NP Type 2 options parse to Left and Right`() {
        assertThat(parseServantTargets("b7")).containsExactly(ServantTarget.Left)
        assertThat(parseServantTargets("b8")).containsExactly(ServantTarget.Right)
    }

    @Test
    fun `NP Type 3 options parse to their own targets`() {
        assertThat(parseServantTargets("e[Np3A]")).containsExactly(ServantTarget.SpecialTarget.ChangeNp3OptionA)
        assertThat(parseServantTargets("e[Np3B]")).containsExactly(ServantTarget.SpecialTarget.ChangeNp3OptionB)
        assertThat(parseServantTargets("e([Np3C])")).containsExactly(ServantTarget.SpecialTarget.ChangeNp3OptionC)
    }

    @Test
    fun `Transform parses to its own target`() {
        assertThat(parseServantTargets("cM")).containsExactly(ServantTarget.Transform)
    }

    @Test
    fun `Choice options parse to their own targets`() {
        assertThat(parseServantTargets("b[Ch2A]")).containsExactly(ServantTarget.SpecialTarget.Choice2OptionA)
        assertThat(parseServantTargets("b[Ch2B]")).containsExactly(ServantTarget.SpecialTarget.Choice2OptionB)
        assertThat(parseServantTargets("c[Ch3A]")).containsExactly(ServantTarget.SpecialTarget.Choice3OptionA)
        assertThat(parseServantTargets("c[Ch3B]")).containsExactly(ServantTarget.SpecialTarget.Choice3OptionB)
        assertThat(parseServantTargets("c[Ch3C]")).containsExactly(ServantTarget.SpecialTarget.Choice3OptionC)
    }

    @Suppress("DEPRECATION")
    @Test
    fun `old Choice codes still parse`() {
        assertThat(parseServantTargets("bK")).containsExactly(ServantTarget.Option1)
        assertThat(parseServantTargets("bU")).containsExactly(ServantTarget.Option2)
    }

    @Test
    fun `several targets in brackets keep their order`() {
        assertThat(parseServantTargets("b([Ch2A]1)"))
            .containsExactly(ServantTarget.SpecialTarget.Choice2OptionA, ServantTarget.A)

        assertThat(parseServantTargets("h(2[Ch3B])"))
            .containsExactly(ServantTarget.B, ServantTarget.SpecialTarget.Choice3OptionB)
    }

    @Test
    fun `Master Skill with and without target`() {
        assertThat(parseFirstAction("k3"))
            .isInstanceOf<AutoSkillAction.MasterSkill>()
            .all {
                prop(AutoSkillAction.MasterSkill::skill).isEqualTo(Skill.Master.B)
                prop(AutoSkillAction.MasterSkill::target).isEqualTo(ServantTarget.C)
            }

        assertThat(parseFirstAction("j"))
            .isInstanceOf<AutoSkillAction.MasterSkill>()
            .prop(AutoSkillAction.MasterSkill::target)
            .isNull()
    }

    @Test
    fun `Command Spell targets a Servant`() {
        assertThat(parseFirstAction("o2"))
            .isInstanceOf<AutoSkillAction.CommandSpell>()
            .all {
                prop(AutoSkillAction.CommandSpell::skill).isEqualTo(Skill.CommandSpell.NpCharge)
                prop(AutoSkillAction.CommandSpell::target).isEqualTo(ServantTarget.B)
            }
    }

    @Test
    fun `Order Change swaps a starting member with a sub member`() {
        assertThat(parseFirstAction("x31"))
            .isInstanceOf<AutoSkillAction.OrderChange>()
            .all {
                prop(AutoSkillAction.OrderChange::starting).isEqualTo(OrderChangeMember.Starting.C)
                prop(AutoSkillAction.OrderChange::sub).isEqualTo(OrderChangeMember.Sub.A)
            }
    }

    @Test
    fun `enemy target`() {
        assertThat(parseFirstAction("t2"))
            .isInstanceOf<AutoSkillAction.TargetEnemy>()
            .prop(AutoSkillAction.TargetEnemy::enemy)
            .isEqualTo(EnemyTarget.B)
    }

    @Test
    fun `NPs and cards before NP merge into one attack`() {
        assertThat(parseFirstAction("n145"))
            .isEqualTo(AutoSkillAction.Atk(setOf(CommandCard.NP.A, CommandCard.NP.B), cardsBeforeNP = 1))
    }

    @Test
    fun `a skill between NPs splits the attack`() {
        assertThat(AutoSkillCommand.parse("4a5")[0, 0]).all {
            hasSize(3)
            index(0).isEqualTo(AutoSkillAction.Atk.np(CommandCard.NP.A))
            index(2).isEqualTo(AutoSkillAction.Atk.np(CommandCard.NP.B))
        }
    }

    @Test
    fun `0 is an attack without NP`() {
        assertThat(parseFirstAction("0")).isEqualTo(AutoSkillAction.Atk.noOp())
    }

    @Test
    fun `waves and turns split the command`() {
        val command = AutoSkillCommand.parse("a,#,b,c4,#,")

        assertThat(command.stages.map { wave -> wave.map { it.size } })
            .containsExactly(listOf(1), listOf(1, 2), listOf(0))
        assertThat(command[1, 1].first())
            .isInstanceOf<AutoSkillAction.ServantSkill>()
            .prop(AutoSkillAction.ServantSkill::skill)
            .isEqualTo(Skill.Servant.A3)
        assertThat(command[5, 0]).isEmpty()
    }

    private fun assertParseError(command: String, message: String) {
        assertFailure { AutoSkillCommand.parse(command) }
            .isInstanceOf<AutoBattle.BattleExitException>()
            .prop(AutoBattle.BattleExitException::reason)
            .isInstanceOf<AutoBattle.ExitReason.SkillCommandParseError>()
            .prop(AutoBattle.ExitReason.SkillCommandParseError::cause)
            .isNotNull()
            .hasMessage(message)
    }

    @Test
    fun `invalid commands fail to parse`() {
        assertParseError("z", "Unknown character: z")
        assertParseError("e[Np3A", "Found [ but no matching ] in Skill Command")
        assertParseError("e[]", "Command Can't be empty")
        assertParseError("e[Np4A]", "Special target \"Np4A\" not found")
        assertParseError("e(1", "Found ( but no matching ) in Skill Command")
        assertParseError("e([Ch2A)", "Found [ but no matching ] in Skill Command")
        assertParseError("e([Foo])", "Special target \"Foo\" not found")
    }
}
