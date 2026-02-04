package com.steamforvietnam.f1shcameratxandroiddemo

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamMode
import com.steamforvietnam.f1shcameratxandroiddemo.ui.screens.ManualModeScreen
import com.steamforvietnam.f1shcameratxandroiddemo.ui.screens.ModeSelectionScreen
import com.steamforvietnam.f1shcameratxandroiddemo.ui.screens.RemoteModeScreen
import com.steamforvietnam.f1shcameratxandroiddemo.ui.theme.F1shCameraTXAndroidDemoTheme
import com.steamforvietnam.f1shcameratxandroiddemo.viewmodel.CameraViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: CameraViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            F1shCameraTXAndroidDemoTheme {
                val currentMode by viewModel.currentMode.collectAsStateWithLifecycle()
                val streamState by viewModel.streamState.collectAsStateWithLifecycle()
                val streamStats by viewModel.streamStats.collectAsStateWithLifecycle()
                val currentConfig by viewModel.currentConfig.collectAsStateWithLifecycle()
                val availableCameras by viewModel.availableCameras.collectAsStateWithLifecycle()
                val isServerRunning by viewModel.isServerRunning.collectAsStateWithLifecycle()
                val serverPort by viewModel.serverPort.collectAsStateWithLifecycle()

                var showModeSelection by remember { mutableStateOf(true) }

                // Request permissions
                val permissionsState = rememberMultiplePermissionsState(
                    permissions = listOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.INTERNET,
                        Manifest.permission.ACCESS_NETWORK_STATE
                    )
                )

                LaunchedEffect(Unit) {
                    if (!permissionsState.allPermissionsGranted) {
                        permissionsState.launchMultiplePermissionRequest()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        if (!showModeSelection) {
                            TopAppBar(
                                title = {
                                    Text(
                                        when (currentMode) {
                                            StreamMode.MANUAL -> "Manual Mode"
                                            StreamMode.REMOTE -> "Remote Mode"
                                        }
                                    )
                                },
                                navigationIcon = {
                                    IconButton(onClick = {
                                        showModeSelection = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back"
                                        )
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    if (!permissionsState.allPermissionsGranted) {
                        PermissionRequiredScreen(
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        when {
                            showModeSelection -> {
                                ModeSelectionScreen(
                                    onModeSelected = { mode ->
                                        viewModel.setMode(mode)
                                        showModeSelection = false
                                    },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                            currentMode == StreamMode.MANUAL -> {
                                ManualModeScreen(
                                    streamState = streamState,
                                    config = currentConfig,
                                    availableCameras = availableCameras,
                                    onConfigChange = { viewModel.updateConfig(it) },
                                    onStartStream = { viewModel.startStreaming() },
                                    onStopStream = { viewModel.stopStreaming() },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                            currentMode == StreamMode.REMOTE -> {
                                RemoteModeScreen(
                                    isServerRunning = isServerRunning,
                                    serverPort = serverPort,
                                    streamStats = streamStats,
                                    onStartServer = { viewModel.startGrpcServer() },
                                    onStopServer = { viewModel.stopGrpcServer() },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionRequiredScreen(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Text(
            text = "Camera and Network permissions are required for this app to function.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(16.dp)
        )
    }
}
