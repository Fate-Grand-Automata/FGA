package io.github.fate_grand_automata.scripts.attack

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isNull
import io.github.fate_grand_automata.scripts.enums.BraveChainEnum
import io.github.fate_grand_automata.scripts.enums.CardTypeEnum
import io.github.fate_grand_automata.scripts.models.CommandCard
import io.github.fate_grand_automata.scripts.models.FieldSlot
import io.github.fate_grand_automata.scripts.models.NPUsage
import io.github.fate_grand_automata.scripts.modules.attack.AvoidChainHandler
import kotlin.test.Test

class AvoidChainTest {
    val braveChainEnums = BraveChainEnum.entries

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ)`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.A,
                CommandCard.Face.B,
                CommandCard.Face.E,
                CommandCard.Face.C,
                CommandCard.Face.D,
            )
        }
    }

    @Test
    fun `Standard - lineup2 (1SB,5SQ,2KQ,3NA,4NA)`() {
        val cards = AttackLineUps.Standard.lineup2
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.A,
                CommandCard.Face.B,
                CommandCard.Face.E,
                CommandCard.Face.C,
                CommandCard.Face.D,
            )
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 1Kama-NP`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.A,
                CommandCard.Face.B,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.E,
            )
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 1Kama-NP, with npTypes`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Quick,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.A,
                CommandCard.Face.B,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.E,
            )
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 2Scathach-NP, with npTypes`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.B), 0),
                npTypes = mapOf(
                    FieldSlot.B to CardTypeEnum.Quick,
                ),
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Always,
                BraveChainEnum.WithNP,
                ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.E,
                        CommandCard.Face.B,
                        CommandCard.Face.C,
                        CommandCard.Face.D,
                    )

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.B,
                        CommandCard.Face.C,
                        CommandCard.Face.D,
                        CommandCard.Face.E,
                    )
            }
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 3Nero-NP, with npTypes`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.C), 0),
                npTypes = mapOf(
                    FieldSlot.C to CardTypeEnum.Arts,
                ),
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Always,
                BraveChainEnum.WithNP,
                ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.C,
                        CommandCard.Face.B,
                        CommandCard.Face.D,
                        CommandCard.Face.E,
                    )
            }
        }
    }

    @Test
    fun `BusterFocus - lineup01 (1KB,2KB,3NA,4NA,5KB)`() {
        val cards = AttackLineUps.BusterFocus.lineup01
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Always ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.C,
                        CommandCard.Face.B,
                        CommandCard.Face.D,
                        CommandCard.Face.E,
                    )
            }
        }
    }

    @Test
    fun `BusterFocus - lineup01 (1KB,2KB,3NA,4NA,5KB) + 1 NP (2Kiyohime)`() {
        val cards = AttackLineUps.BusterFocus.lineup01
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.B), 0),
                npTypes = mapOf(
                    FieldSlot.B to CardTypeEnum.Buster,
                ),
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Always,
                BraveChainEnum.WithNP,
                ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.C,
                        CommandCard.Face.B,
                        CommandCard.Face.D,
                        CommandCard.Face.E,
                    )
            }
        }
    }

    @Test
    fun `BusterFocus - lineup11 (1KB,2KB,3NB,4NB,5KB)`() {
        val cards = AttackLineUps.BusterFocus.lineup11
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.B), 0),
                npTypes = mapOf(
                    FieldSlot.B to CardTypeEnum.Buster,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).isEmpty()
        }
    }

    @Test
    fun `SingleServantOnly - lineup1 (1B,2Q,3A,4B,5Q)`() {
        val cards = AttackLineUps.SingleServantOnly.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Avoid ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.B,
                        CommandCard.Face.D,
                        CommandCard.Face.C,
                        CommandCard.Face.E,
                    )
            }
        }
    }

    @Test
    fun `SingleServantOnly - lineup2 (1B,4B,5Q,2Q,3A)`() {
        val cards = AttackLineUps.SingleServantOnly.lineup2
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Avoid ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.D,
                        CommandCard.Face.E,
                        CommandCard.Face.B,
                        CommandCard.Face.C,
                    )
            }
        }
    }

    @Test
    fun `SingleServantOnly - lineup3 (5Q,2Q,3A,1B,4B)`() {
        val cards = AttackLineUps.SingleServantOnly.lineup3
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Avoid ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.E,
                        CommandCard.Face.B,
                        CommandCard.Face.C,
                        CommandCard.Face.A,
                        CommandCard.Face.D,
                    )
            }
        }
    }

    // Scenario for when 2 card types are found but not the 3rd
    @Test
    fun `SingleServantOnly - lineup4 (1B,2Q,3Q,4B,5Q)`() {
        val cards = AttackLineUps.SingleServantOnly.lineup4
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Avoid ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.A,
                        CommandCard.Face.B,
                        CommandCard.Face.C,
                        CommandCard.Face.D,
                        CommandCard.Face.E,
                    )
            }
        }
    }

    // Scenario for when 2 card types are found but not the 3rd
    @Test
    fun `SingleServantOnly - lineup5 (5Q,2Q,3Q,1B,4B)`() {
        val cards = AttackLineUps.SingleServantOnly.lineup5
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            when (braveChainEnum) {
                BraveChainEnum.Avoid ->
                    assertThat(picked, braveChainEnum.toString()).isEmpty()

                else ->
                    assertThat(picked, braveChainEnum.toString()).containsExactly(
                        CommandCard.Face.E,
                        CommandCard.Face.B,
                        CommandCard.Face.A,
                        CommandCard.Face.C,
                        CommandCard.Face.D,
                    )
            }
        }
    }

    @Test
    fun `Avoid selects a face card with two NPs from other Servants`() {
        val cards = AttackLineUps.SingleServantOnly.lineup1
        val picked = AvoidChainHandler.pick(
            cards = cards,
            npUsage = NPUsage(setOf(CommandCard.NP.A, CommandCard.NP.C), 0),
            npTypes = mapOf(
                FieldSlot.A to CardTypeEnum.Quick,
                FieldSlot.C to CardTypeEnum.Arts,
            ),
        )

        assertThat(picked?.map { it.card } ?: emptyList()).containsExactly(
            CommandCard.Face.B,
            CommandCard.Face.A,
            CommandCard.Face.C,
            CommandCard.Face.D,
            CommandCard.Face.E,
        )
    }

    @Test
    fun `Avoid returns null when the NP and all face cards share a Servant`() {
        val picked = AvoidChainHandler.pick(
            cards = AttackLineUps.SingleServantOnly.lineup1,
            npUsage = NPUsage(setOf(CommandCard.NP.B), 0),
            avoidCardChains = false,
        )

        assertThat(picked).isNull()
    }

    @Test
    fun `Avoid returns null when the NP and all face cards share a color`() {
        val picked = AvoidChainHandler.pick(
            cards = AttackLineUps.BusterFocus.lineup11,
            braveChainEnum = BraveChainEnum.None,
            npUsage = NPUsage(setOf(CommandCard.NP.B), 0),
            npTypes = mapOf(FieldSlot.B to CardTypeEnum.Buster),
            avoidCardChains = true,
        )

        assertThat(picked).isNull()
    }

    /**
     * Two NP scenario
     */
    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 2 NP (1Kama, 3Nero), with npTypes`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A, CommandCard.NP.C), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Quick,
                    FieldSlot.C to CardTypeEnum.Arts,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.B,
                CommandCard.Face.A,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.E,
            )
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 2 NP (1Kama, 2Scathach), with npTypes`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A, CommandCard.NP.B), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Quick,
                    FieldSlot.B to CardTypeEnum.Quick,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.A,
                CommandCard.Face.B,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.E,
            )
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 2 NP (1B, 2B), with npTypes`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A, CommandCard.NP.B), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Buster,
                    FieldSlot.B to CardTypeEnum.Buster,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.B,
                CommandCard.Face.A,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.E,
            )
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 3 NP, with npTypes`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A, CommandCard.NP.B, CommandCard.NP.C), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Quick,
                    FieldSlot.B to CardTypeEnum.Quick,
                    FieldSlot.C to CardTypeEnum.Arts,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).isEmpty()
        }
    }

    @Test
    fun `Standard - lineup1 (1SB,2KQ,3NA,4NA,5SQ) + 1 Unknown NP`() {
        val cards = AttackLineUps.Standard.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Unknown,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).isEmpty()
        }
    }

    @Test
    fun `Unknown - lineup1 (1 Unknown)`() {
        val cards = AttackLineUps.Unknown.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.B,
                CommandCard.Face.C,
                CommandCard.Face.E,
                CommandCard.Face.D,
                CommandCard.Face.A,
            )
        }
    }

    @Test
    fun `Unknown - lineup1 (1 Unknown) + 1 Valid NP`() {
        val cards = AttackLineUps.Unknown.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.B,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.E,
                CommandCard.Face.A,
            )
        }
    }

    @Test
    fun `Unknown - lineup1 (1 Unknown) + 1 Valid NP, with npTypes`() {
        val cards = AttackLineUps.Unknown.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Quick,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.B,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.E,
                CommandCard.Face.A,
            )
        }
    }

    @Test
    fun `Unknown - lineup1 (1 Unknown) + 1 Unknown NP`() {
        val cards = AttackLineUps.Unknown.lineup1
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Unknown,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).isEmpty()
        }
    }

    @Test
    fun `Unknown - lineup2 (2 Unknown)`() {
        val cards = AttackLineUps.Unknown.lineup2
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.C,
                CommandCard.Face.E,
                CommandCard.Face.D,
                CommandCard.Face.A,
                CommandCard.Face.B,
            )
        }
    }

    @Test
    fun `Unknown - lineup3 (3 Unknown)`() {
        val cards = AttackLineUps.Unknown.lineup3
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).isEmpty()
        }
    }

    @Test
    fun `Unknown - lineup3 (3 Unknown) + 1 Valid NP`() {
        val cards = AttackLineUps.Unknown.lineup3
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.D,
                CommandCard.Face.E,
                CommandCard.Face.A,
                CommandCard.Face.B,
                CommandCard.Face.C,
            )
        }
    }

    @Test
    fun `Unknown - lineup3 (3 Unknown) + 1 Valid NP, with npTypes`() {
        val cards = AttackLineUps.Unknown.lineup3
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
                npUsage = NPUsage(setOf(CommandCard.NP.A), 0),
                npTypes = mapOf(
                    FieldSlot.A to CardTypeEnum.Quick,
                ),
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.D,
                CommandCard.Face.E,
                CommandCard.Face.A,
                CommandCard.Face.B,
                CommandCard.Face.C,
            )
        }
    }

    @Test
    fun `Unknown - lineup4 (5 Unknown)`() {
        val cards = AttackLineUps.Unknown.lineup4
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).isEmpty()
        }
    }

    @Test
    fun `Avoid needs backtracking - (1SB,2KQ,3NA,4NA,5 Unknown)`() {
        // Picking Kama's Quick second leaves only Arts cards, which would make a Mighty Chain
        val cards = listOf(
            AttackLineUps.Standard.scathach1WB,
            AttackLineUps.Standard.kama2Q,
            AttackLineUps.Standard.nero3RA,
            AttackLineUps.Standard.nero4RA,
            AttackLineUps.Unknown.scathach5Unknown,
        )
        for (braveChainEnum in braveChainEnums) {
            val picked = AvoidChainHandler.pick(
                cards = cards,
                braveChainEnum = braveChainEnum,
            )?.map { it.card } ?: emptyList()

            assertThat(picked, braveChainEnum.toString()).containsExactly(
                CommandCard.Face.A,
                CommandCard.Face.C,
                CommandCard.Face.D,
                CommandCard.Face.B,
                CommandCard.Face.E,
            )
        }
    }
}
