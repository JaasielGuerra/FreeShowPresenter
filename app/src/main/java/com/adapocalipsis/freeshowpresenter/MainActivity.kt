package com.adapocalipsis.freeshowpresenter

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.adapocalipsis.freeshowpresenter.screens.MainScreen
import com.adapocalipsis.freeshowpresenter.screens.SettingsScreen
import com.adapocalipsis.freeshowpresenter.ui.theme.FreeShowPresenterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("freeshow_prefs", Context.MODE_PRIVATE)
        val savedIp = prefs.getString("server_ip", "") ?: ""

        setContent {
            FreeShowPresenterTheme {
                var serverIp by remember { mutableStateOf(savedIp) }
                val navController = rememberNavController()
                val startDestination = if (serverIp.isBlank()) "settings" else "main"

                NavHost(navController = navController, startDestination = startDestination) {
                    composable("main") {
                        MainScreen(
                            serverIp = serverIp,
                            onSettingsClick = { navController.navigate("settings") }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            currentIp = serverIp,
                            onSaveClick = { newIp ->
                                prefs.edit().putString("server_ip", newIp).apply()
                                serverIp = newIp
                                navController.navigate("main") {
                                    popUpTo("main") { inclusive = true }
                                }
                            },
                            onBackClick = {
                                if (serverIp.isNotBlank()) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
