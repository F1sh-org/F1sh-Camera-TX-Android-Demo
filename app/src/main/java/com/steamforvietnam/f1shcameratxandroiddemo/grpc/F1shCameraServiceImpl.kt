package com.steamforvietnam.f1shcameratxandroiddemo.grpc

import android.util.Log
import com.steamforvietnam.f1shcameratxandroiddemo.service.GStreamerService
import kotlinx.coroutines.flow.first

/**
 * Implementation of the F1shCameraService gRPC API
 */
class F1shCameraServiceImpl(
    private val gStreamerService: GStreamerService
) : F1shCameraServiceGrpcKt.F1shCameraServiceCoroutineImplBase() {

    private val TAG = "F1shCameraServiceImpl"

    override suspend fun health(request: HealthRequest): HealthResponse {
        Log.d(TAG, "Health check requested")
        return HealthResponse.newBuilder()
            .setStatus("healthy")
            .build()
    }

    override suspend fun getStats(request: GetStatsRequest): GetStatsResponse {
        Log.d(TAG, "GetStats requested")
        val stats = gStreamerService.streamStats.first()

        return GetStatsResponse.newBuilder()
            .setStats(
                StreamStats.newBuilder()
                    .setTotalBytes(stats.totalBytes)
                    .setFrameCount(stats.frameCount)
                    .setCurrentBitrate(stats.currentBitrate)
                    .build()
            )
            .build()
    }

    override suspend fun getConfig(request: GetConfigRequest): GetConfigResponse {
        Log.d(TAG, "GetConfig requested")
        val config = gStreamerService.getConfig() ?: com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig()

        return GetConfigResponse.newBuilder()
            .setConfig(
                CameraConfig.newBuilder()
                    .setHost(config.host)
                    .setPort(config.port)
                    .setCameraId(config.cameraId)
                    .setWidth(config.width)
                    .setHeight(config.height)
                    .setFramerate(config.framerate)
                    .build()
            )
            .build()
    }

    override suspend fun updateConfig(request: UpdateConfigRequest): UpdateConfigResponse {
        Log.d(TAG, "UpdateConfig requested: $request")

        val currentConfig = gStreamerService.getConfig() ?: com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig()

        val newConfig = com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig(
            host = if (request.hasHost()) request.host else currentConfig.host,
            port = if (request.hasPort()) request.port else currentConfig.port,
            cameraId = if (request.hasCameraId()) request.cameraId else currentConfig.cameraId,
            width = if (request.hasWidth()) request.width else currentConfig.width,
            height = if (request.hasHeight()) request.height else currentConfig.height,
            framerate = if (request.hasFramerate()) request.framerate else currentConfig.framerate
        )

        if (!newConfig.validate()) {
            return UpdateConfigResponse.newBuilder()
                .setSuccess(false)
                .setMessage("Invalid configuration parameters")
                .setConfig(
                    CameraConfig.newBuilder()
                        .setHost(currentConfig.host)
                        .setPort(currentConfig.port)
                        .setCameraId(currentConfig.cameraId)
                        .setWidth(currentConfig.width)
                        .setHeight(currentConfig.height)
                        .setFramerate(currentConfig.framerate)
                        .build()
                )
                .build()
        }

        val result = gStreamerService.updateConfig(newConfig)

        return UpdateConfigResponse.newBuilder()
            .setSuccess(result)
            .setMessage(if (result) "Configuration updated successfully" else "Failed to update configuration")
            .setConfig(
                CameraConfig.newBuilder()
                    .setHost(newConfig.host)
                    .setPort(newConfig.port)
                    .setCameraId(newConfig.cameraId)
                    .setWidth(newConfig.width)
                    .setHeight(newConfig.height)
                    .setFramerate(newConfig.framerate)
                    .build()
            )
            .build()
    }

    override suspend fun swapResolution(request: SwapResolutionRequest): SwapResolutionResponse {
        Log.d(TAG, "SwapResolution requested")

        val currentConfig = gStreamerService.getConfig()

        if (currentConfig == null) {
            return SwapResolutionResponse.newBuilder()
                .setSuccess(false)
                .setMessage("No configuration available")
                .setConfig(
                    CameraConfig.newBuilder()
                        .setHost("")
                        .setPort(0)
                        .setCameraId("")
                        .setWidth(0)
                        .setHeight(0)
                        .setFramerate(0)
                        .build()
                )
                .build()
        }

        val newConfig = currentConfig.swapResolution()
        val result = gStreamerService.updateConfig(newConfig)

        return SwapResolutionResponse.newBuilder()
            .setSuccess(result)
            .setMessage(if (result) "Resolution swapped successfully" else "Failed to swap resolution")
            .setConfig(
                CameraConfig.newBuilder()
                    .setHost(newConfig.host)
                    .setPort(newConfig.port)
                    .setCameraId(newConfig.cameraId)
                    .setWidth(newConfig.width)
                    .setHeight(newConfig.height)
                    .setFramerate(newConfig.framerate)
                    .build()
            )
            .build()
    }

    override suspend fun updateHost(request: UpdateHostRequest): UpdateHostResponse {
        Log.d(TAG, "UpdateHost requested: ${request.host}")

        val currentConfig = gStreamerService.getConfig()

        if (currentConfig == null) {
            return UpdateHostResponse.newBuilder()
                .setSuccess(false)
                .setMessage("No configuration available")
                .build()
        }

        val newConfig = currentConfig.copy(host = request.host)

        if (!newConfig.validate()) {
            return UpdateHostResponse.newBuilder()
                .setSuccess(false)
                .setMessage("Invalid host address")
                .build()
        }

        val result = gStreamerService.updateConfig(newConfig)

        return UpdateHostResponse.newBuilder()
            .setSuccess(result)
            .setMessage(if (result) "Host updated successfully" else "Failed to update host")
            .build()
    }

    override suspend fun getAvailableDevices(request: GetAvailableDevicesRequest): GetAvailableDevicesResponse {
        Log.d(TAG, "GetAvailableDevices requested")

        val cameras = gStreamerService.getAvailableCameras()
        val resolutions = com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig.COMMON_RESOLUTIONS
            .map { "${it.width}x${it.height} (${it.name})" }

        val builder = GetAvailableDevicesResponse.newBuilder()

        cameras.forEach { (name, id) ->
            builder.addCameras(
                CameraDevice.newBuilder()
                    .setName(name)
                    .setId(id)
                    .build()
            )
        }

        builder.addAllResolutions(resolutions)

        return builder.build()
    }
}
