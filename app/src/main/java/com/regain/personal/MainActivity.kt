package com.regain.personal

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.regain.personal.ui.BlockersScreen
import com.regain.personal.ui.FocusScreen
import com.regain.personal.ui.HomeScreen
import com.regain.personal.ui.InsightsScreen
import com.regain.personal.ui.RegainColors
import com.regain.personal.ui.RegainTheme
import com.regain.personal.ui.RegainViewModel

class MainActivity : ComponentActivity() {

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            RegainTheme {
                val vm: RegainViewModel = viewModel()
                val state by vm.ui.collectAsState()
                val timer by vm.timerState.collectAsState()
                var tab by remember { mutableIntStateOf(0) }

                Scaffold(
                    containerColor = RegainColors.Bg,
                    bottomBar = {
                        NavigationBar(containerColor = RegainColors.Surface) {
                            val items = listOf(
                                Triple("Home", Icons.Default.Home, 0),
                                Triple("Focus", Icons.Default.Timer, 1),
                                Triple("Blockers", Icons.Default.Shield, 2),
                                Triple("Insights", Icons.Default.BarChart, 3)
                            )
                            items.forEach { (label, icon, idx) ->
                                NavigationBarItem(
                                    selected = tab == idx,
                                    onClick = { tab = idx },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RegainColors.Bg,
                                        selectedTextColor = RegainColors.Mint,
                                        indicatorColor = RegainColors.Mint,
                                        unselectedIconColor = RegainColors.TextSecondary,
                                        unselectedTextColor = RegainColors.TextSecondary
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (tab) {
                            0 -> HomeScreen(state, vm)
                            1 -> FocusScreen(state, timer, vm)
                            2 -> BlockersScreen(state, vm)
                            3 -> InsightsScreen(state, vm)
                        }
                    }
                }
            }
        }
    }
}
