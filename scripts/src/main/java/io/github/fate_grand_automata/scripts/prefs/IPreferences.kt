package io.github.fate_grand_automata.scripts.prefs

import io.github.fate_grand_automata.scripts.enums.GameServer
import io.github.fate_grand_automata.scripts.enums.ScriptModeEnum
import io.github.lib_automata.Location
import io.github.lib_automata.PlatformPrefs
import io.github.lib_automata.Region
import kotlin.time.Duration

interface IPreferences {
    var scriptMode: ScriptModeEnum
    var gameServer: GameServer
    val battleConfigs: List<IBattleConfig>
    var showGameServers: List<GameServer>
    var selectedServerConfigPref: IPerServerConfigPrefs
    var selectedBattleConfig: IBattleConfig
    val storySkip: Boolean
    val withdrawEnabled: Boolean
    val stopOnCEGet: Boolean
    val stopOnFirstClearRewards: Boolean

    val useRootForScreenshots: Boolean
    val useShizuku: Boolean
    val recordScreen: Boolean
    val skillDelay: Duration
    val screenshotDrops: Boolean
    val screenshotDropsUnmodified: Boolean
    val screenshotBond: Boolean
    var hidePlayButton: Boolean
    val hideSQInAPResources: Boolean

    var maxGoldEmberStackSize: Int
    var maxGoldEmberTotalCount: Int
    var stopAfterThisRun: Boolean
    val skipServantFaceCardCheck: Boolean
    val treatSupportLikeOwnServant: Boolean

    var shouldLimitFP: Boolean
    var limitFP: Int
    var receiveEmbersWhenGiftBoxFull: Boolean

    val stageCounterSimilarity: Double
    val stageCounterNew: Boolean
    val waitBeforeTurn: Duration
    val waitBeforeCards: Duration
    val waitAfterOrderChange: Duration
    val servantDetailsWait: Duration

    val npCardDetectionSimilarity: Double
    val npCardTypeSimilarity: Double

    val support: ISupportPreferencesCommon
    val platformPrefs: PlatformPrefs
    val gestures: IGesturesPreferences

    var ceBombTargetRarity: Int

    val servant: IServantEnhancementPreferences

    fun getPerServerConfigPref(server: GameServer): IPerServerConfigPrefs

    fun addPerServerConfigPref(server: GameServer): IPerServerConfigPrefs

    fun forBattleConfig(id: String): IBattleConfig
    fun addBattleConfig(id: String): IBattleConfig
    fun removeBattleConfig(id: String)
    fun isOnboardingRequired(): Boolean
    fun completedOnboarding()

    val playButtonLocation: Location

    val playButtonRegion: Region

    val ignorePlayButtonDetectionWarning: Boolean

    fun updateCompletedRuns(runs: Int)
    fun resetCompletedRuns()
}

val IPreferences.wantsMediaProjectionToken get() = !useRootForScreenshots && !useShizuku
