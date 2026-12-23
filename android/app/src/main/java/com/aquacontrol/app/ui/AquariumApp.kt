package com.aquacontrol.app.ui

import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.saveable.rememberSaveable
import com.aquacontrol.app.ui.screens.HistoryPeriod
import com.aquacontrol.app.R

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aquacontrol.app.ui.components.StatusPill
import com.aquacontrol.app.ui.screens.ChartsScreen
import com.aquacontrol.app.ui.screens.ControlScreen
import com.aquacontrol.app.ui.screens.DashboardScreen
import com.aquacontrol.app.ui.screens.ScenariosScreen

private enum class Tab(val label: String, val icon: ImageVector) {
    Dashboard("Дашборд", Icons.Default.Dashboard),
    Charts("Графики", Icons.Default.ShowChart),
    Control("Управление", Icons.Default.Tune),
    Scenarios("Сценарии", Icons.Default.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AquariumApp(vm: AquariumViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    var period by rememberSaveable { mutableStateOf(HistoryPeriod.HOUR) }
    var tab by rememberSaveable { mutableStateOf(Tab.Dashboard) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            vm.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("${stringResource(R.string.app_name)} · ${state.deviceId}")
                    }
                },
                actions = {
                    StatusPill(online = state.online, connected = state.connected)
                    Spacer(Modifier.width(12.dp))
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.Dashboard -> DashboardScreen(state, vm::refreshAll)
                Tab.Charts -> ChartsScreen(state, period) { period = it }
                Tab.Control -> ControlScreen(state, vm)
                Tab.Scenarios -> ScenariosScreen(state, vm)
            }
        }
    }
}
