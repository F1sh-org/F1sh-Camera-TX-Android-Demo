# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

F1sh Camera TX Android is a camera streaming application that transmits device camera feed over UDP using GStreamer with H.264 encoding. It replicates the functionality of the Raspberry Pi-based F1sh-Camera-TX project for Android devices.

**Key Capability**: Two operational modes - Manual (UI-based configuration) and Remote (gRPC API control on port 50051).

## Build Commands

### Standard Build
```bash
./gradlew assembleDebug           # Build debug APK
./gradlew assembleRelease         # Build release APK
./gradlew installDebug            # Build and install on connected device
./gradlew clean assembleDebug     # Clean build
```

### Testing & Debugging
```bash
adb logcat -s GStreamerService F1shCameraServiceImpl CameraViewModel  # View app logs
adb logcat | grep -E "F1shCameraTX-JNI|GStreamerService"              # GStreamer logs
adb install -r app/build/outputs/apk/debug/app-debug.apk             # Manual install
```

### gRPC Testing (Emulator)
```bash
# Setup port forwarding (emulator only)
adb forward tcp:50051 tcp:50051

# Test gRPC endpoints (must use proto file - reflection not available with protobuf-lite)
grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto \
  -plaintext localhost:50051 f1sh_camera.F1shCameraService/Health

# Update configuration
grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto \
  -plaintext -d '{"host": "192.168.1.100", "port": 5600, "camera_id": "1", "width": 1280, "height": 720, "framerate": 30}' \
  localhost:50051 f1sh_camera.F1shCameraService/UpdateConfig
```

### Native Build (GStreamer)
```bash
# GStreamer library is prebuilt and located in app/src/main/jniLibs/arm64-v8a/
# JNI wrapper builds automatically via externalNativeBuild in build.gradle.kts
# To rebuild GStreamer (if needed):
cd app
NDK_PROJECT_PATH=. NDK_OUT=./obj NDK_LIBS_OUT=./build-output \
  $ANDROID_SDK/ndk/27.0.12077973/ndk-build \
  APP_BUILD_SCRIPT=src/main/jni/build_gstreamer.mk \
  APP_ABI=arm64-v8a gstreamer_android
```

## Architecture

### Layer Structure
1. **UI Layer** (Jetpack Compose) → `ui/screens/` - ModeSelection, ManualMode, RemoteMode
2. **ViewModel Layer** → `viewmodel/CameraViewModel.kt` - Manages app state via StateFlow
3. **Service Layer**:
   - `GStreamerService.kt` - Native GStreamer pipeline management
   - `GrpcServerManager.kt` - gRPC server lifecycle
4. **Data Layer** → `data/` - Models (CameraConfig, StreamStats, StreamMode)
5. **gRPC Layer** → `grpc/F1shCameraServiceImpl.kt` - API implementation

### Key Architectural Patterns

**State Management**:
- Uses Kotlin StateFlow for reactive state
- CameraViewModel owns GStreamerService and GrpcServerManager instances
- All state changes flow through ViewModel to UI via `collectAsStateWithLifecycle()`

**Mode Switching**:
- `StreamMode.MANUAL` - Direct UI control, no gRPC server
- `StreamMode.REMOTE` - gRPC server active, controlled externally
- Switching modes stops active streams and server if needed

**Native Integration**:
- GStreamer accessed via JNI (`app/src/main/jni/gstreamer_jni.cpp`)
- Pipeline lifecycle: String description → `gst_parse_launch()` → `GST_STATE_PLAYING` → handle returned
- Native methods: `nativeStartPipeline()` returns Long handle, `nativeStopPipeline()` accepts handle
- Safe wrappers (`safeNativeStartPipeline`) catch UnsatisfiedLinkError for graceful degradation

## GStreamer Pipeline

**Current Pipeline** (in `GStreamerService.buildPipeline()`):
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

**Plugin Requirements**:
- `ahcsrc` - Android Hardware Camera (from androidmedia plugin)
- `videoconvertscale` - Color space conversion and scaling
- `x264enc` - H.264 software encoder
- `videoparsersbad` - Contains h264parse
- `rtpmanager` - Contains rtph264pay
- `udp` - Contains udpsink

**Plugin Configuration**: Defined in `app/src/main/jni/build_gstreamer.mk` as `GSTREAMER_PLUGINS`

## gRPC API

**Service Definition**: `app/src/main/proto/f1sh_camera.proto`

**Implementation**: `grpc/F1shCameraServiceImpl.kt` extends `F1shCameraServiceGrpcKt.F1shCameraServiceCoroutineImplBase()`

**Important Notes**:
- Uses protobuf-lite (no reflection support)
- Must use `Grpc.newServerBuilderForPort()` with `InsecureServerCredentials.create()` (not `ServerBuilder.forPort()`)
- grpcurl requires explicit proto file: `-import-path app/src/main/proto -proto f1sh_camera.proto`
- Port 50051 (standard gRPC)

**Data Model Mapping**:
- Proto `CameraConfig` → Kotlin `com.steamforvietnam.f1shcameratxandroiddemo.data.CameraConfig`
- Proto message builders use Java API: `.newBuilder().setField().build()`
- Kotlin data classes are separate from generated proto classes

## Native Libraries

### Required Libraries (in jniLibs/)
- `libgstreamer_android.so` - 51MB GStreamer core + plugins
- `libf1sh-camera-tx.so` - 8KB JNI wrapper
- `libc++_shared.so` - 1.3MB C++ runtime (required by GStreamer)

### Build Configuration
- **Target ABI**: arm64-v8a only (defined in `app/build.gradle.kts` and `Application.mk`)
- **NDK Version**: 27.0.12077973
- **STL**: c++_shared
- **GStreamer Location**: `gstreamer/` in project root (armv7, arm64, x86, x86_64)

### JNI Method Signatures
```cpp
JNIEXPORT jlong JNICALL
Java_com_steamforvietnam_f1shcameratxandroiddemo_service_GStreamerService_nativeStartPipeline(
    JNIEnv *env, jobject thiz, jstring pipeline_desc);

JNIEXPORT void JNICALL
Java_com_steamforvietnam_f1shcameratxandroiddemo_service_GStreamerService_nativeStopPipeline(
    JNIEnv *env, jobject thiz, jlong handle);
```

## Important Implementation Details

### Camera ID Mapping
- Android Camera2 API returns camera IDs as strings ("0", "1", "10", etc.)
- Front camera typically "1", Back camera typically "0" or "10" (device-dependent)
- GStreamerService.getAvailableCameras() uses CameraManager to enumerate

### Configuration Validation
```kotlin
CameraConfig.validate():
  - host.isNotBlank()
  - port in 1024..65535
  - width in 320..4608
  - height in 240..2592
  - framerate in 1..120
```

### State Flow
```
IDLE → STARTING → STREAMING → STOPPING → IDLE
                          ↓
                        ERROR
```

### Error Handling
- Native library loading failures logged but don't crash app (catch `UnsatisfiedLinkError`)
- gRPC uses try-catch with detailed error messages in responses
- Pipeline failures return success=false with message field

## Testing on Emulator vs Physical Device

### Emulator Specifics
- Network: 10.0.2.16 (NAT'd, requires `adb forward` for gRPC)
- Camera IDs: Virtual cameras (Front: "1", Back: "10")
- GStreamer pipeline creates but video may not stream properly

### Physical Device
- Direct network access (device IP on Wi-Fi)
- Real camera hardware
- Better for actual streaming verification
- Find device IP: `adb shell ip addr show wlan0 | grep "inet "`

## Protocol Buffers

**Generation**: Automatic via protobuf Gradle plugin

**Generated Code Location**: `app/build/generated/source/proto/debug/`

**Important**: Uses protobuf-lite (smaller binary, no reflection)
- Cannot use `grpcurl` without explicit proto file
- Cannot use `ServerBuilder.forPort()` (use `Grpc.newServerBuilderForPort()`)

## Common Issues

### "UnsatisfiedLinkError: No implementation found"
- Native libraries not in APK or wrong ABI
- Check: `unzip -l app/build/outputs/apk/debug/app-debug.apk | grep libgstreamer`
- Fix: Verify jniLibs/arm64-v8a/ contains all .so files

### "library libc++_shared.so not found"
- Missing C++ runtime
- Fix: Copy from NDK: `$ANDROID_SDK/ndk/VERSION/toolchains/llvm/prebuilt/darwin-x86_64/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so`

### "Use Grpc.newServerBuilderForPort() instead"
- Using wrong gRPC server builder API
- Fix: Use `io.grpc.Grpc.newServerBuilderForPort(port, io.grpc.InsecureServerCredentials.create())`

### gRPC reflection not working
- Expected behavior with protobuf-lite
- Always use: `grpcurl -import-path app/src/main/proto -proto f1sh_camera.proto ...`

## File Locations

### Core Implementation
- `service/GStreamerService.kt` - Pipeline management (200+ lines)
- `grpc/F1shCameraServiceImpl.kt` - gRPC API endpoints
- `viewmodel/CameraViewModel.kt` - Application state coordination
- `MainActivity.kt` - Compose UI entry point with permission handling

### Native Code
- `jni/gstreamer_jni.cpp` - JNI wrapper for GStreamer
- `jni/Android.mk` - NDK build config (uses prebuilt libgstreamer_android.so)
- `jni/Application.mk` - NDK app settings (arm64-v8a, c++_shared)

### Configuration
- `proto/f1sh_camera.proto` - gRPC service definition
- `build.gradle.kts` - Gradle build config with protobuf and NDK setup
- `AndroidManifest.xml` - Permissions: CAMERA, INTERNET, ACCESS_NETWORK_STATE

## References

- Original TX: `docs/legacy/TX/CLAUDE.md` - Raspberry Pi implementation details
- Current Status: `STATUS.md` - Latest integration state
- GStreamer Setup: `docs/GSTREAMER_SETUP.md` - Native integration guide

---

**Version**: 1.0
**GStreamer**: 1.28.0
**Target**: Android 7.0+ (API 24+), arm64-v8a
**Last Updated**: 2026-02-02
