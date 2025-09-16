package com.example.translatier

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.translatier.navigation.Screen
import com.example.translatier.screens.HomeScreen
import com.example.translatier.screens.SettingScreen
import com.example.translatier.ui.theme.TranslatierTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()))
        setContent {
            TranslatierTheme(
                darkTheme = false
            ) {
                val navControler = rememberNavController()
                NavHost(navController = navControler, startDestination = Screen.Home.route){
                    composable(
                        Screen.Home.route,
                        enterTransition = { fadeIn(tween(10)) },
                        exitTransition = { fadeOut(tween(10)) }
                    ){
                        HomeScreen(navControler)
                    }
                    composable(
                        Screen.Settings.route,
                        enterTransition = { fadeIn(tween(10)) },
                        exitTransition = { fadeOut(tween(10)) }
                    ){
                        SettingScreen(navControler)
                    }
                    composable(
                        Screen.History.route,
                        enterTransition = { fadeIn(tween(10)) },
                        exitTransition = { fadeOut(tween(10)) }
                    ) {
                        Text("history")
                    }
                }
            }
        }
    }
}

