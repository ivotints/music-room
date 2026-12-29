package com.musicroom.android.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.musicroom.android.ui.auth.AuthViewModel
import com.musicroom.android.ui.auth.LoginScreen
import com.musicroom.android.ui.delegation.DelegationScreen
import com.musicroom.android.ui.devices.DevicesScreen
import com.musicroom.android.ui.home.HomeScreen
import com.musicroom.android.ui.friends.FriendsScreen
import com.musicroom.android.ui.profile.ProfileScreen
import com.musicroom.android.ui.player.PlayerScreen
import com.musicroom.android.ui.playlist.PlaylistScreen
import com.musicroom.android.ui.settings.SettingsScreen
import com.musicroom.android.ui.vote.TrackVoteScreen
import org.koin.androidx.compose.koinViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = koinViewModel()
    val state = authViewModel.state

    LaunchedEffect(state.isCheckingSession, state.isLoggedIn) {
        if (!state.isCheckingSession) {
            val destination = if (state.isLoggedIn) "home" else "login"
            navController.navigate(destination) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                viewModel = authViewModel,
                onSettings = { navController.navigate("settings") },
            )
        }
        composable("home") {
            HomeScreen(
                viewModel = authViewModel,
                onProfile = { navController.navigate("profile") },
                onFriends = { navController.navigate("friends") },
                onDevices = { navController.navigate("devices") },
                onPlayer = { navController.navigate("player") },
                onTrackVote = { navController.navigate("track-vote") },
                onPlaylist = { navController.navigate("playlist") },
                onDelegation = { navController.navigate("delegation") },
            )
        }
        composable("profile") {
            ProfileScreen(onBack = navController::popBackStack)
        }
        composable("friends") {
            FriendsScreen(onBack = navController::popBackStack)
        }
        composable("devices") {
            DevicesScreen(onBack = navController::popBackStack)
        }
        composable("player") {
            PlayerScreen(onBack = navController::popBackStack)
        }
        composable("track-vote") {
            TrackVoteScreen(onBack = navController::popBackStack)
        }
        composable("playlist") {
            PlaylistScreen(onBack = navController::popBackStack)
        }
        composable("delegation") {
            DelegationScreen(onBack = navController::popBackStack)
        }
        composable("settings") {
            SettingsScreen(onBack = navController::popBackStack)
        }
    }
}