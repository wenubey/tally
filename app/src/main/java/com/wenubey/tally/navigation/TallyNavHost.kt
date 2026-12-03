package com.wenubey.tally.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.wenubey.tally.feature.games.GamesRoute
import com.wenubey.tally.feature.newgame.NewGameRoute
import com.wenubey.tally.feature.play.PlayRoute
import com.wenubey.tally.feature.settings.SettingsRoute
import kotlinx.serialization.Serializable

@Serializable data object Games
@Serializable data object NewGame
@Serializable data class Play(val gameId: Long)
@Serializable data object SettingsDestination

private const val DURATION = 300

@Composable
fun TallyNavHost(
    versionName: String,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = Games,
        // Shared-axis style: forward slides in from the end, back slides out to the end.
        enterTransition = { slideIntoContainer(SlideDirection.Start, tween(DURATION)) { it / 4 } + fadeIn(tween(DURATION)) },
        exitTransition = { slideOutOfContainer(SlideDirection.Start, tween(DURATION)) { it / 4 } + fadeOut(tween(DURATION / 2)) },
        popEnterTransition = { slideIntoContainer(SlideDirection.End, tween(DURATION)) { it / 4 } + fadeIn(tween(DURATION)) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End, tween(DURATION)) { it / 4 } + fadeOut(tween(DURATION / 2)) },
    ) {
        composable<Games> {
            GamesRoute(
                onNewGame = { navController.navigate(NewGame) },
                onOpenGame = { id -> navController.navigate(Play(id)) },
                onOpenSettings = { navController.navigate(SettingsDestination) },
            )
        }
        composable<NewGame> {
            NewGameRoute(
                onClose = { navController.popBackStack() },
                // Replace the setup screen with the game so Back returns to the list.
                onCreated = { id ->
                    navController.navigate(Play(id)) { popUpTo<NewGame> { inclusive = true } }
                },
            )
        }
        composable<Play> { entry ->
            val route = entry.toRoute<Play>()
            PlayRoute(
                gameId = route.gameId,
                onBack = { navController.popBackStack() },
                onOpenGame = { id ->
                    navController.navigate(Play(id)) { popUpTo<Play> { inclusive = true } }
                },
            )
        }
        composable<SettingsDestination> {
            SettingsRoute(versionName = versionName, onBack = { navController.popBackStack() })
        }
    }
}
