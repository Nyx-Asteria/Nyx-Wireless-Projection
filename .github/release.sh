#!/bin/sh
# Guarded local build only; never publishes.
set -eu
TAG=${1:?usage: release.sh vVERSION AUTHOR_KEY}
case "$TAG" in v*) ;; *) exit 1;; esac
exec "$(dirname "$0")/nwp-build.sh" nyx-wireless-projection "${TAG#v}" "${2:?author key required}"
