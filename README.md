<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/reg2_logo_black.svg">
    <img src="docs/images/reg2_logo_light.svg" width="160" alt="reG2">
  </picture>
</p>

# reG2 Android

GTA2 running natively on Android through SDL3/OpenGL ES. No PC executable or emulator is used, and no game data is included.

> [!WARNING]
> **reG2 is a beta.** Expect bugs, and please report them. No multiplayer for now.

This is an Android-only fork of [reG2](https://github.com/reG2-project/reG2), itself a fork of [gta2_re](https://github.com/CriminalRETeam/gta2_re) by the CriminalRETeam. The credit for reconstructing the game belongs to those projects.

## AI-assisted development

AI assistance was used to develop this Android port, including implementation, debugging, build/CI configuration, documentation, and device-testing support. The upstream reG2/gta2_re reconstruction and GTA2 itself are separate works credited below.

You need your own copy of GTA2 for PC. The free 2004 release and the 9.6/9.6f data formats are supported; the original executable is not needed or included.

## Requirements

- Android 7.0 or later on 32-bit or 64-bit ARM
- OpenGL ES 3.0
- Your PC GTA2 `data/` folder, including `fstyle.sty`
- Enough internal storage for two copies during import; a complete installation is roughly 400 MB

## Install and play

Download the `reG2-android-debug` APK from the [Android workflow artifacts](https://github.com/furinalover8236/reG2-Android/actions/workflows/android.yml), then install it.

1. Open reG2 and choose **Choose GTA2 folder**.
2. In Android's document picker, select either `GTA2_GameFiles` or its `data` folder.
3. Wait for the import to finish, then choose **Play**.

The importer copies only the PC installation's `data/` directory into app-private storage. It does not request broad storage permission and does not copy or run `gta2.exe`. A replacement is staged before the current installation is moved aside. Failed copies are removed, the previous installation is restored after an interrupted replacement, and settings and saves are not part of the import.

Only a debug APK is currently produced; release signing is not configured.

## Controls

Touch controls support multiple simultaneous touches:

- a floating movement stick
- action buttons and vehicle pedals
- twin-stick aiming when enabled
- menu d-pad, OK, BACK, and pause buttons

Keyboards, mice, and physical gamepads are also supported through SDL. The overlay changes between menu, on-foot, twin-stick, and vehicle layouts automatically. Touch state is sampled on the game thread.

## Classic or enhanced

On first start, **CHOOSE YOUR STYLE** asks how you want to play. **CLASSIC** keeps the original lighting, controls, and church saves. **ENHANCED** enables refined lighting and shadows, the day/night cycle, twin-stick controls, autosave, job retry, and frenzy respawn. These extras can also be changed individually in **OPTIONS**.

The port supports true-colour rendering, per-pixel lighting, headlights, dynamic light effects, fire effects, ambient occlusion, soft shadows, bloom, texture filtering, anti-aliasing, camera zoom, HUD scaling, and a frame-rate counter. Available effects depend on the device's OpenGL ES capabilities.

The intro movie plays through the native Bink decoder. Sound and music use SDL's 2D mixer with AAudio on Android; OpenAL 3D sound is not included.

## Saves and settings

Church saves, autosaves, job-retry checkpoints, high scores, and settings stay in Android's app-private files folder:

- `files/player/`: saves and high scores
- `files/gta2_registry.ini`: game and renderer settings
- `files/data/`: imported game data

Importing or replacing game data does not import or erase this settings/save data. Uninstalling the app or clearing its storage does erase it, so back it up first.

## Build

See [`android/README.md`](android/README.md) for the SDK/NDK requirements and build commands. The short version, with JDK 17 and the Android SDK configured:

```sh
android/build.sh                 # debug APK for both ARM ABIs
android/build.sh installDebug    # build and install on a connected device
```

The script downloads the pinned, checksum-verified SDL source into `android/.deps/`. The APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

The original gta2_re decompilation and matching sources remain in the repository for reference and continued reconstruction work. The native runtime build in `port/` is Android-only.

## Credits

- [gta2_re](https://github.com/CriminalRETeam/gta2_re) and everyone who worked on it
- [reG2](https://github.com/reG2-project/reG2)
- [SDL3](https://libsdl.org)
- The logo uses the [Michroma](https://github.com/googlefonts/Michroma-font) font (OFL)

Grand Theft Auto and GTA2 are trademarks of Take-Two Interactive. Not affiliated with Rockstar Games or Take-Two. No game data included.
