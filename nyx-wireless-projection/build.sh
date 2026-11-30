#!/bin/sh
# Called by HMG-API mkmodpkg.sh before signing. Build the native identity payload
# into the package staging tree, never modify the checkout's fixture.
set -eu
HERE=$(cd "$(dirname "$0")" && pwd)
DEST=$(cd "${1:?package staging directory required}" && pwd)
mkdir -p "$DEST/files"
sh "$HERE/native/identity/build.sh" "$DEST/files/libcarplayidentity.so"
