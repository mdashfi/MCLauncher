package com.example.mclauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mclauncher.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Launcher() } }
    }
}

private val tabs = listOf("Home", "Versions", "Accounts", "Settings", "Logs")

@Composable
fun Launcher(vm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route ?: "Home"
    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = current == t, icon = {}, label = { Text(t) },
                        onClick = { nav.navigate(t) { launchSingleTop = true } }
                    )
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "Home", modifier = Modifier.padding(pad)) {
            composable("Home") { HomeScreen(vm) }
            composable("Versions") { VersionsScreen(vm) }
            composable("Accounts") { AccountsScreen(vm) }
            composable("Settings") { SettingsScreen(vm) }
            composable("Logs") { LogsScreen(vm) }
        }
    }
}
