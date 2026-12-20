package com.openscaleapp.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.openscaleapp.R
import com.openscaleapp.ui.dashboard.DashboardScreen
import com.openscaleapp.ui.history.HistoryScreen
import com.openscaleapp.ui.history.RecordDetailScreen
import com.openscaleapp.ui.settings.SettingsScreen
import com.openscaleapp.ui.theme.OpenScaleMotion

private data class TopLevelDestination(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = DashboardRoute,
        labelRes = R.string.nav_weigh_in,
        selectedIcon = Icons.Rounded.MonitorWeight,
        unselectedIcon = Icons.Outlined.MonitorWeight
    ),
    TopLevelDestination(
        route = HistoryRoute,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History
    ),
    TopLevelDestination(
        route = SettingsRoute,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person
    )
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun OpenScaleAppRoot(
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val haptic = LocalHapticFeedback.current

    val showBottomBar = currentDestination == null ||
        currentDestination.hasRoute<DashboardRoute>() ||
        currentDestination.hasRoute<HistoryRoute>() ||
        currentDestination.hasRoute<SettingsRoute>()

    val combinedInsets = WindowInsets.statusBars
        .union(WindowInsets.navigationBars)
        .union(WindowInsets.displayCutout)

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentWindowInsets = combinedInsets,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = slideInVertically(OpenScaleMotion.spatialSpring()) { it } + fadeIn(OpenScaleMotion.effectsSpring()),
                    exit = slideOutVertically(OpenScaleMotion.spatialSpring()) { it } + fadeOut(OpenScaleMotion.effectsSpring())
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        topLevelDestinations.forEach { destination ->
                            val isSelected = when (destination.route) {
                                is DashboardRoute -> currentDestination?.hasRoute<DashboardRoute>() == true
                                is HistoryRoute -> currentDestination?.hasRoute<HistoryRoute>() == true
                                is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = DashboardRoute,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                enterTransition = { fadeIn(OpenScaleMotion.effectsSpring()) },
                exitTransition = { fadeOut(OpenScaleMotion.effectsSpring()) }
            ) {
                composable<DashboardRoute> {
                    DashboardScreen()
                }
                composable<HistoryRoute> {
                    HistoryScreen(
                        onRecordClick = { recordId ->
                            navController.navigate(RecordDetailRoute(recordId))
                        },
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedContentScope = this@composable
                    )
                }
                composable<RecordDetailRoute> { entry ->
                    val route = entry.toRoute<RecordDetailRoute>()
                    RecordDetailScreen(
                        recordId = route.recordId,
                        onBack = { navController.popBackStack() },
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedContentScope = this@composable
                    )
                }
                composable<SettingsRoute> {
                    SettingsScreen()
                }
            }
        }
    }
}
