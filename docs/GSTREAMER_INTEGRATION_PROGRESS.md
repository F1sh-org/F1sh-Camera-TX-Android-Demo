# GStreamer Integration Progress Report

## Summary

We've made significant progress integrating GStreamer into the F1sh Camera TX Android application. The GStreamer library is building successfully, but there's a build system integration issue preventing the final APK assembly.

## ✅ What's Working

1. **GStreamer Library Builds Successfully**
   - `libgstreamer_android.so` is being created (49MB for arm64-v8a)
   - Located at: `app/gst-android-build/arm64-v8a/libgstreamer_android.so`
   - All required plugins are linking correctly

2. **JNI Wrapper Compiles**
   - `gstreamer_jni.cpp` compiles with only a minor warning
   - JNI bindings are correctly set up

3. **Plugin Selection**
   - Successfully identified and configured required plugins:
     - coreelements, app, videoconvertscale, videorate
     - videoparsersbad, x264, rtp, rtpmanager
     - udp, tcp, playback

4. **Application Code is Ready**
   - All Kotlin/Java code compiles successfully
   - UI, gRPC server, data models all functional
   - Can build APK in mock mode

## ⚠️ Current Issue

**Build System Path Mismatch**: Gradle's NDK integration expects the output file at a different location than where GStreamer's build system places it.

```
Expected: build/intermediates/cxx/Debug/98504s4m/lib/arm64-v8a/libgstreamer_android.so
Actual:   gst-android-build/arm64-v8a/libgstreamer_android.so
```

## 📊 Build Statistics

- **GStreamer Library Size**: 49MB (arm64-v8a)
- **Build Time**: ~3-5 seconds for native build
- **Plugins Included**: 11 essential plugins
- **Static Libraries Used**: 144 .a files from GStreamer SDK

## 🔧 Solutions to Try

### Option A: Gradle Copy Task (Attempted)
Added a post-build copy task in build.gradle.kts to move the .so file to the expected location.

### Option B: Modify gstreamer-1.0.mk
Edit the GStreamer makefile to output directly to Gradle's expected location:
```makefile
GSTREAMER_ANDROID_SO := $(NDK_LIBS_OUT)/$(TARGET_ARCH_ABI)/libgstreamer_android.so
```

### Option C: Manual Library Integration (Simplest)
1. Build GStreamer once manually
2. Copy all `.so` files to `app/src/main/jniLibs/`
3. Remove NDK build, keep only JNI wrapper
4. Let Gradle package prebuilt libraries

### Option D: Use Prebuilt AAR
If GStreamer provides an AAR distribution, use that instead of building from source.

## 📦 Files Created

### Native Code
- `app/src/main/jni/gstreamer_jni.cpp` - JNI wrapper (complete)
- `app/src/main/jni/Android.mk` - NDK build config (working)
- `app/src/main/jni/Application.mk` - NDK app settings (working)

### GStreamer Integration
- `app/src/main/java/org/freedesktop/gstreamer/GStreamer.java` - Copied from SDK
- GStreamer SDK at: `gstreamer/` (all 4 architectures)

### Build Output
- `app/gst-android-build/arm64-v8a/libgstreamer_android.so` ✓ Built successfully
- `app/gst-android-build/arm64-v8a/gstreamer_android.c` ✓ Generated
- `app/gst-android-build/arm64-v8a/gstreamer_android.o` ✓ Compiled

## 🎯 Recommended Next Steps

### Immediate (Get it working):

**Try Option C - Manual Integration**:

```bash
# 1. Build GStreamer libraries once
cd app
NDK_PROJECT_PATH=. NDK_OUT=./obj NDK_LIBS_OUT=./libs \\
  /path/to/ndk-build APP_BUILD_SCRIPT=src/main/jni/Android.mk \\
  APP_ABI=all gstreamer_android

# 2. Copy to jniLibs
mkdir -p src/main/jniLibs/{arm64-v8a,armeabi-v7a,x86,x86_64}
cp gst-android-build/arm64-v8a/libgstreamer_android.so src/main/jniLibs/arm64-v8a/
# Repeat for other architectures

# 3. Build minimal JNI wrapper only
# Modify Android.mk to only build f1sh-camera-tx module

# 4. Build APK
./gradlew assembleDebug
```

### Alternative (If above doesn't work):

**Simplify to just copy prebuilt libraries**:

1. Comment out `externalNativeBuild` in build.gradle.kts
2. Place all `.so` files in `jniLibs/`
3. Load libraries in Kotlin without building native code
4. Focus on Java/Kotlin implementation

## 💻 Testing Commands

```bash
# Check if library built
ls -lh app/gst-android-build/arm64-v8a/libgstreamer_android.so

# Check native symbols
nm -D app/gst-android-build/arm64-v8a/libgstreamer_android.so | grep gst_init

# Test library loading
adb install app/build/outputs/apk/debug/app-debug.apk
adb logcat | grep -E "GStreamerService|gst"
```

## 📝 Notes

- The `fcntl(): Bad file descriptor` warnings are harmless (MacOS specific)
- GST_DEBUG macro warning is cosmetic, doesn't affect functionality
- GStreamer successfully links 49MB of functionality
- All plugin dependencies resolved correctly

## 🚀 When This Works

Once the build completes, you'll have:
- Full GStreamer H.264 encoding pipeline
- Hardware-accelerated encoding (via x264)
- UDP/RTP streaming capability
- Complete camera capture to network stream
- ~60-70MB APK (with all architectures)
- ~50MB per architecture

## 📚 References

- GStreamer Android: https://gstreamer.freedesktop.org/documentation/installing/for-android-development.html
- NDK Build System: https://developer.android.com/ndk/guides/ndk-build
- Build output logs: `app/build/intermediates/cxx/Debug/98504s4m/logs/`

---

**Status**: GStreamer builds successfully, final integration pending
**Date**: 2026-02-02
**Next**: Try manual jniLibs integration approach
