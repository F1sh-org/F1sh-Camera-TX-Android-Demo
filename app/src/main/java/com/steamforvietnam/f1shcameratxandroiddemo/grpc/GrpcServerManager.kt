package com.steamforvietnam.f1shcameratxandroiddemo.grpc

import android.util.Log
import com.steamforvietnam.f1shcameratxandroiddemo.service.GStreamerService
import io.grpc.Server
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

/**
 * gRPC Server for Remote mode control
 * Implements the F1shCameraService API
 */
class GrpcServerManager(
    private val gStreamerService: GStreamerService,
    private val port: Int = 50051
) {
    private val TAG = "GrpcServerManager"
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private var server: Server? = null

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _serverPort = MutableStateFlow(port)
    val serverPort: StateFlow<Int> = _serverPort.asStateFlow()

    /**
     * Start the gRPC server
     */
    fun start(): Boolean {
        if (_isRunning.value) {
            Log.w(TAG, "Server already running")
            return false
        }

        return try {
            val serviceImpl = F1shCameraServiceImpl(gStreamerService)

            // Use Grpc.newServerBuilderForPort for Android
            // Note: Reflection API not supported with protobuf-lite
            // Use .proto file directly with grpcurl: grpcurl -proto f1sh_camera.proto
            server = io.grpc.Grpc.newServerBuilderForPort(port, io.grpc.InsecureServerCredentials.create())
                .addService(serviceImpl)
                .build()
                .start()

            _isRunning.value = true
            _serverPort.value = port

            Log.i(TAG, "gRPC Server started on port $port")
            Log.i(TAG, "Note: Use -proto flag with grpcurl since reflection is not available")

            // Shutdown hook
            Runtime.getRuntime().addShutdownHook(Thread {
                Log.i(TAG, "Shutting down gRPC server via shutdown hook")
                stop()
            })

            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to start gRPC server", e)
            _isRunning.value = false
            false
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error starting gRPC server", e)
            _isRunning.value = false
            false
        }
    }

    /**
     * Stop the gRPC server
     */
    fun stop() {
        server?.let {
            Log.i(TAG, "Stopping gRPC server")
            it.shutdown()
            try {
                it.awaitTermination()
                Log.i(TAG, "gRPC server stopped")
            } catch (e: InterruptedException) {
                Log.e(TAG, "Error waiting for server termination", e)
            }
        }
        _isRunning.value = false
        server = null
    }

    /**
     * Block until the server shuts down
     */
    fun blockUntilShutdown() {
        server?.awaitTermination()
    }
}
