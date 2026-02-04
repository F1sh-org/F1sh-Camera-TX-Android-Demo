#include <jni.h>
#include <android/log.h>
#include <gst/gst.h>
#include <string.h>

#define TAG "F1shCameraTX-JNI"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

typedef struct _CustomData {
    GstElement *pipeline;
    GstBus *bus;
} CustomData;

static bool gst_initialized = false;

extern "C" {

/**
 * Initialize GStreamer - must be called before any pipeline operations
 */
static void ensure_gst_initialized() {
    if (!gst_initialized) {
        LOGD("Initializing GStreamer...");
        GError *error = NULL;
        if (!gst_init_check(NULL, NULL, &error)) {
            LOGE("Failed to initialize GStreamer: %s", error ? error->message : "unknown error");
            if (error) g_error_free(error);
            return;
        }
        gst_initialized = true;
        LOGI("GStreamer initialized successfully");

        // Log GStreamer version
        guint major, minor, micro, nano;
        gst_version(&major, &minor, &micro, &nano);
        LOGI("GStreamer version: %u.%u.%u.%u", major, minor, micro, nano);
    }
}

/**
 * Create and start GStreamer pipeline
 * Returns: Pipeline handle (pointer) as jlong, or 0 on failure
 */
JNIEXPORT jlong JNICALL
Java_com_steamforvietnam_f1shcameratxandroiddemo_service_GStreamerService_nativeStartPipeline(
        JNIEnv *env, jobject thiz, jstring pipeline_desc) {

    ensure_gst_initialized();

    const char *pipeline_str = env->GetStringUTFChars(pipeline_desc, NULL);
    LOGD("Starting pipeline: %s", pipeline_str);

    GError *error = NULL;
    GstElement *pipeline = gst_parse_launch(pipeline_str, &error);

    env->ReleaseStringUTFChars(pipeline_desc, pipeline_str);

    if (!pipeline) {
        LOGE("Failed to create pipeline: %s", error ? error->message : "unknown error");
        if (error) {
            LOGE("Error details: %s", error->message);
            g_error_free(error);
        }
        return 0;
    }

    LOGI("Pipeline created successfully");

    // Get bus for error monitoring
    GstBus *bus = gst_element_get_bus(pipeline);

    // Set pipeline to PLAYING state
    GstStateChangeReturn ret = gst_element_set_state(pipeline, GST_STATE_PLAYING);
    if (ret == GST_STATE_CHANGE_FAILURE) {
        LOGE("Failed to set pipeline to PLAYING state");

        // Check for error messages on the bus
        GstMessage *msg = gst_bus_pop_filtered(bus, (GstMessageType)(GST_MESSAGE_ERROR | GST_MESSAGE_WARNING));
        if (msg != NULL) {
            GError *err;
            gchar *debug_info;

            if (GST_MESSAGE_TYPE(msg) == GST_MESSAGE_ERROR) {
                gst_message_parse_error(msg, &err, &debug_info);
                LOGE("Pipeline error: %s", err->message);
                LOGE("Debug info: %s", debug_info ? debug_info : "none");
                g_clear_error(&err);
                g_free(debug_info);
            }
            gst_message_unref(msg);
        }

        gst_object_unref(bus);
        gst_object_unref(pipeline);
        return 0;
    }

    gst_object_unref(bus);
    LOGI("Pipeline set to PLAYING state (ret=%d)", ret);
    return reinterpret_cast<jlong>(pipeline);
}

/**
 * Stop and destroy GStreamer pipeline
 */
JNIEXPORT void JNICALL
Java_com_steamforvietnam_f1shcameratxandroiddemo_service_GStreamerService_nativeStopPipeline(
        JNIEnv *env, jobject thiz, jlong handle) {

    if (handle == 0) {
        LOGD("Invalid pipeline handle");
        return;
    }

    GstElement *pipeline = reinterpret_cast<GstElement *>(handle);
    LOGD("Stopping pipeline");

    // Set to NULL state
    gst_element_set_state(pipeline, GST_STATE_NULL);

    // Unref the pipeline
    gst_object_unref(pipeline);

    LOGI("Pipeline stopped and destroyed");
}

} // extern "C"
