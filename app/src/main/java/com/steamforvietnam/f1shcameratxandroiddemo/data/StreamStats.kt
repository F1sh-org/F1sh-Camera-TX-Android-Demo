package com.steamforvietnam.f1shcameratxandroiddemo.data

data class StreamStats(
    val totalBytes: Long = 0,
    val frameCount: Long = 0,
    val currentBitrate: Double = 0.0
) {
    fun getBitrateMbps(): String {
        return String.format("%.2f Mbps", currentBitrate / 1_000_000)
    }

    fun getTotalMB(): String {
        return String.format("%.2f MB", totalBytes / 1_048_576.0)
    }
}
