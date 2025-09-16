package com.example.translatier.navigation

sealed class Screen(val route: String) {
    object Home: Screen("Translate")
    object Settings: Screen("Settings")
    object History: Screen("History")
}