package io.github.fate_grand_automata.ui.main

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.ui.FgaScreen
import io.github.fate_grand_automata.ui.LocalNavigateBack
import io.github.fate_grand_automata.ui.battle_config_item.BattleConfigDestination
import io.github.fate_grand_automata.ui.battle_config_item.BattleConfigScreen
import io.github.fate_grand_automata.ui.battle_config_item.BattleConfigScreenViewModel
import io.github.fate_grand_automata.ui.battle_config_list.BattleConfigListScreen
import io.github.fate_grand_automata.ui.battle_config_list.NoConfigOpen
import io.github.fate_grand_automata.ui.card_priority.CardPriorityScreen
import io.github.fate_grand_automata.ui.card_priority.CardPriorityViewModel
import io.github.fate_grand_automata.ui.fine_tune.FineTuneScreen
import io.github.fate_grand_automata.ui.help.HelpScreen
import io.github.fate_grand_automata.ui.onboarding.OnboardingScreen
import io.github.fate_grand_automata.ui.openLinkIntent
import io.github.fate_grand_automata.ui.pref_support.PreferredSupportScreen
import io.github.fate_grand_automata.ui.pref_support.PreferredSupportViewModel
import io.github.fate_grand_automata.ui.pref_support.SupportViewModel
import io.github.fate_grand_automata.ui.settings.SettingsScreen
import io.github.fate_grand_automata.ui.skill_maker.SkillMakerActivity
import io.github.fate_grand_automata.ui.spam.SpamScreen
import io.github.fate_grand_automata.ui.spam.SpamScreenViewModel
import io.github.fate_grand_automata.util.OpenDocTreePersistable

/** Whether the screen is wide enough for a navigation rail, like landscape phones and tablets. */
val isWideScreen: Boolean
    @Composable get() = LocalConfiguration.current.screenWidthDp >= 600

/**
 * How many panes fit side by side, by Material's window size classes. Screens shorter than 480dp,
 * like landscape phones, get one pane even when they are wide.
 */
@Composable
private fun paneScaffoldDirective(): PaneScaffoldDirective {
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = calculatePaneScaffoldDirective(windowAdaptiveInfo)
    val tallEnough = windowAdaptiveInfo.windowSizeClass
        .isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

    return if (tallEnough) {
        directive
    } else {
        directive.copy(maxHorizontalPartitions = 1, horizontalPartitionSpacerSize = 0.dp)
    }
}

@Composable
fun FgaApp(vm: MainScreenViewModel, supportVm: SupportViewModel) {
    val context = LocalContext.current
    val backStack = rememberNavBackStack(
        if (vm.prefs.isOnboardingRequired()) {
            Route.Onboarding
        } else {
            Route.Home
        },
    )

    val wide = isWideScreen
    val paneDirective = paneScaffoldDirective()
    val listBesideDetail = paneDirective.maxHorizontalPartitions > 1

    val currentTab = TopLevelDestination.of(backStack.lastOrNull() as? Route)
        // An open config beside the list shares the screen with it, so its tab stays selected
        ?: TopLevelDestination.BattleConfigs.takeIf {
            listBesideDetail &&
                backStack.lastOrNull() is Route.BattleConfigItem &&
                backStack.getOrNull(backStack.size - 2) == Route.BattleConfigList
        }

    // Home is always at the bottom of the back stack, so Back from another tab returns to it
    fun selectTab(tab: TopLevelDestination) {
        backStack.subList(1, backStack.size).clear()

        if (tab.route != Route.Home) {
            backStack.add(tab.route)
        }
    }

    val pickFolderForBattleConfigs = rememberLauncherForActivityResult(OpenDocTreePersistable()) {
        if (it != null) {
            vm.storageProvider.setRoot(it)
            selectTab(TopLevelDestination.BattleConfigs)
        }
    }

    val onSelectTab: (TopLevelDestination) -> Unit = { tab ->
        val canOpen = tab != TopLevelDestination.BattleConfigs ||
            vm.ensureRootDir(context) { pickFolderForBattleConfigs.launch(Uri.EMPTY) }

        if (canOpen) {
            selectTab(tab)
        }
    }

    /*
     * Screens opened from a tab can be popped, so their Heading gets a back arrow; the tabs and
     * Onboarding get none.
     */
    val navigateBack: (() -> Unit)? =
        if (backStack.size > 1 && currentTab == null) {
            { backStack.removeLastOrNull() }
        } else {
            null
        }

    FgaScreen {
        CompositionLocalProvider(
            LocalNavigateBack provides navigateBack,
        ) {
            // NavDisplay keeps one place in the tree, so showing the bar doesn't reset the screens
            Row {
                if (wide && currentTab != null) {
                    MainNavigationRail(
                        selected = currentTab,
                        onSelect = onSelectTab,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f),
                ) {
                    FgaNavDisplay(
                        backStack = backStack,
                        paneDirective = paneDirective,
                        vm = vm,
                        supportVm = supportVm,
                        modifier = Modifier
                            .weight(1f),
                    )

                    if (!wide && currentTab != null) {
                        MainNavigationBar(selected = currentTab, onSelect = onSelectTab)
                    }
                }
            }
        }
    }
}

@Composable
private fun FgaNavDisplay(
    backStack: NavBackStack<NavKey>,
    paneDirective: PaneScaffoldDirective,
    vm: MainScreenViewModel,
    supportVm: SupportViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Returns no scene when only one pane fits, so smaller screens show one entry at a time
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(
        // Back closes the open config; the default would leave the list too, since both panes stay
        backNavigationBehavior = BackNavigationBehavior.PopLatest,
        directive = paneDirective,
    )
    val listBesideDetail = paneDirective.maxHorizontalPartitions > 1

    NavDisplay(
        modifier = modifier,
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        sceneStrategies = listOf(listDetailStrategy),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = {
            // slide in from right
            slideInHorizontally(initialOffsetX = { it }) togetherWith
                slideOutHorizontally(targetOffsetX = { -it })
        },
        popTransitionSpec = {
            // slide out to right
            slideInHorizontally(initialOffsetX = { -it }) togetherWith
                slideOutHorizontally(targetOffsetX = { it })
        },
        predictivePopTransitionSpec = {
            // slide out to right
            slideInHorizontally(initialOffsetX = { -it }) togetherWith
                slideOutHorizontally(targetOffsetX = { it })
        },
        entryProvider = entryProvider {
            entry<Route.Home> {
                MainScreen(
                    vm = vm,
                    navigate = {
                        when (it) {
                            MainScreenDestinations.AccessibilitySettings -> {
                                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                context.startActivity(intent)
                            }

                            MainScreenDestinations.OverlaySettings -> {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    "package:${context.packageName}".toUri(),
                                )

                                context.startActivity(intent)
                            }

                            MainScreenDestinations.Releases -> {
                                context.openLinkIntent(R.string.link_releases)
                            }

                            is MainScreenDestinations.WikiPage -> {
                                context.openLinkIntent(context.getString(R.string.link_wiki) + it.page)
                            }
                        }
                    },
                )
            }
            entry<Route.Onboarding> {
                OnboardingScreen(
                    vm = hiltViewModel(),
                    navigateToHome = {
                        // disables going back to onboarding from home screen
                        backStack.clear()
                        backStack.add(Route.Home)
                    },
                )
            }
            entry<Route.BattleConfigList>(
                metadata = tabTransitions + ListDetailSceneStrategy.listPane(detailPlaceholder = { NoConfigOpen() }),
            ) {
                BattleConfigListScreen(
                    vm = hiltViewModel(),
                    openConfig = (backStack.lastOrNull() as? Route.BattleConfigItem)?.id,
                    navigate = { backStack.openBattleConfig(it) },
                    closeConfig = { backStack.closeBattleConfig() },
                )
            }
            entry<Route.Settings>(metadata = tabTransitions) {
                SettingsScreen(
                    vm = hiltViewModel(),
                    navigateToFineTune = { backStack.add(Route.FineTune) },
                )
            }
            entry<Route.Help>(metadata = tabTransitions) {
                HelpScreen()
            }
            entry<Route.FineTune> {
                FineTuneScreen(
                    vm = hiltViewModel(),
                )
            }
            entry<Route.BattleConfigItem>(
                /* Beside the list, the scene takes its transitions from the config, so switching tabs
                 * fades like it does from the list alone. On its own, the config slides in like other
                 * screens. */
                metadata = ListDetailSceneStrategy.detailPane() + if (listBesideDetail) tabTransitions else emptyMap(),
            ) { key ->
                val id = key.id

                BattleConfigScreen(
                    vm = hiltViewModel<BattleConfigScreenViewModel, BattleConfigScreenViewModel.Factory>(
                        creationCallback = { it.create(id) },
                    ),
                    navigate = {
                        when (it) {
                            BattleConfigDestination.Back -> backStack.removeLastOrNull()

                            BattleConfigDestination.CardPriority ->
                                backStack.add(Route.CardPriority(id))

                            is BattleConfigDestination.Other -> backStack.openBattleConfig(it.id)

                            BattleConfigDestination.PreferredSupport ->
                                backStack.add(Route.PreferredSupport(id))

                            BattleConfigDestination.SkillMaker -> {
                                val intent = Intent(context, SkillMakerActivity::class.java).apply {
                                    putExtra(Route.BattleConfig.ID_ARG, id)
                                }

                                context.startActivity(intent)
                            }

                            BattleConfigDestination.Spam -> backStack.add(Route.Spam(id))
                        }
                    },
                )
            }
            entry<Route.CardPriority> { key ->
                CardPriorityScreen(
                    vm = hiltViewModel<CardPriorityViewModel, CardPriorityViewModel.Factory>(
                        creationCallback = { it.create(key.id) },
                    ),
                )
            }
            entry<Route.PreferredSupport> { key ->
                PreferredSupportScreen(
                    vm = hiltViewModel<PreferredSupportViewModel, PreferredSupportViewModel.Factory>(
                        creationCallback = { it.create(key.id) },
                    ),
                    supportVm = supportVm,
                )
            }
            entry<Route.Spam> { key ->
                SpamScreen(
                    vm = hiltViewModel<SpamScreenViewModel, SpamScreenViewModel.Factory>(
                        creationCallback = { it.create(key.id) },
                    ),
                )
            }
        },
    )
}

/**
 * Opens a config above the list, in place of the config open before and any of its child screens
 * (Card Priority, etc.). On large screens the list stays visible beside it.
 */
private fun NavBackStack<NavKey>.openBattleConfig(id: String) {
    closeBattleConfig()
    add(Route.BattleConfigItem(id))
}

/** Removes everything above the list, such as the config open beside it on large screens. */
private fun NavBackStack<NavKey>.closeBattleConfig() {
    val listIndex = indexOfLast { it is Route.BattleConfigList }
    check(listIndex >= 0) { "Route.BattleConfigList not found on the back stack" }
    subList(listIndex + 1, size).clear()
}

/** Switching tabs fades instead of sliding like opening a screen does. */
private val tabTransitions =
    NavDisplay.transitionSpec { fadeIn() togetherWith fadeOut() } +
        NavDisplay.popTransitionSpec { fadeIn() togetherWith fadeOut() } +
        NavDisplay.predictivePopTransitionSpec { fadeIn() togetherWith fadeOut() }
