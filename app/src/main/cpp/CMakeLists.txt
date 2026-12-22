cmake_minimum_required(VERSION 3.22.1)
project(retrevni_jpeg LANGUAGES C CXX)

include(ExternalProject)

set(LJT_PREFIX "${CMAKE_CURRENT_BINARY_DIR}/libjpegturbo_ext")
set(LJT_INSTALL_DIR "${LJT_PREFIX}/install")
set(LJT_LIB "${LJT_INSTALL_DIR}/lib/libturbojpeg.a")
set(LJT_INCLUDE_DIR "${LJT_INSTALL_DIR}/include")

# Ensure include dir exists at configure time for IMPORTED target validation
file(MAKE_DIRECTORY "${LJT_INCLUDE_DIR}")

ExternalProject_Add(
    libjpegturbo_ext
    PREFIX "${LJT_PREFIX}"
    URL "https://github.com/libjpeg-turbo/libjpeg-turbo/archive/refs/tags/3.1.0.tar.gz"
    CMAKE_GENERATOR "${CMAKE_GENERATOR}"
    CMAKE_ARGS
        "-DCMAKE_TOOLCHAIN_FILE=${CMAKE_TOOLCHAIN_FILE}"
        "-DCMAKE_MAKE_PROGRAM=${CMAKE_MAKE_PROGRAM}"
        "-DANDROID_ABI=${ANDROID_ABI}"
        "-DANDROID_PLATFORM=${ANDROID_PLATFORM}"
        "-DANDROID_NDK=${ANDROID_NDK}"
        "-DANDROID_STL=${ANDROID_STL}"
        "-DCMAKE_BUILD_TYPE=Release"
        "-DCMAKE_INSTALL_PREFIX=${LJT_INSTALL_DIR}"
        "-DCMAKE_INSTALL_LIBDIR=lib"
        "-DENABLE_SHARED=OFF"
        "-DENABLE_STATIC=ON"
        "-DWITH_TURBOJPEG=ON"
        "-DWITH_SIMD=OFF"
        "-DWITH_JAVA=OFF"
        "-DWITH_TOOLS=OFF"
        "-DWITH_12BIT=OFF"
    BUILD_BYPRODUCTS "${LJT_LIB}"
)

add_library(turbojpeg_imported STATIC IMPORTED GLOBAL)
set_target_properties(turbojpeg_imported PROPERTIES
    IMPORTED_LOCATION "${LJT_LIB}"
    INTERFACE_INCLUDE_DIRECTORIES "${LJT_INCLUDE_DIR}"
)
add_dependencies(turbojpeg_imported libjpegturbo_ext)

add_library(retrevni_jpeg SHARED
    jpeg_lossless_jni.cpp
)

target_link_libraries(retrevni_jpeg PRIVATE
    turbojpeg_imported
    log
)

target_compile_features(retrevni_jpeg PRIVATE cxx_std_17)
