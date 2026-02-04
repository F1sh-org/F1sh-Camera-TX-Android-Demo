package com.steamforvietnam.f1shcameratxandroiddemo.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamStats

@Composable
fun RemoteModeScreen(
    isServerRunning: Boolean,
    serverPort: Int,
    streamStats: StreamStats,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Remote Mode",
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
                    text = "gRPC Server Status",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Server Status:")
                    Text(
                        text = if (isServerRunning) "Running" else "Stopped",
                        color = if (isServerRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                if (isServerRunning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Port:")
                        Text(serverPort.toString())
                    }
                }
            }
        }

        if (isServerRunning) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Connection Information",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Control your camera stream via gRPC at:",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Host: <device-ip>:$serverPort",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Service: f1sh_camera.F1shCameraService",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Divider()

                    Text(
                        text = "Available gRPC Methods:",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "Health - Health check",
                            "GetStats - Get stream statistics",
                            "GetConfig - Get current configuration",
                            "UpdateConfig - Update configuration",
                            "SwapResolution - Swap width/height",
                            "UpdateHost - Update RX IP address",
                            "GetAvailableDevices - List cameras"
                        ).forEach { method ->
                            Text(
                                text = "• $method",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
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
                        text = "Stream Statistics",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Data:")
                        Text(streamStats.getTotalMB())
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Frames:")
                        Text(streamStats.frameCount.toString())
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Bitrate:")
                        Text(streamStats.getBitrateMbps())
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Control button
        Button(
            onClick = {
                if (isServerRunning) {
                    onStopServer()
                } else {
                    onStartServer()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = if (isServerRunning) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            } else {
                ButtonDefaults.buttonColors()
            }
        ) {
            Text(if (isServerRunning) "Stop Server" else "Start Server")
        }
    }
}
