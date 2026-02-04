#!/bin/bash

# Script to build GStreamer Android library with required plugins
# Run this from the project root directory

set -e

# Detect ANDROID_SDK_ROOT from environment or common locations
if [ -z "$ANDROID_SDK_ROOT" ]; then
    if [ -d "$HOME/Library/Android/sdk" ]; then
        # macOS default location
        ANDROID_SDK_ROOT="$HOME/Library/Android/sdk"
    elif [ -d "$HOME/Android/Sdk" ]; then
        # Linux default location
        ANDROID_SDK_ROOT="$HOME/Android/Sdk"
    else
        echo "Error: ANDROID_SDK_ROOT not set and SDK not found in default locations"
        echo "Please set ANDROID_SDK_ROOT environment variable or install Android SDK"
        echo "Example: export ANDROID_SDK_ROOT=\$HOME/Library/Android/sdk"
        exit 1
    fi
fi

# Detect NDK version (use highest version available)
NDK_VERSION="27.0.12077973"
if [ ! -d "$ANDROID_SDK_ROOT/ndk/$NDK_VERSION" ]; then
    # Try to find any NDK version
    NDK_VERSION=$(ls -1 "$ANDROID_SDK_ROOT/ndk" | sort -V | tail -1)
    if [ -z "$NDK_VERSION" ]; then
        echo "Error: NDK not found in $ANDROID_SDK_ROOT/ndk"
        echo "Please install NDK via Android Studio SDK Manager"
        exit 1
    fi
    echo "Using NDK version: $NDK_VERSION"
fi

NDK_BUILD="$ANDROID_SDK_ROOT/ndk/$NDK_VERSION/ndk-build"
PROJECT_ROOT="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$PROJECT_ROOT/app"

if [ ! -f "$NDK_BUILD" ]; then
    echo "Error: ndk-build not found at $NDK_BUILD"
    exit 1
fi

if [ ! -d "$APP_DIR" ]; then
    echo "Error: app directory not found at $APP_DIR"
    exit 1
fi

cd "$APP_DIR"

echo "Building GStreamer for Android..."
echo "Project root: $PROJECT_ROOT"
echo "App directory: $APP_DIR"
echo "NDK build: $NDK_BUILD"
echo "This will build libgstreamer_android.so with required plugins"

# Build for arm64-v8a
echo "Building for arm64-v8a..."
NDK_PROJECT_PATH=. \
NDK_OUT=./obj \
NDK_LIBS_OUT=./build-output \
"$NDK_BUILD" \
  APP_BUILD_SCRIPT=src/main/jni/build_gstreamer.mk \
  NDK_APPLICATION_MK=src/main/jni/Application.mk \
  APP_ABI=arm64-v8a \
  APP_PLATFORM=android-24 \
  gstreamer_android

# Copy to jniLibs
echo "Copying libraries to jniLibs..."
mkdir -p src/main/jniLibs/arm64-v8a
cp build-output/arm64-v8a/libgstreamer_android.so src/main/jniLibs/arm64-v8a/

# Detect host architecture for C++ runtime
if [ "$(uname)" = "Darwin" ]; then
    if [ "$(uname -m)" = "arm64" ]; then
        HOST_ARCH="darwin-aarch64"
    else
        HOST_ARCH="darwin-x86_64"
    fi
elif [ "$(uname)" = "Linux" ]; then
    HOST_ARCH="linux-x86_64"
else
    echo "Error: Unsupported host OS: $(uname)"
    exit 1
fi

# Copy C++ runtime
LIBCPP_PATH="$ANDROID_SDK_ROOT/ndk/$NDK_VERSION/toolchains/llvm/prebuilt/$HOST_ARCH/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so"
if [ ! -f "$LIBCPP_PATH" ]; then
    echo "Error: libc++_shared.so not found at $LIBCPP_PATH"
    exit 1
fi

cp "$LIBCPP_PATH" src/main/jniLibs/arm64-v8a/

echo "Done! GStreamer library is ready at:"
echo "  src/main/jniLibs/arm64-v8a/libgstreamer_android.so"
echo ""
echo "Size:"
ls -lh src/main/jniLibs/arm64-v8a/libgstreamer_android.so
echo ""
echo "Now run: ./gradlew assembleDebug"