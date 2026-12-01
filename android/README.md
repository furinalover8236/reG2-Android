# reG2 on Android

Native Android shell for the existing SDL3/OpenGL ES port. No PC executable, emulator, compatibility layer, or game data is included.

## Requirements

- JDK 17 (newer JDKs are not supported by the pinned Gradle version)
- Android SDK with platform 35 and NDK `27.2.12479018`
- A device with Android 7.0 or later and OpenGL ES 3.0
- Your own PC GTA2 data; 9.6 data uses the same supported formats and the original executable is not needed

Set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) and `JAVA_HOME`, then:

```sh
android/build.sh                 # reG2-android debug APK, both ARM ABIs
android/build.sh installDebug    # build and install on a connected device
```

The script downloads the pinned, checksum-verified SDL source into `android/.deps/`. The APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

## Game files

Start reG2, choose **Choose GTA2 folder**, and select `GTA2_GameFiles` or its `data` folder in Android's document picker. The whole `data` directory is copied to app-private storage; no broad storage permission is requested. Import is staged so an incomplete copy does not replace a working installation. Then choose **Play**.

Keep files from one PC installation together. The port reads the data formats, not `gta2.exe`; the matching/decompilation tools' fixed 10.5 or 9.6f executable offsets are not part of this build.

Controls are multi-touch: a floating movement stick, action buttons, vehicle pedals, twin-stick aiming when enabled, and menu d-pad/OK/BACK. Keyboard, mouse and physical gamepads remain supported through SDL. Sound uses the existing SDL mixer; optional OpenAL 3D sound is not bundled in this Android build.

## Layout

- `app/src/main/java/io/github/furinalover8236/reg2/`: folder importer, SDL activity and touch overlay
- `app/src/main/cpp/`: Android CMake entry point (SDL source plus `port/`)
- `../port/android/`: JNI virtual-gamepad bridge
- `../port/setup/setup_android.cpp`: app-private game folder initialization

Desktop and web builds have been removed from this fork. Android supports folder import only; the original desktop setup's installer/ISO/archive readers are not built or included.
