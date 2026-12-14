cmake_minimum_required(VERSION 3.22.1)
project(cavo_splix LANGUAGES CXX)

add_library(cavo_splix SHARED
    splix/src/android_jni.cpp
    splix/src/ppdfile.cpp
    splix/src/request.cpp
    splix/src/printer.cpp
    splix/src/qpdl.cpp
    splix/src/compress.cpp
    splix/src/algorithm.cpp
    splix/src/page.cpp
    splix/src/colors.cpp
    splix/src/band.cpp
    splix/src/bandplane.cpp
    splix/src/algo0x0d.cpp
    splix/src/algo0x0e.cpp
    splix/src/algo0x11.cpp
)

target_include_directories(cavo_splix PRIVATE splix/include)
target_compile_features(cavo_splix PRIVATE cxx_std_17)
target_compile_definitions(cavo_splix PRIVATE DISABLE_THREADS DISABLE_JBIG DISABLE_BLACKOPTIM)
target_compile_options(cavo_splix PRIVATE -Wall -Wextra -Wno-unused-parameter -Wno-format-security)
target_link_libraries(cavo_splix PRIVATE jnigraphics log)
