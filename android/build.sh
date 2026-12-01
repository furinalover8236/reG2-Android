#!/bin/sh
set -eu

ANDROID_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
DEPS="$ANDROID_DIR/.deps"
SDL="$DEPS/SDL3-3.4.18"

if [ ! -f "$SDL/CMakeLists.txt" ]; then
    sh "$ANDROID_DIR/fetch.sh" "$DEPS"
    tar -xzf "$DEPS/SDL3-3.4.18.tar.gz" -C "$DEPS"
fi

if [ "$#" -eq 0 ]; then
    set -- assembleDebug
fi
exec "$ANDROID_DIR/gradlew" -p "$ANDROID_DIR" -PGTA2_SDL_DIR="$SDL" "$@"
