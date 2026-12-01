#!/bin/sh
# fetch.sh <dir>: download and verify the pinned SDL source archive.
set -eu
DL=$1
. "$(dirname "$0")/versions.sh"
# macOS has a BSD sha256sum without --status; shasum is on every Mac.
[ "$(uname)" = Darwin ] && sha256sum() { shasum -a 256 "$@"; }
command -v sha256sum > /dev/null || sha256sum() { shasum -a 256 "$@"; }
mkdir -p "$DL"
echo "$SOURCES" | while read -r name url sum; do
    [ -n "$name" ] || continue
    if ! echo "$sum  $DL/$name" | sha256sum -c --status 2>/dev/null; then
        curl -sSLf --retry 3 -o "$DL/$name" "$url"
        echo "$sum  $DL/$name" | sha256sum -c
    fi
done
