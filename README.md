# F1sh Camera TX - Android

Android camera streaming application that transmits device camera feed over UDP using GStreamer with H.264 encoding. Replicates the functionality of the Raspberry Pi-based F1sh-Camera-TX project.

## Features

- **Two Operation Modes**:
  - **Manual Mode**: UI-based configuration and control
  - **Remote Mode**: gRPC API control (port 50051)
- H.264 encoding via GStreamer
- UDP streaming with RTP packaging
- Camera selection (front/back)
- Resolution selection (VGA to 4K)
- Framerate control (1-120 fps)
- Real-time streaming statistics

## Quick Start

### Prerequisites

- Android Studio 2024.1+
- Android SDK with API 24+ (Android 7.0+)
- NDK 27.0.12077973 or latest
- GStreamer Android SDK 1.28.0+

### 1. Clone Repository

```bash
git clone <repository-url>
cd F1shCameraTXAndroidDemo
```

### 2. Setup GStreamer SDK

Download and extract GStreamer Android SDK:

```bash
# Download from https://gstreamer.freedesktop.org/download/
# Extract to project root as gstreamer/
# Structure should be:
#   gstreamer/arm64/
#   gstreamer/armv7/
#   gstreamer/x86/
#   gstreamer/x86_64/
```

Or set environment variable if installed elsewhere:
```bash
export GSTREAMER_ROOT_ANDROID=/path/to/gstreamer
```

### 3. Build Native Libraries

```bash
./build_gstreamer.sh
```

The script will:
- Auto-detect Android SDK and NDK locations
- Support both macOS and Linux
- Build libgstreamer_android.so with required plugins
- Copy libraries to app/src/main/jniLibs/

### 4. Build APK

```bash
./gradlew assembleDebug
```

Or install directly to connected device:
```bash
./gradlew installDebug
```

### 5. Run

**Android Studio**: Click Run (▶️) or Shift+F10

**Command line**:
```bash
adb shell am start -n com.steamforvietnam.f1shcameratxandroiddemo/.MainActivity
```

## Usage

### Manual Mode

1. Launch app → Select "Manual Mode"
2. Configure:
   - Host: Target IP (e.g., 192.168.1.100)
   - Port: UDP port (default 5600)
   - Camera: Front/Back
   - Resolution: VGA to 4K
   - Framerate: 1-120 fps
3. Tap "Start Streaming"

### Remote Mode (gRPC)

1. Launch app → Select "Remote Mode"
2. Tap "Start Server" (port 50051)
3. Control via gRPC:

```bash
# For emulator: setup port forwarding
adb forward tcp:50051 tcp:50051

# Health check
grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto \
  -plaintext localhost:50051 f1sh_camera.F1shCameraService/Health

# Get available cameras
grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto \
  -plaintext localhost:50051 f1sh_camera.F1shCameraService/GetAvailableDevices

# Update config and start streaming
grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto \
  -plaintext -d '{
    "host": "192.168.1.100",
    "port": 5600,
    "camera_id": "1",
    "width": 1280,
    "height": 720,
    "framerate": 30
  }' localhost:50051 f1sh_camera.F1shCameraService/UpdateConfig
```

### Receiving Stream

On your computer:

```bash
# Using GStreamer
gst-launch-1.0 -v udpsrc port=5600 \
  ! application/x-rtp,encoding-name=H264,payload=96 \
  ! rtph264depay \
  ! h264parse \
  ! avdec_h264 \
  ! videoconvert \
  ! autovideosink

# Using FFplay
ffplay -fflags nobuffer -flags low_delay udp://0.0.0.0:5600
```

## Project Structure

```
F1shCameraTXAndroidDemo/
├── app/
│   ├── src/main/
│   │   ├── java/.../
│   │   │   ├── data/           # Models (CameraConfig, StreamStats)
│   │   │   ├── grpc/           # gRPC server implementation
│   │   │   ├── service/        # GStreamer service
│   │   │   ├── ui/             # Jetpack Compose UI
│   │   │   ├── viewmodel/      # State management
│   │   │   └── MainActivity.kt
│   │   ├── jni/
│   │   │   ├── gstreamer_jni.cpp        # JNI wrapper
│   │   │   ├── Android.mk               # NDK build
│   │   │   ├── Application.mk           # NDK settings
│   │   │   └── build_gstreamer.mk       # GStreamer config
│   │   ├── jniLibs/arm64-v8a/
│   │   │   ├── libgstreamer_android.so  # GStreamer (51MB)
│   │   │   ├── libf1sh-camera-tx.so     # JNI wrapper
│   │   │   └── libc++_shared.so         # C++ runtime
│   │   └── proto/
│   │       └── f1sh_camera.proto        # gRPC API
│   └── build.gradle.kts
├── gstreamer/                   # GStreamer SDK (not in git)
├── build_gstreamer.sh           # Build script
├── README.md
└── CLAUDE.md                    # Developer docs
```

## GStreamer Pipeline

```
ahcsrc camera-id=X
  → video/x-raw,width=W,height=H,framerate=F/1
  → videoconvertscale
  → x264enc tune=zerolatency bitrate=2000 speed-preset=ultrafast
  → video/x-h264,stream-format=byte-stream
  → h264parse
  → rtph264pay config-interval=1 pt=96
  → udpsink host=IP port=PORT
```

**Plugins**: androidmedia, videoconvertscale, x264, videoparsersbad, rtp, rtpmanager, udp

## gRPC API

**Service**: `f1sh_camera.F1shCameraService`
**Port**: 50051
**Proto**: `app/src/main/proto/f1sh_camera.proto`

### Endpoints

- `Health()` - Health check
- `GetAvailableDevices()` - List cameras and resolutions
- `GetConfig()` - Current configuration
- `UpdateConfig(config)` - Update settings and start streaming
- `SwapResolution()` - Cycle resolutions
- `UpdateHost(host, port)` - Change destination
- `GetStats()` - Streaming statistics

**Note**: Uses protobuf-lite (no reflection). Always specify proto file with grpcurl:
```bash
-import-path app/src/main/proto -proto f1sh_camera.proto
```

## Development

### Build Commands

```bash
./gradlew assembleDebug          # Build debug APK
./gradlew assembleRelease        # Build release APK
./gradlew installDebug           # Build and install
./gradlew clean                  # Clean build
```

### Debugging

```bash
# Application logs
adb logcat -s GStreamerService F1shCameraServiceImpl CameraViewModel

# GStreamer logs
adb logcat | grep -E "F1shCameraTX-JNI|GStreamerService"

# All logs
adb logcat
```

### Rebuilding Native Code

```bash
# Rebuild GStreamer library
./build_gstreamer.sh

# Rebuild JNI (automatic during gradle build)
./gradlew assembleDebug
```

### Protocol Buffers

Generated automatically via Gradle. To regenerate manually:
```bash
./gradlew generateDebugProto
```

## Requirements

### Build
- Android Studio 2024.1+
- Android SDK API 24+
- NDK 27.0.12077973+
- Gradle 8.7+
- Java 17+
- GStreamer Android SDK 1.28.0+

### Runtime
- Android 7.0+ (API 24+)
- arm64-v8a architecture
- Camera permission
- Network access

### Permissions
- `CAMERA` - Camera access
- `INTERNET` - Network streaming
- `ACCESS_NETWORK_STATE` - Network status

## Troubleshooting

### "UnsatisfiedLinkError: No implementation found"

Check libraries exist:
```bash
ls app/src/main/jniLibs/arm64-v8a/
# Should see: libgstreamer_android.so, libf1sh-camera-tx.so, libc++_shared.so
```

Rebuild if missing:
```bash
./build_gstreamer.sh
```

### "library libc++_shared.so not found"

Run build script (auto-copies runtime):
```bash
./build_gstreamer.sh
```

### "NDK not found"

Install via Android Studio → SDK Manager → SDK Tools → NDK

Or set environment:
```bash
export ANDROID_SDK_ROOT=$HOME/Library/Android/sdk  # macOS
export ANDROID_SDK_ROOT=$HOME/Android/Sdk          # Linux
```

### gRPC Reflection Not Working

Expected with protobuf-lite. Always use proto file:
```bash
grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto ...
```

### Camera Permission Denied

Grant in Settings → Apps → F1sh Camera TX → Permissions → Camera

### Stream Not Visible

- Ensure receiver listening on correct port
- Check firewall settings
- Verify same network
- Test receiver: `nc -ul 5600` (should receive packets)

## Physical Device Testing

### Setup
```bash
# Connect via USB with debugging enabled
adb devices

# Find device IP
adb shell ip addr show wlan0 | grep "inet "
```

### Access gRPC
```bash
# No port forwarding needed
grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto \
  -plaintext <device-ip>:50051 f1sh_camera.F1shCameraService/Health
```

## Architecture

### Technology Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material3
- **Streaming**: GStreamer 1.28.0
- **Encoding**: H.264 (x264enc)
- **Protocol**: UDP + RTP
- **API**: gRPC + Protocol Buffers
- **Architecture**: MVVM with StateFlow

### Layers
1. **UI** - Jetpack Compose (ui/screens/)
2. **ViewModel** - State management (viewmodel/)
3. **Service** - GStreamer & gRPC (service/, grpc/)
4. **Data** - Models (data/)
5. **Native** - JNI wrapper (jni/)

### State Flow
```
IDLE → STARTING → STREAMING → STOPPING → IDLE
                          ↓
                        ERROR
```

## Configuration

### Defaults
- Host: 192.168.1.100
- Port: 5600
- Resolution: 1920x1080
- Framerate: 30 fps
- Bitrate: 2000 kbps

### Validation
- Width: 320-4608 pixels
- Height: 240-2592 pixels
- Framerate: 1-120 fps
- Port: 1024-65535

## Performance

### APK Size
- Debug: ~20MB
- Release: ~15MB

### Memory
- Base: ~50MB
- Streaming: ~100-150MB

### CPU
- Varies by resolution/framerate
- Lower settings = less CPU usage

## Git Setup

The following are gitignored:
- `gstreamer/` - Download separately (large SDK)
- `app/src/main/jniLibs/` - Generated by build_gstreamer.sh
- Build outputs

**First-time setup after clone:**
```bash
# 1. Download GStreamer SDK
# 2. Extract to gstreamer/ in project root
# 3. Run build script
./build_gstreamer.sh
# 4. Build app
./gradlew assembleDebug
```

## Known Limitations

- Software encoding (no Android hardware encoder integration)
- gRPC uses insecure channel (no TLS)
- Single target resolution at a time
- No mDNS discovery (unlike Pi version)

## Comparison with Pi TX

| Feature | Raspberry Pi | Android |
|---------|-------------|---------|
| Platform | Raspberry Pi OS | Android 7.0+ |
| Camera | libcamerasrc | ahcsrc |
| Encoder | v4l2h264enc (HW) | x264enc (SW) |
| Control | gRPC + Serial | gRPC + UI |
| Discovery | mDNS/Avahi | Manual IP |

## Contributing

1. Fork repository
2. Create feature branch
3. Follow Kotlin conventions
4. Test on physical device
5. Submit pull request

## References

- [GStreamer Android](https://gstreamer.freedesktop.org/documentation/installing/for-android-development.html)
- [gRPC Android](https://grpc.io/docs/platforms/android/)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Android NDK](https://developer.android.com/ndk/guides)

## License

[Your License Here]

---

**Version**: 1.0
**GStreamer**: 1.28.0
**Target**: Android 7.0+ (API 24+), arm64-v8a
**Last Updated**: 2026-02-02