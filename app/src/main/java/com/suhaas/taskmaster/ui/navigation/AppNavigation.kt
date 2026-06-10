package com.suhaas.taskmaster.ui.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.suhaas.taskmaster.ui.screens.InboxScreen
import kotlinx.coroutines.launch
import com.suhaas.taskmaster.ui.screens.TodayScreen
import com.suhaas.taskmaster.ui.screens.UpcomingScreen

object Routes {
    const val INBOX = "inbox"
    const val TODAY = "today"
    const val UPCOMING = "upcoming"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(24.dp))
                NavigationDrawerItem(
                    label = { Text("Inbox") },
                    selected = true,
                    onClick = {
                        navController.navigate(Routes.INBOX)
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Today") },
                    selected = false,
                    onClick = {
                        navController.navigate(Routes.TODAY)
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Upcoming") },
                    selected = false,
                    onClick = {
                        navController.navigate(Routes.UPCOMING)
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.INBOX
        ) {
            composable(Routes.INBOX) {
                InboxScreen(
                    onMenuClick = { scope.launch { drawerState.open() } }
                )
            }
            composable(Routes.TODAY) {
                TodayScreen(
                    onMenuClick = { scope.launch { drawerState.open() } }
                )
            }
            composable(Routes.UPCOMING) {
                UpcomingScreen(
                    onMenuClick = { scope.launch { drawerState.open() } }
                )
            }
        }
    }
}