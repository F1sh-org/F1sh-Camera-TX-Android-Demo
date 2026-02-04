# Quick Start Guide

This guide helps you get the F1sh Camera TX Android application up and running quickly.

## Prerequisites Checklist

- [ ] Android Studio Hedgehog (2023.1.1) or newer
- [ ] Android device running Android 7.0 (API 24) or higher
- [ ] GStreamer Android binaries (download from https://gstreamer.freedesktop.org/download/)
- [ ] USB cable for debugging or wireless debugging enabled
- [ ] Receiver device for viewing the stream (optional for testing)

## 5-Minute Setup

### 1. Clone and Open Project

```bash
cd /Users/b4iterdev/IdeaProjects/F1shCameraTXAndroidDemo
```

Open the project in Android Studio.

### 2. Install GStreamer (Critical Step)

**Download GStreamer:**
```bash
# Visit https://gstreamer.freedesktop.org/download/
# Download: gstreamer-1.0-android-universal-1.22.x.tar.xz

# Extract
tar -xf gstreamer-1.0-android-universal-1.22.x.tar.xz

# Set environment variable
export GSTREAMER_ROOT_ANDROID=/path/to/gstreamer-1.0-android-universal-1.22.x
```

**Copy libraries:**
```bash
cd /Users/b4iterdev/IdeaProjects/F1shCameraTXAndroidDemo

mkdir -p app/src/main/jniLibs/{armeabi-v7a,arm64-v8a,x86,x86_64}

cp -r $GSTREAMER_ROOT_ANDROID/armv7/lib/*.so app/src/main/jniLibs/armeabi-v7a/
cp -r $GSTREAMER_ROOT_ANDROID/arm64/lib/*.so app/src/main/jniLibs/arm64-v8a/
cp -r $GSTREAMER_ROOT_ANDROID/x86/lib/*.so app/src/main/jniLibs/x86/
cp -r $GSTREAMER_ROOT_ANDROID/x86_64/lib/*.so app/src/main/jniLibs/x86_64/
```

### 3. Build the Project

```bash
./gradlew assembleDebug
```

Or in Android Studio: **Build → Make Project**

### 4. Install on Device

```bash
./gradlew installDebug
```

Or in Android Studio: **Run → Run 'app'**

### 5. Grant Permissions

When the app launches:
1. Allow **Camera** permission
2. Allow **Network** permissions (if prompted)

## Testing the Application

### Test Manual Mode

1. Launch app
2. Select **"Manual Mode"**
3. Configure:
   - **RX IP**: `192.168.1.100` (your receiver IP)
   - **Port**: `5600`
   - **Camera**: Select from dropdown
   - **Resolution**: `1280x720` (HD)
   - **Framerate**: `30 fps`
4. Tap **"Start Streaming"**
5. Verify status shows "STREAMING"

### Test on Receiver (Using GStreamer)

On your computer/receiver device:

```bash
gst-launch-1.0 -v udpsrc port=5600 \
  ! application/x-rtp,encoding-name=H264,payload=96 \
  ! rtph264depay \
  ! h264parse \
  ! avdec_h264 \
  ! videoconvert \
  ! autovideosink
```

### Test on Receiver (Using VLC)

1. Open VLC
2. Media → Open Network Stream
3. Enter: `rtp://@:5600`
4. Click Play

### Test Remote Mode (gRPC)

1. In app, go back and select **"Remote Mode"**
2. Tap **"Start Server"**
3. Note your Android device's IP address (Settings → Wi-Fi → Current network)
4. From computer on same network:

```bash
# Install grpcurl first: https://github.com/fullstorydev/grpcurl

# Health check
grpcurl -plaintext <android-device-ip>:50051 f1sh_camera.F1shCameraService/Health

# Get available devices
grpcurl -plaintext <android-device-ip>:50051 f1sh_camera.F1shCameraService/GetAvailableDevices

# Start streaming
grpcurl -plaintext -d '{
  "host": "192.168.1.100",
  "port": 5600,
  "camera_id": "0",
  "width": 1280,
  "height": 720,
  "framerate": 30
}' <android-device-ip>:50051 f1sh_camera.F1shCameraService/UpdateConfig
```

## Build Without GStreamer (Testing UI Only)

If you want to test the UI without GStreamer integration:

1. Comment out native library loading in `GStreamerService.kt`:
```kotlin
companion object {
    init {
        // System.loadLibrary("gstreamer_android")
        // System.loadLibrary("f1sh-camera-tx")
    }
}
```

2. Mock the native methods:
```kotlin
private fun nativeStartPipeline(pipeline: String): Long {
    Log.d(TAG, "Mock: Pipeline would be: $pipeline")
    return 1L // Mock handle
}

private fun nativeStopPipeline(handle: Long) {
    Log.d(TAG, "Mock: Stopping pipeline")
}
```

3. Build and test UI/UX without actual streaming

## Common Issues & Quick Fixes

### Issue: Build fails with "protobuf plugin not found"

**Fix:**
```bash
# In app/build.gradle.kts, verify:
plugins {
    id("com.google.protobuf") version "0.9.4"
}
```

### Issue: Cannot find camera

**Fix:**
1. Grant camera permission in Android Settings
2. Restart the app
3. Check device has working camera

### Issue: Native library not found

**Fix:**
1. Verify GStreamer libraries copied to `app/src/main/jniLibs/`
2. Check correct ABI for your device
3. Clean and rebuild: `./gradlew clean assembleDebug`

### Issue: gRPC connection refused

**Fix:**
1. Verify server started (shows "Running" in app)
2. Check firewall on Android device
3. Ensure client and server on same network
4. Verify correct IP address (use `adb shell ip addr`)

### Issue: Black screen on receiver

**Fix:**
1. Verify streaming started (status shows "STREAMING")
2. Check receiver pipeline correct
3. Reduce resolution to 640x480
4. Test with VLC player
5. Check network connectivity with `ping`

## Network Setup

### Find Android Device IP

**Method 1 - Android Settings:**
1. Settings → Wi-Fi
2. Tap connected network
3. Note IP address

**Method 2 - ADB:**
```bash
adb shell ip addr show wlan0 | grep "inet "
```

### Find Receiver IP

**Linux/Mac:**
```bash
ifconfig | grep "inet "
```

**Windows:**
```cmd
ipconfig
```

### Test Connectivity

```bash
# From Android to Receiver
adb shell ping <receiver-ip>

# From Receiver to Android
ping <android-ip>
```

## Development Workflow

### View Logs

```bash
# GStreamer logs
adb logcat | grep GStreamer

# gRPC logs
adb logcat | grep F1shCamera

# All app logs
adb logcat | grep -E "GStreamerService|F1shCameraServiceImpl|CameraViewModel"
```

### Rebuild After Changes

```bash
./gradlew clean assembleDebug installDebug
```

### Debug Native Code

1. Build debug variant
2. Attach debugger: **Run → Attach Debugger to Android Process**
3. Set breakpoints in C++ code

## Next Steps

1. **Read Full Documentation**: [README.md](../README.md)
2. **GStreamer Integration**: [docs/GSTREAMER_SETUP.md](GSTREAMER_SETUP.md)
3. **Original TX Documentation**: [docs/legacy/TX/CLAUDE.md](legacy/TX/CLAUDE.md)
4. **Customize UI**: Modify files in `app/src/main/java/.../ui/screens/`
5. **Add Features**: Extend `CameraViewModel` and services

## Getting Help

### Check Logcat First

```bash
adb logcat -c  # Clear logs
# Start the app and reproduce issue
adb logcat > issue.log
# Share issue.log for debugging
```

### Enable Debug Logging

In `GStreamerService.kt`:
```kotlin
private val TAG = "GStreamerService"
// Add more Log.d() statements
```

In native code (`gstreamer_jni.cpp`):
```c
// Uncomment to enable GStreamer debug
g_setenv("GST_DEBUG", "3", TRUE);
```

### Report Issues

When reporting issues, include:
1. Android version and device model
2. Logcat output
3. Steps to reproduce
4. Expected vs actual behavior

## Project Structure Overview

```
F1shCameraTXAndroidDemo/
├── app/
│   ├── src/main/
│   │   ├── java/.../
│   │   │   ├── data/           # Data models
│   │   │   ├── grpc/           # gRPC server
│   │   │   ├── service/        # GStreamer service
│   │   │   ├── ui/screens/     # Compose UI
│   │   │   ├── viewmodel/      # State management
│   │   │   └── MainActivity.kt
│   │   ├── proto/              # gRPC definitions
│   │   ├── jni/                # Native code
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── docs/
│   ├── GSTREAMER_SETUP.md     # This guide's companion
│   ├── QUICK_START.md         # This file
│   └── legacy/TX/CLAUDE.md    # Original TX docs
└── README.md                   # Full documentation
```

## Resources

- **GStreamer**: https://gstreamer.freedesktop.org/
- **gRPC**: https://grpc.io/docs/platforms/android/
- **Jetpack Compose**: https://developer.android.com/jetpack/compose
- **Android Camera2**: https://developer.android.com/training/camera2

---

**Happy Streaming!** 📹🚀

For detailed information, see [README.md](../README.md) and [GSTREAMER_SETUP.md](GSTREAMER_SETUP.md).
