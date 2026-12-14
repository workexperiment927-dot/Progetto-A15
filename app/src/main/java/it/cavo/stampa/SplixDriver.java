package it.cavo.stampa;

import android.graphics.Bitmap;

/** Native SpliX/QPDL bridge for Samsung SL-M2070 family. */
final class SplixDriver {
    static {
        System.loadLibrary("cavo_splix");
    }

    private SplixDriver() { }

    /** Returns one complete SPL/QPDL page job, or null if encoding fails. */
    static native byte[] renderPageNative(Bitmap page, int paperId, String cacheDirectory);
}
