# Contributing

Thanks for helping. Bugs in this mod and requests to add a car go in
[issues](https://github.com/Nyx-Asteria/hmgapi-wireless-cp-aa/issues/new/choose); code and
docs in pull requests. Problems with HMG-API itself (installing, the app, other mods, Car
Reports, hook maps) go to [HMG-API](https://github.com/Open-HMG/HMG-API/issues/new/choose).

## Before a pull request

- Build and test off the car with the HMG-API mod SDK (README, "Building and testing"):
  the build, `nyx-wireless-projection/test.sh`, `tools/*/test.sh` and `check-scripts`, the
  same steps CI runs. Needs a JDK, the Android SDK and the SDK's `requirements.txt`; no
  car files or keys. Maintainers with the private stock trees also get the real-file
  checks in `test.sh` and `tools/recipes/test.sh`.
- Say which cars (model, region, head unit software) a change was tested on, or "off-car only".
- New or changed hook points: a HMG-API pull request first, mapped for every car
  (README, "Hook points live in HMG-API"). Here, `hooks.points` only names points HMG-API
  has; CI checks them against the `"hmgapi"` floor.
- Mod scripts: only commands the head unit has (`$HMGAPI_SDK/bin/check-scripts.sh nyx-wireless-projection`).
- Leave `version` in `mod.json` as it is: it's set at release.
- Who reviews what (`.github/CODEOWNERS`): VysseCodes reviews CI, releases and signing
  (`.github/`) and native code (`nyx-wireless-projection/native/`); everything else needs one
  of the Open-HMG maintainers.

## Releases (maintainers)

Stable versions only: 1.0.x maintenance, 1.1.x feature generation, major upstream integrations as major versions. Internal artifacts are commit-identified. No automatic publication during reconstruction. Use the guarded `.github/nwp-build.sh` helper once the pinned SDK and existing signing pair are available. Manual Release validation with sign=true on branch 1.0 produces an internal permanent-key artifact (release environment approval may be required); no automatic publication. Final publication requires validated source, full release notes and vehicle acceptance. See HANDOFF.md.

## Rules

- Anything that writes to `/system` keeps a stock checksum check, a backup and an
  uninstall that restores the exact stock bytes.
- The repo holds no manufacturer apps or libraries: only hooks, hash-only recipes,
  delta patch sets, checksums and our own code.
- Never collect or publish per-car secrets (VIN, serials, keys, account tokens,
  `/data` contents), in code, reports, logs or issues.
- Vehicle commands go through the car's own services, never our own CAN frames.
- Commit messages describe the change in plain words.

By contributing you agree your work is licensed under the project's AGPL-3.0.
