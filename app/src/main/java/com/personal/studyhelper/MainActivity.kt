package com.personal.studyhelper

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.personal.studyhelper.ui.screens.BlockerScreen
import com.personal.studyhelper.ui.screens.FocusScreen
import com.personal.studyhelper.ui.screens.HomeScreen
import com.personal.studyhelper.ui.screens.StudyGoalsScreen
import com.personal.studyhelper.ui.theme.StudyHelperTheme

private enum class StudyTab(val route: String, val label: String, val icon: ImageVector) {
    Stats("stats", "Stats", Icons.Rounded.BarChart),
    Study("study", "Study", Icons.Rounded.School),
    Blocker("blocker", "Blocker", Icons.Rounded.Block),
    Focus("focus", "Focus", Icons.Rounded.Timer)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StudyHelperTheme {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val notifLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { }
                    LaunchedEffect(Unit) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            StudyTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = StudyTab.Stats.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(StudyTab.Stats.route) { HomeScreen() }
                        composable(StudyTab.Study.route) { StudyGoalsScreen() }
                        composable(StudyTab.Blocker.route) { BlockerScreen() }
                        composable(StudyTab.Focus.route) { FocusScreen() }
                    }
                }
            }
        }
    }
}
