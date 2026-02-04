LOCAL_PATH := $(call my-dir)

# GStreamer configuration
GSTREAMER_ROOT_ANDROID := $(LOCAL_PATH)/../../../../gstreamer

ifeq ($(TARGET_ARCH_ABI),armeabi-v7a)
  GSTREAMER_ROOT := $(GSTREAMER_ROOT_ANDROID)/armv7
else ifeq ($(TARGET_ARCH_ABI),arm64-v8a)
  GSTREAMER_ROOT := $(GSTREAMER_ROOT_ANDROID)/arm64
else ifeq ($(TARGET_ARCH_ABI),x86)
  GSTREAMER_ROOT := $(GSTREAMER_ROOT_ANDROID)/x86
else ifeq ($(TARGET_ARCH_ABI),x86_64)
  GSTREAMER_ROOT := $(GSTREAMER_ROOT_ANDROID)/x86_64
else
  $(error Unsupported ABI: $(TARGET_ARCH_ABI))
endif

GSTREAMER_NDK_BUILD_PATH := $(GSTREAMER_ROOT)/share/gst-android/ndk-build
GSTREAMER_JAVA_SRC_DIR := src/main/java

# Include GStreamer plugins
include $(GSTREAMER_NDK_BUILD_PATH)/plugins.mk

# Complete plugin set for H.264 streaming with Android camera
GSTREAMER_PLUGINS := coreelements \
                     app \
                     videoconvertscale \
                     videorate \
                     videoparsersbad \
                     x264 \
                     rtp \
                     rtpmanager \
                     udp \
                     tcp \
                     playback \
                     androidmedia \
                     videotestsrc

GSTREAMER_EXTRA_DEPS := gstreamer-video-1.0 gstreamer-app-1.0

# Build gstreamer_android shared library
include $(GSTREAMER_NDK_BUILD_PATH)/gstreamer-1.0.mk
