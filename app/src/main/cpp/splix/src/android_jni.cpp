/*
 * Android JNI adapter. It takes the app's monochrome page bitmap, scales the
 * 300 dpi raster to the M2070 family's 600 dpi mode, and calls the SpliX/QPDL
 * renderer. SpliX portions are covered by the accompanying GPL-2.0 COPYING.
 */
#include <jni.h>
#include <android/bitmap.h>
#include <android/log.h>
#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <mutex>
#include <new>
#include "ppdfile.h"
#include "request.h"
#include "page.h"
#include "compress.h"
#include "qpdl.h"

#define LOG_TAG "CavoSpliX"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static std::mutex renderMutex;

static bool isDark(const AndroidBitmapInfo& info, const void *pixels, uint32_t x, uint32_t y) {
    const uint8_t *row = static_cast<const uint8_t *>(pixels) + y * info.stride;
    int r, g, b;
    if (info.format == ANDROID_BITMAP_FORMAT_RGB_565) {
        uint16_t p;
        memcpy(&p, row + x * 2, sizeof(p));
        r = ((p >> 11) & 31) * 255 / 31;
        g = ((p >> 5) & 63) * 255 / 63;
        b = (p & 31) * 255 / 31;
    } else {
        const uint8_t *p = row + x * 4;
        r = p[0]; g = p[1]; b = p[2];
    }
    return ((299 * r + 587 * g + 114 * b) / 1000) < 178;
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_it_cavo_stampa_SplixDriver_renderPageNative(JNIEnv *env, jclass, jobject bitmap,
                                                 jint paperId, jstring cacheDirectory) {
    std::lock_guard<std::mutex> guard(renderMutex);
    AndroidBitmapInfo info;
    if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS ||
        info.width == 0 || info.height == 0 ||
        (info.format != ANDROID_BITMAP_FORMAT_RGB_565 && info.format != ANDROID_BITMAP_FORMAT_RGBA_8888)) {
        LOGE("Unsupported or invalid Android bitmap");
        return nullptr;
    }

    void *pixels = nullptr;
    if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS || !pixels) {
        LOGE("Could not lock the page bitmap");
        return nullptr;
    }

    // The M2070 PPD uses the 600 dpi raster mode. Nearest-neighbour doubling
    // keeps the halftone bits crisp and avoids a second full-colour bitmap.
    const uint32_t scale = 2;
    const uint32_t width = ((info.width * scale + 7) / 8) * 8;
    const uint32_t height = info.height * scale;
    const uint32_t bytesPerRow = width / 8;
    const size_t rasterSize = static_cast<size_t>(bytesPerRow) * height;
    uint8_t *raster = new(std::nothrow) uint8_t[rasterSize];
    if (!raster) {
        AndroidBitmap_unlockPixels(env, bitmap);
        LOGE("Not enough memory for the SPL raster");
        return nullptr;
    }
    memset(raster, 0, rasterSize);
    for (uint32_t y = 0; y < info.height; ++y) {
        uint8_t *top = raster + static_cast<size_t>(y * 2) * bytesPerRow;
        uint8_t *bottom = top + bytesPerRow;
        for (uint32_t x = 0; x < info.width; ++x) {
            if (!isDark(info, pixels, x, y)) continue;
            const uint32_t x0 = x * 2;
            const uint8_t mask0 = static_cast<uint8_t>(0x80u >> (x0 & 7));
            const uint8_t mask1 = static_cast<uint8_t>(0x80u >> ((x0 + 1) & 7));
            top[x0 >> 3] |= mask0; top[(x0 + 1) >> 3] |= mask1;
            bottom[x0 >> 3] |= mask0; bottom[(x0 + 1) >> 3] |= mask1;
        }
    }
    AndroidBitmap_unlockPixels(env, bitmap);

    const char *cache = env->GetStringUTFChars(cacheDirectory, nullptr);
    if (!cache) { delete[] raster; return nullptr; }
    char path[1024];
    int pathLength = snprintf(path, sizeof(path), "%s/cavo-splix-XXXXXX", cache);
    env->ReleaseStringUTFChars(cacheDirectory, cache);
    if (pathLength <= 0 || static_cast<size_t>(pathLength) >= sizeof(path)) {
        delete[] raster; LOGE("Invalid temporary directory path"); return nullptr;
    }
    int tempFd = mkstemp(path);
    if (tempFd < 0) { delete[] raster; LOGE("Could not create SPL spool: %s", strerror(errno)); return nullptr; }
    unlink(path);
    FILE *tmp = fdopen(tempFd, "w+b");
    if (!tmp) { close(tempFd); delete[] raster; LOGE("Could not open SPL spool"); return nullptr; }

    int paper = paperId; // Maps to PPDFile::paperName: A4, Letter, Legal, A5, B5, Oficio.
    PPDFile ppd;
    ppd.setPaperType(paper);
    ppd.open(nullptr, nullptr, nullptr);
    Request request;
    if (!request.loadRequest(&ppd, "1", "Android", "Cavo print", 1)) {
        fclose(tmp); delete[] raster; LOGE("Could not initialize the M2070 SPL profile"); return nullptr;
    }

    Page page;
    page.setXResolution(600); page.setYResolution(600);
    page.setWidth(width); page.setHeight(height);
    page.setColorsNr(1); page.setPageNr(1); page.setCopiesNr(1);
    page.setCompression(0x11);
    page.setPlaneBuffer(0, raster);

    fflush(stdout);
    const int savedStdout = dup(STDOUT_FILENO);
    if (savedStdout < 0 || dup2(fileno(tmp), STDOUT_FILENO) < 0) {
        if (savedStdout >= 0) close(savedStdout);
        fclose(tmp); LOGE("Could not redirect SPL output"); return nullptr;
    }
    bool ok = request.printer()->sendPJLHeader(request, 0x11, 600, 600) &&
              compressPage(request, &page) && renderPage(request, &page, false) &&
              request.printer()->sendPJLFooter(request);
    fflush(stdout);
    dup2(savedStdout, STDOUT_FILENO);
    close(savedStdout);

    jbyteArray output = nullptr;
    if (ok && fseek(tmp, 0, SEEK_END) == 0) {
        long length = ftell(tmp);
        if (length > 0 && length <= 64 * 1024 * 1024 && fseek(tmp, 0, SEEK_SET) == 0) {
            jbyte *bytes = new(std::nothrow) jbyte[static_cast<size_t>(length)];
            if (bytes && fread(bytes, 1, static_cast<size_t>(length), tmp) == static_cast<size_t>(length)) {
                output = env->NewByteArray(static_cast<jsize>(length));
                if (output) env->SetByteArrayRegion(output, 0, static_cast<jsize>(length), bytes);
            }
            delete[] bytes;
        } else {
            LOGE("SPL output has an invalid size (%ld)", length);
        }
    } else {
        LOGE("SpliX failed while encoding the page");
    }
    fclose(tmp);
    return output;
}
