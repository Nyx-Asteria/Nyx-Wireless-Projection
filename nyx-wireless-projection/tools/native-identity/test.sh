#!/bin/sh
# Build through the same host hook used for signed packages, then check architecture
# and every Java JNI declaration against the dynamic exports of the generated ELF.
set -eu
M=$(cd "$(dirname "$0")/../.." && pwd)
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
sh "$M/build.sh" "$W"
python3 - "$M" "$W/files/libcarplayidentity.so" <<'PY'
from pathlib import Path
import re, subprocess, sys
mod, elf = Path(sys.argv[1]), Path(sys.argv[2])
header = subprocess.check_output(['readelf', '-h', str(elf)], text=True)
assert re.search(r'Class:\s+ELF32', header) and re.search(r'Machine:\s+ARM', header), header
source = (mod / 'src/hmgapi/mods/wireless/NativeIdentity.java').read_text()
methods = set(re.findall(r'\bnative\s+\w+\s+(\w+)\s*\(', source))
assert methods, 'no JNI methods found'
prefix = 'Java_hmgapi_mods_wireless_NativeIdentity_'
symbols = subprocess.check_output(['readelf', '--dyn-syms', '--wide', str(elf)], text=True)
exports = set(re.findall(prefix + r'(\w+)', symbols))
assert methods == exports, (methods, exports)
print('PASS packaged native identity ARM32 JNI exports:', ', '.join(sorted(exports)))
PY
