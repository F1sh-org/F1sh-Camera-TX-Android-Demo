package com.steamforvietnam.f1shcameratxandroiddemo.service

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log
import com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamState
import com.steamforvietnam.f1shcameratxandroiddemo.data.StreamStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * GStreamer-based camera streaming service for Android
 * Handles H.264 encoding and UDP streaming
 */
class GStreamerService(private val context: Context) {
    private var nativeHandle: Long = 0
    private val TAG = "GStreamerService"

    private val _streamState = MutableStateFlow(StreamState.IDLE)
    val streamState: StateFlow<StreamState> = _streamState.asStateFlow()

    private val _streamStats = MutableStateFlow(StreamStats())
    val streamStats: StateFlow<StreamStats> = _streamStats.asStateFlow()

    private var currentConfig: CameraConfig? = null

    private val bytesSent = AtomicLong(0)
    private val frameCount = AtomicLong(0)

    init {
        try {
            // GStreamer initialization will be done via JNI
            // nativeInit() // Uncomment when native library is available
            Log.d(TAG, "GStreamer service initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize GStreamer", e)
        }
    }

    /**
     * Start streaming with the given configuration
     */
    fun startStreaming(config: CameraConfig): Boolean {
        if (_streamState.value == StreamState.STREAMING) {
            Log.w(TAG, "Already streaming")
            return false
        }

        if (!config.validate()) {
            Log.e(TAG, "Invalid configuration")
            return false
        }

        try {
            _streamState.value = StreamState.STARTING
            currentConfig = config

            // Build GStreamer pipeline
            val pipeline = buildPipeline(config)
            Log.d(TAG, "Pipeline: $pipeline")

            nativeHandle = safeNativeStartPipeline(pipeline)

            if (nativeHandle != 0L) {
                _streamState.value = StreamState.STREAMING
                resetStats()
                Log.i(TAG, "Streaming started successfully")
                return true
            } else {
                _streamState.value = StreamState.ERROR
                Log.e(TAG, "Failed to start pipeline")
                return false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting stream", e)
            _streamState.value = StreamState.ERROR
            return false
        }
    }

    /**
     * Stop the current stream
     */
    fun stopStreaming() {
        if (_streamState.value != StreamState.STREAMING) {
            return
        }

        try {
            _streamState.value = StreamState.STOPPING
            if (nativeHandle != 0L) {
                safeNativeStopPipeline(nativeHandle)
                nativeHandle = 0
            }
            _streamState.value = StreamState.IDLE
            Log.i(TAG, "Streaming stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping stream", e)
            _streamState.value = StreamState.ERROR
        }
    }

    /**
     * Update configuration (requires restart)
     */
    fun updateConfig(newConfig: CameraConfig): Boolean {
        val wasStreaming = _streamState.value == StreamState.STREAMING

        if (wasStreaming) {
            stopStreaming()
        }

        currentConfig = newConfig

        return if (wasStreaming) {
            startStreaming(newConfig)
        } else {
            true
        }
    }

    /**
     * Get current configuration
     */
    fun getConfig(): CameraConfig? = currentConfig

    /**
     * Get available cameras
     */
    fun getAvailableCameras(): List<Pair<String, String>> {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        return try {
            cameraManager.cameraIdList.map { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                val name = when (facing) {
                    CameraCharacteristics.LENS_FACING_FRONT -> "Front Camera"
                    CameraCharacteristics.LENS_FACING_BACK -> "Back Camera"
                    else -> "Camera $id"
                }
                Pair(name, id)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting cameras", e)
            emptyList()
        }
    }

    /**
     * Build GStreamer pipeline string
     */
    private fun buildPipeline(config: CameraConfig): String {
        // Android GStreamer pipeline using ahcsrc from androidmedia plugin
        // ahcsrc → videoconvertscale → x264enc → h264parse → rtph264pay → udpsink
        return buildString {
            // Use ahcsrc (Android Hardware Camera) from androidmedia plugin
            append("ahcsrc camera-id=${config.cameraId} ")
            append("! video/x-raw,width=${config.width},height=${config.height},framerate=${config.framerate}/1 ")
            append("! videoconvertscale ")
            append("! x264enc tune=zerolatency bitrate=2000 speed-preset=ultrafast ")
            append("! video/x-h264,stream-format=byte-stream ")
            append("! h264parse ")
            append("! rtph264pay config-interval=1 pt=96 ")
            append("! udpsink host=${config.host} port=${config.port}")
        }
    }

    /**
     * Reset statistics
     */
    private fun resetStats() {
        bytesSent.set(0)
        frameCount.set(0)
        _streamStats.value = StreamStats()
    }

    /**
     * Update statistics (called from native code)
     */
    @Suppress("unused")
    private fun updateStats(bytes: Long, frames: Long, bitrate: Double) {
        bytesSent.addAndGet(bytes)
        frameCount.addAndGet(frames)
        _streamStats.value = StreamStats(
            totalBytes = bytesSent.get(),
            frameCount = frameCount.get(),
            currentBitrate = bitrate
        )
    }

    /**
     * Native method declarations
     * These will be implemented in f1sh-camera-tx.so when JNI wrapper is built
     */
    private external fun nativeStartPipeline(pipeline: String): Long
    private external fun nativeStopPipeline(handle: Long)

    /**
     * Safe wrappers that handle missing native implementation
     */
    private fun safeNativeStartPipeline(pipeline: String): Long {
        return try {
            nativeStartPipeline(pipeline)
        } catch (e: UnsatisfiedLinkError) {
            Log.w(TAG, "Native implementation not available, using mock mode")
            Log.d(TAG, "MOCK: Would start pipeline: $pipeline")
            System.currentTimeMillis() // Return mock handle
        }
    }

    private fun safeNativeStopPipeline(handle: Long) {
        try {
            nativeStopPipeline(handle)
        } catch (e: UnsatisfiedLinkError) {
            Log.d(TAG, "MOCK: Would stop pipeline with handle: $handle")
        }
    }

    companion object {
        init {
            try {
                System.loadLibrary("gstreamer_android")
                System.loadLibrary("f1sh-camera-tx")
                Log.d("GStreamerService", "Native libraries loaded successfully")
            } catch (e: UnsatisfiedLinkError) {
                Log.e("GStreamerService", "Failed to load native library", e)
                Log.e("GStreamerService", "Running in mock mode - streaming will not work")
            }
        }
    }

    fun release() {
        stopStreaming()
    }
}
