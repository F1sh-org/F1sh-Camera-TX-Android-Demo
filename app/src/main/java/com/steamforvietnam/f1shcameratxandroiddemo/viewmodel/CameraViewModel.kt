package com.steamforvietnam.f1shcameratxandroiddemo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamMode
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamState
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamStats
import com.steamforvietnam.f1shcameratxandroiddemo.grpc.GrpcServerManager
import com.steamforvietnam.f1shcameratxandroiddemo.service.GStreamerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val gStreamerService = GStreamerService(application)
    private val grpcServerManager = GrpcServerManager(gStreamerService)

    private val _currentMode = MutableStateFlow(StreamMode.MANUAL)
    val currentMode: StateFlow<StreamMode> = _currentMode.asStateFlow()

    private val _currentConfig = MutableStateFlow(CameraConfig())
    val currentConfig: StateFlow<CameraConfig> = _currentConfig.asStateFlow()

    val streamState: StateFlow<StreamState> = gStreamerService.streamState
    val streamStats: StateFlow<StreamStats> = gStreamerService.streamStats
    val isServerRunning: StateFlow<Boolean> = grpcServerManager.isRunning
    val serverPort: StateFlow<Int> = grpcServerManager.serverPort

    private val _availableCameras = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val availableCameras: StateFlow<List<Pair<String, String>>> = _availableCameras.asStateFlow()

    init {
        loadAvailableCameras()
    }

    fun setMode(mode: StreamMode) {
        _currentMode.value = mode

        // Stop any active streaming when switching modes
        if (streamState.value == StreamState.STREAMING) {
            stopStreaming()
        }

        // Stop gRPC server when leaving Remote mode
        if (mode != StreamMode.REMOTE && isServerRunning.value) {
            stopGrpcServer()
        }
    }

    fun updateConfig(config: CameraConfig) {
        _currentConfig.value = config
    }

    fun startStreaming() {
        viewModelScope.launch {
            val config = _currentConfig.value
            if (config.cameraId.isBlank() && _availableCameras.value.isNotEmpty()) {
                // Auto-select first camera if none selected
                val updatedConfig = config.copy(cameraId = _availableCameras.value[0].second)
                _currentConfig.value = updatedConfig
                gStreamerService.startStreaming(updatedConfig)
            } else {
                gStreamerService.startStreaming(config)
            }
        }
    }

    fun stopStreaming() {
        viewModelScope.launch {
            gStreamerService.stopStreaming()
        }
    }

    fun startGrpcServer() {
        viewModelScope.launch {
            grpcServerManager.start()
        }
    }

    fun stopGrpcServer() {
        viewModelScope.launch {
            grpcServerManager.stop()
        }
    }

    private fun loadAvailableCameras() {
        viewModelScope.launch {
            val cameras = gStreamerService.getAvailableCameras()
            _availableCameras.value = cameras

            // Auto-select first camera if available
            if (cameras.isNotEmpty() && _currentConfig.value.cameraId.isBlank()) {
                _currentConfig.value = _currentConfig.value.copy(cameraId = cameras[0].second)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        gStreamerService.release()
        if (isServerRunning.value) {
            grpcServerManager.stop()
        }
    }
}
