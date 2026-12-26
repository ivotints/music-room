package com.musicroom.android.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.musicroom.android.ui.settings.SettingsScreen

@Composable
fun AppNavigation() {
    NavHost(rememberNavController(), startDestination = "settings") {
        composable("settings") { SettingsScreen() }
    }
}