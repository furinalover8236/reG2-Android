cmake_minimum_required(VERSION 3.20)
project(gta2_port C CXX)

if(NOT ANDROID)
    message(FATAL_ERROR "This fork builds only as part of the Android application in android/.")
endif()

set(ROOT ${CMAKE_CURRENT_LIST_DIR}/..)

set(GTA2_VERSION "0.1.0-dev" CACHE STRING "reG2's version")
if(NOT GTA2_VERSION MATCHES "^([0-9]+)\\.([0-9]+)\\.([0-9]+)")
    message(FATAL_ERROR "GTA2_VERSION ${GTA2_VERSION} does not start with x.y.z")
endif()
set(version_base ${CMAKE_MATCH_1}.${CMAKE_MATCH_2}.${CMAKE_MATCH_3})
set(version_rc ${CMAKE_MATCH_1},${CMAKE_MATCH_2},${CMAKE_MATCH_3},0)
set(app_id io.github.furinalover8236.reg2)
file(CONFIGURE OUTPUT reg2_version.h CONTENT "#define GTA2_VERSION \"${GTA2_VERSION}\"
#define GTA2_VERSION_RC ${version_rc}
#define GTA2_APP_ID \"${app_id}\"
")
include_directories(${CMAKE_CURRENT_BINARY_DIR})

# NDK r27's clang has no #embed yet; generate the same comma-separated bytes at configure time.
foreach(asset welcome_classic.png welcome_enhanced.png reg2_256.png prompts_colour.png)
    set(asset_path ${CMAKE_CURRENT_LIST_DIR}/resources/${asset})
    set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS ${asset_path})
    file(READ ${asset_path} asset_hex HEX)
    string(REGEX REPLACE "(..)" "0x\\1," asset_hex "${asset_hex}")
    file(CONFIGURE OUTPUT ${CMAKE_CURRENT_BINARY_DIR}/gta2_embed/${asset}.inc CONTENT "${asset_hex}")
endforeach()

# Keep using the reconstructed VC6 source list so Android receives game-source additions too.
file(READ ${ROOT}/CMakeLists.txt top)
string(REGEX MATCH "set\\(gta2_lib_src\n([^)]*)\\)" _ "${top}")
string(REGEX MATCHALL "Source/[^\n ]+\\.cpp" lib_src "${CMAKE_MATCH_1}")
list(REMOVE_ITEM lib_src Source/ImGuiDebug.cpp)
list(TRANSFORM lib_src PREPEND ${ROOT}/)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

option(GTA2_WARN_SHORTEN "Only clang's -Wshorten-64-to-32 warnings, instead of none" OFF)
set(warning_flags -w)
if(GTA2_WARN_SHORTEN)
    set(warning_flags -Wno-everything -Wshorten-64-to-32)
endif()
# The game relies on VC6-era undefined behaviour; clang must not optimise on it.
add_compile_options(
    -fms-extensions -fasm-blocks -fshort-wchar -fsigned-char
    -fno-strict-aliasing -fwrapv -ftrivial-auto-var-init=zero -fno-delete-null-pointer-checks -fno-autolink ${warning_flags}
    -Wno-address-of-temporary -Wno-c++11-narrowing)
add_compile_definitions(_CRT_SECURE_NO_WARNINGS _CRT_NON_CONFORMING_SWPRINTFS GTA2_PORT)

# The OpenGL ES renderer: portable, no Windows headers.
file(GLOB renderer_src ${CMAKE_CURRENT_LIST_DIR}/renderer/*.cpp)
add_library(gta2gl STATIC ${renderer_src})
target_link_libraries(gta2gl PRIVATE SDL3::SDL3)

# Android's Java launcher imports an installed PC data/ folder through the Storage Access Framework.
add_library(gta2setup STATIC setup/setup_android.cpp)
target_link_libraries(gta2setup PRIVATE SDL3::SDL3)
target_compile_options(gta2setup PRIVATE -fno-short-wchar)

# The Bink 1 decoder for the movies, vendored unmodified: its warnings stay off.
file(GLOB libbink_src ${CMAKE_CURRENT_LIST_DIR}/3rdParty/libbink/*.c)
add_library(bink STATIC ${libbink_src})
set_target_properties(bink PROPERTIES C_STANDARD 99 C_STANDARD_REQUIRED ON)
target_compile_options(bink PRIVATE -w)
target_link_libraries(bink PRIVATE m)

set(compat ${CMAKE_CURRENT_LIST_DIR}/compat)
set(compat_src bink crt cursor dinput dll guids kernel log main miles mouse pad miles3d registry test_input video_port window kernel_posix wstr)
list(TRANSFORM compat_src PREPEND ${compat}/src/)
list(TRANSFORM compat_src APPEND .cpp)
# Miles and Bink are implemented here, not imported from the original PC DLLs.
set_source_files_properties(${compat}/src/miles.cpp ${compat}/src/miles3d.cpp PROPERTIES COMPILE_DEFINITIONS BUILD_MSS)
set_source_files_properties(${compat}/src/bink.cpp PROPERTIES COMPILE_DEFINITIONS BUILD_BINK)

set(gta2_src ${lib_src} ${ROOT}/test.cpp ${ROOT}/StdAfx.cpp
    src/debug_stubs.cpp src/menu.cpp src/options_menu.cpp src/pause_menu.cpp src/lights.cpp src/heat_haze.cpp src/fire_smoke.cpp src/shadows.cpp src/settings.cpp src/game_hooks.cpp src/frame_loop.cpp src/interpolation.cpp src/view.cpp src/day_night.cpp src/ambient_occlusion.cpp src/twin_stick.cpp src/rumble.cpp src/ptr_slot.cpp src/saves.cpp src/autosave.cpp src/retry.cpp src/welcome.cpp src/prompts.cpp src/layout_checks.cpp ${compat_src})
add_library(gta2 SHARED ${gta2_src} android/android_input.cpp)
target_compile_definitions(gta2 PRIVATE GTA2_PORT_SDL)
set_target_properties(gta2 PROPERTIES OUTPUT_NAME gta2)
target_link_libraries(gta2 PRIVATE gta2gl gta2setup bink SDL3::SDL3 android log)

# compat/include declares the Win32 and DirectX subset the game uses; compat/src implements it on Android.
target_compile_options(gta2 PRIVATE -include ${compat}/prelude.hpp)
target_compile_definitions(gta2 PRIVATE __NT__)
# LLVM turns wide string loops into calls to the C library, whose wchar_t is 4 bytes.
target_compile_options(gta2 PRIVATE -fno-builtin-wcslen -fno-builtin-wcscpy -fno-builtin-wcscmp
    -fno-builtin-wcsncmp -fno-builtin-wcschr -fno-builtin-wmemcpy -fno-builtin-wmemset -fno-builtin-wmemcmp)
target_include_directories(gta2 PRIVATE
    ${compat}/include ${CMAKE_CURRENT_LIST_DIR}/include ${ROOT}/Source ${ROOT} ${CMAKE_CURRENT_LIST_DIR}/renderer/khronos)
target_include_directories(gta2gl PRIVATE ${CMAKE_CURRENT_LIST_DIR}/renderer/khronos)
target_link_options(gta2 PRIVATE -Wl,--no-dependent-libraries -Wl,--error-limit=0)
