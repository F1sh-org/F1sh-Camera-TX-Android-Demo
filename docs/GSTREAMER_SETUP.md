# GStreamer Android Integration Guide

This document provides detailed instructions for integrating GStreamer into the F1sh Camera TX Android application.

## Prerequisites

1. **Android Studio** with NDK installed
2. **GStreamer Android binaries** (version 1.22.0 or newer)
3. **Basic knowledge** of JNI and native Android development

## Step 1: Download GStreamer for Android

### Option A: Prebuilt Binaries (Recommended)

1. Visit https://gstreamer.freedesktop.org/download/
2. Navigate to "Android" section
3. Download the latest stable version:
   - `gstreamer-1.0-android-universal-1.22.x.tar.xz`

4. Extract the archive:
```bash
tar -xf gstreamer-1.0-android-universal-1.22.x.tar.xz
```

5. Set environment variable:
```bash
export GSTREAMER_ROOT_ANDROID=/path/to/gstreamer-1.0-android-universal-1.22.x
```

### Option B: Build from Source

Follow the official guide: https://gstreamer.freedesktop.org/documentation/installing/for-android-development.html

## Step 2: Project Configuration

### Add GStreamer to Project

1. **Copy GStreamer files** to your project:
```bash
mkdir -p app/src/main/jniLibs
cp -r $GSTREAMER_ROOT_ANDROID/armv7/lib/*.so app/src/main/jniLibs/armeabi-v7a/
cp -r $GSTREAMER_ROOT_ANDROID/arm64/lib/*.so app/src/main/jniLibs/arm64-v8a/
cp -r $GSTREAMER_ROOT_ANDROID/x86/lib/*.so app/src/main/jniLibs/x86/
cp -r $GSTREAMER_ROOT_ANDROID/x86_64/lib/*.so app/src/main/jniLibs/x86_64/
```

2. **Update build.gradle.kts**:
```kotlin
android {
    externalNativeBuild {
        ndkBuild {
            path = file("src/main/jni/Android.mk")
        }
    }

    defaultConfig {
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
    }
}
```

3. **Add to local.properties**:
```properties
gstreamer.root=/path/to/gstreamer-1.0-android-universal-1.22.x
```

## Step 3: Build Native Library

### Configure NDK Build

The project includes these JNI files:
- `app/src/main/jni/gstreamer_jni.cpp` - Native implementation
- `app/src/main/jni/Android.mk` - Build configuration
- `app/src/main/jni/Application.mk` - Application settings

### Build Commands

**Using Android Studio:**
1. Build → Refresh Linked C++ Projects
2. Build → Make Project

**Using Command Line:**
```bash
cd app/src/main/jni
ndk-build
```

## Step 4: GStreamer Service Integration

The `GStreamerService.kt` already includes native method declarations:

```kotlin
private external fun nativeStartPipeline(pipeline: String): Long
private external fun nativeStopPipeline(handle: Long)
```

### Verify Native Library Loading

Check logcat for:
```
D/GStreamerService: GStreamer initialized successfully
```

If you see `UnsatisfiedLinkError`, verify:
- Native libraries in `jniLibs/` folders
- Correct ABI for your device
- Library names match (libgstreamer_android.so, libf1sh-camera-tx.so)

## Step 5: Pipeline Configuration

### Default Pipeline

The application uses this GStreamer pipeline:

```
ahcsrc device=<camera-id>
  ! video/x-raw,width=<width>,height=<height>,framerate=<fps>/1
  ! videoconvert
  ! videoscale
  ! x264enc tune=zerolatency bitrate=2000 speed-preset=ultrafast
  ! video/x-h264,stream-format=byte-stream
  ! h264parse
  ! rtph264pay config-interval=1 pt=96
  ! udpsink host=<host> port=<port>
```

### Required GStreamer Plugins

Ensure these plugins are available:
- **Core**: coreelements
- **Video**: videoconvert, videoscale, videorate
- **Encoding**: x264enc (software encoder)
- **Parsing**: h264parse
- **RTP**: rtph264pay
- **Network**: udpsink
- **Camera**: ahcsrc (Android Hardware Camera Source)

### Verify Plugin Availability

Add this test in your native code:

```c
GstRegistry *registry = gst_registry_get();
GstPlugin *plugin = gst_registry_find_plugin(registry, "x264");
if (!plugin) {
    LOGE("x264 plugin not found!");
}
```

## Step 6: Testing

### Test Native Integration

1. **Build and install** the APK
2. **Grant camera permission**
3. **Open Manual Mode**
4. **Configure settings**:
   - RX IP: Your receiver's IP address
   - Port: 5600
   - Camera: Select available camera
   - Resolution: 1280x720 (start with lower resolution)
   - Framerate: 30 fps

5. **Tap "Start Streaming"**
6. **Check logcat**:
```bash
adb logcat | grep -E "GStreamerService|F1shCameraTX-JNI"
```

### Test Receiver

On the receiver device (RX), use GStreamer to receive:

```bash
gst-launch-1.0 -v udpsrc port=5600 \
  ! application/x-rtp,encoding-name=H264,payload=96 \
  ! rtph264depay \
  ! h264parse \
  ! avdec_h264 \
  ! videoconvert \
  ! autovideosink
```

Or use VLC:
1. Media → Open Network Stream
2. Enter: `rtp://@:5600`
3. Click Play

## Troubleshooting

### Issue: "Library not found"

**Error:**
```
java.lang.UnsatisfiedLinkError: dlopen failed: library "libgstreamer_android.so" not found
```

**Solution:**
- Verify .so files in `app/src/main/jniLibs/<abi>/`
- Check ABI matches device architecture
- Clean and rebuild: `./gradlew clean assembleDebug`

### Issue: "Pipeline failed to start"

**Error:**
```
E/F1shCameraTX-JNI: Failed to create pipeline
```

**Solution:**
- Check pipeline syntax
- Verify all plugins available
- Test with simpler pipeline: `videotestsrc ! fakesink`
- Enable GST_DEBUG:
```c
g_setenv("GST_DEBUG", "3", TRUE);
```

### Issue: "Camera source not found"

**Error:**
```
WARNING: erroneous pipeline: no element "ahcsrc"
```

**Solution:**
- Use `camerabin` or `android_camera` as alternative
- Check GStreamer Android plugins included
- Verify camera permissions granted

### Issue: High CPU Usage

**Solution:**
- Reduce resolution (try 640x480)
- Lower framerate (15 fps)
- Adjust x264enc preset: `speed-preset=superfast`
- Reduce bitrate: `bitrate=1000`

### Issue: Network streaming not working

**Solution:**
- Verify receiver IP address correct
- Check devices on same network
- Test UDP connectivity: `nc -u <receiver-ip> 5600`
- Disable firewall on receiver
- Use Wireshark to verify packets sent

## Advanced Configuration

### Hardware Encoding (Optional)

For better performance, use hardware encoder if available:

```kotlin
// In buildPipeline(), replace x264enc with:
"! omxh264enc target-bitrate=2000000 control-rate=2 "
```

Note: Hardware encoder availability varies by device.

### Custom Pipeline Elements

Add custom elements to the pipeline:

```kotlin
private fun buildPipeline(config: CameraConfig): String {
    return buildString {
        // Add your custom elements
        append("ahcsrc device=${config.cameraId} ")
        append("! videorate ")  // Add frame rate control
        append("! video/x-raw,framerate=${config.framerate}/1 ")
        // ... rest of pipeline
    }
}
```

### Statistics Callback

Implement statistics in native code:

```c
// Add pad probe on udpsink
GstPad *pad = gst_element_get_static_pad(sink, "sink");
gst_pad_add_probe(pad, GST_PAD_PROBE_TYPE_BUFFER,
    (GstPadProbeCallback)buffer_probe_callback, data, NULL);
```

## Performance Tips

1. **Start with lower resolution** (640x480 or 1280x720)
2. **Use 30 fps or lower** for initial testing
3. **Hardware encoding** if device supports it
4. **Reduce bitrate** for slower networks
5. **Monitor device temperature** during extended streaming
6. **Test different x264 presets**: ultrafast, superfast, veryfast

## References

- [GStreamer Android Tutorial](https://gstreamer.freedesktop.org/documentation/tutorials/android/index.html)
- [GStreamer Plugin Documentation](https://gstreamer.freedesktop.org/documentation/plugins_doc.html)
- [Android NDK Documentation](https://developer.android.com/ndk/guides)
- [x264 Encoding Guide](https://trac.ffmpeg.org/wiki/Encode/H.264)

## Support

For issues specific to:
- **GStreamer**: https://gitlab.freedesktop.org/gstreamer/gstreamer/-/issues
- **This project**: Create issue in repository
- **Android Camera**: https://developer.android.com/guide/topics/media/camera

---

**Last Updated**: 2026-02-02
**GStreamer Version**: 1.22.x
**Target Android API**: 24+
