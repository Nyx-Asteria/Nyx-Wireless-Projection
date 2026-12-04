<p align="center"><img src="artwork/tile.png" alt="Nyx Wireless Projection" width="600"></p>

Wireless CarPlay and Android Auto for compatible Hyundai/Kia Gen5W head units, built on Open-HMG's wireless-only foundation.

**1.0.0 — permanently signed vehicle-testing candidate.** The initial validation target is Kia K5 DL322 USA 260507. Upstream compatibility selectors and patch resources are retained pending audit; upstream car reports are not NWP vehicle verification.

## Scope

- Wireless Bluetooth/Wi-Fi projection and audio using HMG-API Projection AP.
- Shared CarPlay identity provider; original optional StartSession restored for the verified K5 fingerprint, pending vehicle validation.
- Device Connections and missing-activity popup corrections, USB storage/hub guard, Now Playing recovery.
- Independent navigation guidance (Standalone TBT); no integrated TBT implementation.
- Automatic CarPlay opening (default on), independent firewall workarounds (default off), and Diagnostic Logging (default off) with bounded connection/startup journals and verified USB export. DiPO and iAP2 startup recordings are integrated; vehicle validation remains outstanding.

## SPARK support

Add [this repository](https://github.com/Nyx-Asteria/Nyx-Wireless-Projection) in [SPARK](https://github.com/Nyx-Asteria/HMG-API-Utilities)'s Repositories page, or download the root [Spark-Manifest.json](Spark-Manifest.json) and import it using Import file. The manifest supplies package identity, artwork and release mappings. Manual installation remains supported.

## Installation and migration

See [migration instructions](docs/MIGRATION.md). NWP's mod ID is `nyx-wireless-projection`. Never co-install legacy WCP. Do not install unsigned source archives. Stable releases will use the existing permanent fork signing identity. The six internal controls are now automatic; Diagnostic Logging uses the historical carplay_log key; the root export service is idle when off, and the hook recorder starts only on an enabled process restart.

## Compatibility and development

K5 260507 is the first validation target; K5 260903 and Android Auto are unverified for this reconstruction. Broader upstream selectors remain available in the manifest, not a claim of tested NWP compatibility.

See [HANDOFF.md](HANDOFF.md), [development audit](docs/NWP-1.0-AUDIT.md), [identity API](docs/carplay-identification-api.md), and [contributing](CONTRIBUTING.md). Upstream optional navigation interoperability is described in [TBT contract](docs/tbt-contract.md); our STBT does not depend on it.

## Upstream provenance

Based on [Open-HMG/hmgapi-wireless-cp-aa PR #124](https://github.com/Open-HMG/hmgapi-wireless-cp-aa/pull/124) at `67bbfdc05599450fa503f3d8d42f43542333d011`. Migration documentation adapted from [PR #125](https://github.com/Open-HMG/hmgapi-wireless-cp-aa/pull/125) at `051941fc02865121210368a5159972aeb0d9c0ba`. Both were open at the time of integration.

## Credits

- **[VysseCodes](https://github.com/VysseCodes)**: this mod,
  [HMG-API](https://github.com/Open-HMG/HMG-API) and, before them,
  [HMG Leafia Plus](https://github.com/VysseCodes/HMG-Leafia-Plus): the CarPlay Bluetooth
  bridge, the Wi-Fi session and audio patches, and the audio converter.
- **[xwtk](https://github.com/xwtk)**: [NEMESIS](https://github.com/xwtk/hmg_nemesis) and
  its package *Enable Wireless Features* (`wireless.projection`), which the hotspot and
  feature changes build on.
- **[Isaac Wisdom](https://github.com/isaacwisdom)**: the shared CarPlay identity API,
  CarPlay fixes and reviews.
- **Bryan Lieberman, AwsomeFox, SafariForest, lemoyneiv, mantene, hwjang1, Weab-chan,
  Narayan, Joshua Auger, Ian Fisher, DrTaru, Conor McBride** and everyone else in this
  repository's history (`git shortlog -sn`), and the owners who tested builds and sent
  Car Reports.
- **[zpoon](https://github.com/zpoon)** ([Evergreen](https://github.com/zpoon/gen5w-Evergreen))
  for reviews and fixes across Open-HMG.

## License

[AGPL-3.0](LICENSE)
