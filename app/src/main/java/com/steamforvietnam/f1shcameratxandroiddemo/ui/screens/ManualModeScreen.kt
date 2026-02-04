package com.steamforvietnam.f1shcameratxandroiddemo.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig
import com.steamforvietnam.f1shcameratxandroiddemo.data.Resolution
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamState

@Composable
fun ManualModeScreen(
    streamState: StreamState,
    config: CameraConfig,
    availableCameras: List<Pair<String, String>>,
    onConfigChange: (CameraConfig) -> Unit,
    onStartStream: () -> Unit,
    onStopStream: () -> Unit,
    modifier: Modifier = Modifier
) {
    var host by remember(config) { mutableStateOf(config.host) }
    var port by remember(config) { mutableStateOf(config.port.toString()) }
    var selectedCameraIndex by remember(config, availableCameras) {
        val index = availableCameras.indexOfFirst { it.second == config.cameraId }
        mutableStateOf(if (index >= 0) index else 0)
    }
    var selectedResolutionIndex by remember(config) {
        val index = CameraConfig.COMMON_RESOLUTIONS.indexOfFirst {
            it.width == config.width && it.height == config.height
        }
        mutableStateOf(if (index >= 0) index else 2) // Default to Full HD
    }
    var selectedFramerateIndex by remember(config) {
        val index = CameraConfig.COMMON_FRAMERATES.indexOf(config.framerate)
        mutableStateOf(if (index >= 0) index else 2) // Default to 30 fps
    }

    var showCameraMenu by remember { mutableStateOf(false) }
    var showResolutionMenu by remember { mutableStateOf(false) }
    var showFramerateMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Manual Mode",
            style = MaterialTheme.typography.headlineMedium
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Network Configuration",
                    style = MaterialTheme.typography.titleMedium
                )

                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("RX IP Address") },
                    placeholder = { Text("192.168.1.100") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = streamState != StreamState.STREAMING
                )

                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it },
                    label = { Text("Port") },
                    placeholder = { Text("5600") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = streamState != StreamState.STREAMING
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Camera Configuration",
                    style = MaterialTheme.typography.titleMedium
                )

                // Camera selection
                Box {
                    OutlinedButton(
                        onClick = { showCameraMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = streamState != StreamState.STREAMING && availableCameras.isNotEmpty()
                    ) {
                        Text(
                            if (availableCameras.isNotEmpty() && selectedCameraIndex < availableCameras.size) {
                                availableCameras[selectedCameraIndex].first
                            } else {
                                "Select Camera"
                            }
                        )
                    }

                    DropdownMenu(
                        expanded = showCameraMenu,
                        onDismissRequest = { showCameraMenu = false }
                    ) {
                        availableCameras.forEachIndexed { index, (name, _) ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    selectedCameraIndex = index
                                    showCameraMenu = false
                                }
                            )
                        }
                    }
                }

                // Resolution selection
                Box {
                    OutlinedButton(
                        onClick = { showResolutionMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = streamState != StreamState.STREAMING
                    ) {
                        val resolution = CameraConfig.COMMON_RESOLUTIONS[selectedResolutionIndex]
                        Text("${resolution.width}x${resolution.height} (${resolution.name})")
                    }

                    DropdownMenu(
                        expanded = showResolutionMenu,
                        onDismissRequest = { showResolutionMenu = false }
                    ) {
                        CameraConfig.COMMON_RESOLUTIONS.forEachIndexed { index, resolution ->
                            DropdownMenuItem(
                                text = { Text("${resolution.width}x${resolution.height} (${resolution.name})") },
                                onClick = {
                                    selectedResolutionIndex = index
                                    showResolutionMenu = false
                                }
                            )
                        }
                    }
                }

                // Framerate selection
                Box {
                    OutlinedButton(
                        onClick = { showFramerateMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = streamState != StreamState.STREAMING
                    ) {
                        Text("${CameraConfig.COMMON_FRAMERATES[selectedFramerateIndex]} fps")
                    }

                    DropdownMenu(
                        expanded = showFramerateMenu,
                        onDismissRequest = { showFramerateMenu = false }
                    ) {
                        CameraConfig.COMMON_FRAMERATES.forEachIndexed { index, framerate ->
                            DropdownMenuItem(
                                text = { Text("$framerate fps") },
                                onClick = {
                                    selectedFramerateIndex = index
                                    showFramerateMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Stream status
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when (streamState) {
                    StreamState.STREAMING -> MaterialTheme.colorScheme.primaryContainer
                    StreamState.ERROR -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Status: ${streamState.name}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        // Control buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val resolution = CameraConfig.COMMON_RESOLUTIONS[selectedResolutionIndex]
                    val newConfig = CameraConfig(
                        host = host,
                        port = port.toIntOrNull() ?: 5600,
                        cameraId = if (availableCameras.isNotEmpty() && selectedCameraIndex < availableCameras.size) {
                            availableCameras[selectedCameraIndex].second
                        } else "",
                        width = resolution.width,
                        height = resolution.height,
                        framerate = CameraConfig.COMMON_FRAMERATES[selectedFramerateIndex]
                    )
                    onConfigChange(newConfig)
                    onStartStream()
                },
                modifier = Modifier.weight(1f),
                enabled = streamState != StreamState.STREAMING && streamState != StreamState.STARTING
            ) {
                Text("Start Streaming")
            }

            Button(
                onClick = onStopStream,
                modifier = Modifier.weight(1f),
                enabled = streamState == StreamState.STREAMING,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Stop Streaming")
            }
        }
    }
}
