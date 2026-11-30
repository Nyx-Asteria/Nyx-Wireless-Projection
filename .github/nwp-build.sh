#!/bin/sh
# Local NWP build/signing helper. Never publishes. Requires the existing fork key pair.
set -eu
MOD=${1:?usage: nwp-build.sh MOD_DIRECTORY VERSION AUTHOR_KEY}
VERSION=${2:?stable version required}
KEY=${3:?author key required}
SDK=$(cd "${HMGAPI_SDK:?set HMGAPI_SDK to the pinned unpacked SDK}" && pwd)
cd "$(dirname "$0")/.."
case "$MOD" in ""|*/*|.*) echo "expected top-level mod directory" >&2; exit 1;; esac
case "$KEY" in /*) ;; *) KEY="$PWD/$KEY";; esac
printf '%s\n' "$VERSION" | grep -Eq '^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$'
python3 - "$MOD/mod.json" "$VERSION" <<'PY'
import json, sys
m = json.load(open(sys.argv[1]))
if m.get("id") != "nyx-wireless-projection" or m.get("version") != sys.argv[2]:
    sys.exit("NWP manifest ID/version mismatch; refusing to sign upstream or legacy WCP")
PY
# SDK BUILD contains the full clean commit SHA for a commit-built SDK.
PIN=$(python3 -c 'import json; print(json.load(open("hmgapi-sdk.json"))["ref"])')
test "$(cat "$SDK/BUILD")" = "$PIN" || { echo "SDK build does not match clean pinned commit" >&2; exit 1; }
test "$(cat "$SDK/VERSION")" = "1.1.0" || { echo "unexpected SDK version" >&2; exit 1; }
UUID=d515981b-afc8-8230-ae0f-62d32de366bc
test -s "$KEY" && test -s "$KEY.pub"
signing() { java -cp "$SDK/lib/hmgapi-engine.jar" hmgapi.engine.Signing "$@"; }
test "$(signing uuid "$KEY.pub")" = "$UUID" || { echo "wrong author key" >&2; exit 1; }
# Refuse dirty trees: artifact provenance must identify exact committed source.
test -z "$(git status --porcelain)" || { echo "dirty source tree" >&2; exit 1; }
rm -rf out/build out/work out/packages out/dist out/assets
sh "$SDK/bin/build-mod.sh" "$MOD" "out/build/$MOD" "out/work/$MOD"
# Capture the packager's status before parsing its final line.
PACKAGE_OUTPUT=$(HMGAPI_MOD_BUILD="$PWD/out/build/$MOD" sh "$SDK/bin/mkmodpkg.sh" "$MOD" "$KEY")
printf '%s\n' "$PACKAGE_OUTPUT"
Z=$(printf '%s\n' "$PACKAGE_OUTPUT" | tail -1)
ID=nyx-wireless-projection
test "$(basename "$Z")" = "$ID-$VERSION.zip"
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
unzip -q "$Z" -d "$W"
signing verify "$W" "$UUID"
packaged_native=$(find "$W" -type f -name libcarplayidentity.so)
test -n "$packaged_native"
sh "$MOD/native/identity/build.sh" "$W/expected-identity.so"
cmp "$W/expected-identity.so" "$packaged_native"
sh "$SDK/bin/mknemesismod.sh" "$Z" out/dist
mkdir -p out/assets
cp "$Z" "out/dist/$ID-$VERSION-nemesis.zip" "out/dist/$ID-$VERSION-nemesis-package.zip" out/assets/
(cd out/assets && sha256sum ./*.zip > SHA256SUMS)
{
  printf 'source_commit=%s\nauthor_uuid=%s\n' "$(git rev-parse HEAD)" "$UUID"
  printf 'sdk_build=%s\nsdk_version=%s\n' "$(cat "$SDK/BUILD")" "$(cat "$SDK/VERSION")"
  printf 'sdk_pin='; cat hmgapi-sdk.json; printf '\n'
  printf 'native_identity_sha256=%s\n' "$(sha256sum "$packaged_native" | cut -d' ' -f1)"
} > out/assets/BUILD-PROVENANCE.txt
cp ".github/release-notes/v$VERSION.md" out/assets/CHANGELOG.md
printf '%s\n' "Built locally; no release published."
