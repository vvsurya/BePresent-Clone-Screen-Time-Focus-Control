package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.lifecycleScope
import com.example.data.database.AppDatabase
import com.example.data.repository.BePresentRepository
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core data structures
        val database = AppDatabase.getDatabase(applicationContext, lifecycleScope)
        val dao = database.bePresentDao()
        val repository = BePresentRepository(dao)
        val viewModelFactory = ViewModelFactory(repository)

        setContent {
            val viewModel: MainViewModel by viewModels { viewModelFactory }
            val currentTheme by viewModel.currentTheme.collectAsState()

            MyApplicationTheme(themeStyle = currentTheme) {
                var currentTab by remember { mutableStateOf(0) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.testTag("bottom_nav_bar")
                        ) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                                label = { Text("Dashboard") },
                                modifier = Modifier.testTag("nav_tab_dashboard")
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                icon = { Icon(Icons.Default.Notifications, contentDescription = "Focus") },
                                label = { Text("Focus") },
                                modifier = Modifier.testTag("nav_tab_focus")
                            )
                            NavigationBarItem(
                                selected = currentTab == 2,
                                onClick = { currentTab = 2 },
                                icon = { Icon(Icons.Default.Lock, contentDescription = "Limits") },
                                label = { Text("Limits") },
                                modifier = Modifier.testTag("nav_tab_limits")
                            )
                            NavigationBarItem(
                                selected = currentTab == 3,
                                onClick = { currentTab = 3 },
                                icon = { Icon(Icons.Default.Star, contentDescription = "Rewards") },
                                label = { Text("Rewards") },
                                modifier = Modifier.testTag("nav_tab_rewards")
                            )
                            NavigationBarItem(
                                selected = currentTab == 4,
                                onClick = { currentTab = 4 },
                                icon = { Icon(Icons.Default.Info, contentDescription = "Insights") },
                                label = { Text("Insights") },
                                modifier = Modifier.testTag("nav_tab_insights")
                            )
                        }
                    }
                ) { innerPadding ->
                    when (currentTab) {
                        0 -> DashboardScreen(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
                        1 -> FocusScreen(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
                        2 -> LimitsScreen(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
                        3 -> RewardsScreen(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
                        4 -> HistoryScreen(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
                    }
                }
            }
        }
    }
}
