# SpliX attribution and Android port notes

This directory contains the SpliX printer driver, copyright its upstream authors and contributors listed in `AUTHORS`, used under GNU GPL version 2.0 only. Upstream: https://github.com/OpenPrinting/splix. Vendored from commit `5e1d28fdf03b27bac2fe01f0f8bdab8be1b8e516` (SpliX 2.0.2 development tree, 2026-12-12).

The upstream SpliX source files retain their own copyright and notices. Cavo-specific changes/additions are:

- `src/ppdfile.cpp` and `include/ppdfile.h`: fixed-profile Android PPD adapter for the Samsung SL-M2070 family; removes runtime CUPS PPD parsing.
- `src/android_jni.cpp`: Android bitmap-to-raster and JNI spool adapter.
- The original CUPS raster input path is not included; pages are passed in from the Android app.

The native driver and these derivative adapters are GPL-2.0-only. The Android app and combined project are distributed under GPL-2.0-only as stated in the repository root `LICENSE`, so the bundled JNI driver can be used without mixing incompatible project licenses. The complete source corresponding to the native library is included here.
