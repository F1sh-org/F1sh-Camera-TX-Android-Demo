package com.steamforvietnam.f1shcameratxandroiddemo.data

data class CameraConfig(
    val host: String = "192.168.1.100",
    val port: Int = 5600,
    val cameraId: String = "",
    val width: Int = 1920,
    val height: Int = 1080,
    val framerate: Int = 30
) {
    companion object {
        val COMMON_RESOLUTIONS = listOf(
            Resolution(640, 480, "VGA"),
            Resolution(1280, 720, "HD"),
            Resolution(1920, 1080, "Full HD"),
            Resolution(2560, 1440, "2K"),
            Resolution(3840, 2160, "4K")
        )

        val COMMON_FRAMERATES = listOf(15, 24, 30, 60)
    }

    fun validate(): Boolean {
        return host.isNotBlank() &&
                port in 1024..65535 &&
                width in 320..4608 &&
                height in 240..2592 &&
                framerate in 1..120
    }

    fun swapResolution(): CameraConfig {
        return copy(width = height, height = width)
    }
}

data class Resolution(
    val width: Int,
    val height: Int,
    val name: String
)
