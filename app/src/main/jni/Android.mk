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

# Build our JNI wrapper that uses the prebuilt gstreamer_android
include $(CLEAR_VARS)

LOCAL_MODULE := f1sh-camera-tx
LOCAL_SRC_FILES := gstreamer_jni.cpp
LOCAL_C_INCLUDES := $(GSTREAMER_ROOT)/include/gstreamer-1.0 \
                    $(GSTREAMER_ROOT)/include/glib-2.0 \
                    $(GSTREAMER_ROOT)/lib/glib-2.0/include

# Link against the prebuilt gstreamer_android.so from jniLibs
LOCAL_SHARED_LIBRARIES := gstreamer_android

LOCAL_LDLIBS := -llog -landroid

include $(BUILD_SHARED_LIBRARY)

# Import the prebuilt gstreamer_android library
include $(CLEAR_VARS)
LOCAL_MODULE := gstreamer_android
LOCAL_SRC_FILES := ../jniLibs/$(TARGET_ARCH_ABI)/libgstreamer_android.so
include $(PREBUILT_SHARED_LIBRARY)
