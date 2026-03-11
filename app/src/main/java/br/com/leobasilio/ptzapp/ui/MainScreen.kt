package br.com.leobasilio.ptzapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.leobasilio.ptzapp.MainViewModel
import br.com.leobasilio.ptzapp.R
import br.com.leobasilio.ptzapp.ui.theme.ContentBg
import br.com.leobasilio.ptzapp.ui.theme.ToolbarBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val cameras by viewModel.cameras.collectAsState()
    val selectedCamera by viewModel.selectedCamera.collectAsState()
    val rtspUrl by viewModel.rtspUrl.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize()) {

        // Left camera sidebar
        CameraSidebar(
            cameras = cameras,
            selectedCamera = selectedCamera,
            onSelectCamera = viewModel::selectCamera,
            onAddCamera = { showAddDialog = true },
            modifier = Modifier
                .width(140.dp)
                .fillMaxHeight(),
        )

        // Main content area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(ContentBg),
        ) {
            // Top toolbar — actions to be defined in a future iteration
            TopAppBar(
                title = {},
                actions = {
                    // TODO: replace placeholders with real tools
                    IconButton(onClick = { /* TODO */ }) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                    IconButton(onClick = { /* TODO */ }) {
                        Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.cd_info))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ToolbarBg,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )

            // Live RTSP feed — drag to pan/tilt, pinch to zoom
            RtspPlayerView(
                rtspUrl = rtspUrl,
                onPtzCommand = viewModel::onPtzCommand,
                onGestureEnd = viewModel::onPtzStop,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }

    if (showAddDialog) {
        AddCameraDialog(
            onAdd = { label, ip ->
                viewModel.addCamera(label, ip)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }
}
