# reG2 native Android port

This directory contains the native Android runtime for the reconstructed GTA2 game source. It builds only as `libgta2.so` inside the application in [`../android/`](../android/README.md); desktop and web build targets have been removed.

## Build

Use the Android build script from the repository root:

```sh
android/build.sh assembleDebug
```

The application pins SDK 35, NDK `27.2.12479018`, SDL `3.4.18`, and JDK 17. Android 7/API 24 is the minimum supported device version. Both `armeabi-v7a` and `arm64-v8a` are built.

`port/CMakeLists.txt` is included by `android/app/src/main/cpp/CMakeLists.txt` after SDL. It deliberately rejects standalone non-Android configuration. The reconstructed game source list still comes from the root gta2_re `CMakeLists.txt`; the original decompilation and matching tools outside `port/` are not Android build targets.

## Layout

- `android/android_input.cpp`: JNI virtual-gamepad bridge and atomic touch-state snapshot.
- `compat/`: the Win32/DirectX API subset called by the reconstructed game, implemented with SDL and Android/POSIX facilities. These APIs remain necessary even though Android does not run Windows code.
- `renderer/`: OpenGL ES 3.0 renderer, frame presentation, effects, and capture/debug support.
- `setup/setup_android.cpp`: enters Android's app-private game folder before global game constructors read settings and data.
- `src/`: game-independent port features such as menus, saves, frame pacing, interpolation, lighting, and twin-stick controls.
- `3rdParty/libbink/`: native Bink 1 movie decoder.
- `resources/`: embedded menu images, converted to byte includes at CMake configure time because NDK r27 lacks `#embed`.

SDL and JNI are initialized before `libgta2.so` loads. Android's Java launcher owns document-picker imports; the desktop installer/ISO/archive readers are not part of this fork.

## Game data and files

Import either an installed PC GTA2 folder or its `data/` directory through the Android launcher. The port reads the data formats, not `gta2.exe`. Keep files from one PC installation together.

Android's app-private `files/` directory contains:

- `data/`: imported game files, music, and movies
- `gta2_registry.ini`: settings and key bindings
- `gta2gl.ini`: optional advanced renderer settings
- `player/`: saves and high scores
- `test/`: replays and test output

The importer stages replacements and retains `data.old` only when interrupted-import recovery needs it. Failed copies remove `import.tmp`; successful replacements remove both temporary directories.

## Runtime notes

- The renderer requires OpenGL ES 3.0; there is no desktop OpenGL fallback.
- Audio uses the SDL 2D mixer. OpenAL 3D sound is not bundled.
- Touch input is one SDL virtual gamepad. Android UI code reads only an atomic state snapshot; game objects are read on the game thread during `Vid_FlipBuffers`.
- Update checks are disabled.
- `Source/Gang.cpp` retains full 9.6f gang names while giving Bionic FORTIFY a struct-level view of the real storage under `GTA2_PORT`.

Additional renderer notes are in [`docs/minimap/`](docs/minimap/) and [`docs/texture_preload.md`](docs/texture_preload.md).
