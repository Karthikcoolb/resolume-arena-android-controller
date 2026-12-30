package com.resolume.controller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.resolume.controller.data.model.ConnectionState
import com.resolume.controller.ui.ResolumeViewModel
import com.resolume.controller.ui.screens.ClipGridScreen
import com.resolume.controller.ui.screens.ConnectionScreen
import com.resolume.controller.ui.screens.FadersScreen
import com.resolume.controller.ui.screens.SettingsScreen
import com.resolume.controller.ui.theme.ResolumeControllerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ResolumeViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            ResolumeControllerTheme(accentTheme = uiState.settings.accentTheme) {
                ResolumeControllerApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResolumeControllerApp(
    viewModel: ResolumeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(2) }
    var appliedStartupTab by rememberSaveable { mutableIntStateOf(0) }
    val view = LocalView.current

    if (uiState.settingsLoaded && appliedStartupTab == 0) {
        selectedTab = uiState.settings.startupTab.index
        appliedStartupTab = 1
    }

    DisposableEffect(uiState.settings.keepScreenOn) {
        view.keepScreenOn = uiState.settings.keepScreenOn
        onDispose {
            view.keepScreenOn = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val titleText = if (uiState.connectionState == ConnectionState.CONNECTED) {
                        uiState.composition.name
                    } else {
                        "Resolume Controller"
                    }
                    Text(
                        text = titleText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    ConnectionStatusBadge(
                        state = uiState.connectionState,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.GridView, contentDescription = "Clips") },
                    label = { Text("Clips") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Faders") },
                    label = { Text("Faders") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Router, contentDescription = "Hosts") },
                    label = { Text("Hosts") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> ClipGridScreen(
                    uiState = uiState,
                    onTriggerClip = viewModel::triggerClip,
                    onTriggerColumn = viewModel::triggerColumn,
                    onClearLayer = viewModel::clearLayer,
                    onToggleBypass = viewModel::toggleLayerBypass,
                    onToggleSolo = viewModel::toggleLayerSolo,
                    onMasterOpacityChange = viewModel::setMasterOpacity,
                    onDisconnectAll = viewModel::disconnectAll,
                    onRefresh = viewModel::refreshComposition,
                    onToggleThumbnails = viewModel::toggleThumbnails,
                    onOpenConnections = { selectedTab = 2 }
                )
                1 -> FadersScreen(
                    uiState = uiState,
                    onMasterOpacityChange = viewModel::setMasterOpacity,
                    onCrossfaderChange = viewModel::setCrossfader,
                    onLayerOpacityChange = viewModel::setLayerOpacity,
                    onToggleBypass = viewModel::toggleLayerBypass,
                    onToggleSolo = viewModel::toggleLayerSolo,
                    onClearLayer = viewModel::clearLayer,
                    onDisconnectAll = viewModel::disconnectAll
                )
                2 -> ConnectionScreen(
                    uiState = uiState,
                    onSelectProfile = viewModel::selectProfile,
                    onSaveProfile = viewModel::saveProfile,
                    onDeleteProfile = viewModel::deleteProfile,
                    onConnect = { viewModel.connect() },
                    onDisconnect = viewModel::disconnect
                )
                else -> SettingsScreen(
                    settings = uiState.settings,
                    onUpdateSettings = viewModel::updateSettings
                )
            }
        }
    }
}

@Composable
private fun ConnectionStatusBadge(
    state: ConnectionState,
    modifier: Modifier = Modifier
) {
    val (dotColor, label) = when (state) {
        ConnectionState.CONNECTED -> Color(0xFF00E5A3) to "Live"
        ConnectionState.CONNECTING -> Color(0xFFFFAB2E) to "Connecting"
        ConnectionState.ERROR -> Color(0xFFFF5252) to "Error"
        ConnectionState.DISCONNECTED -> Color(0xFF8892A0) to "Offline"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = dotColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}
