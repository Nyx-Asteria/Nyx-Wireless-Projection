# NWP 1.0 source selection and acceptance audit

## Upstream gate (2026-11-30)
All five PRs are open, not merged. #124 current base 23c564fb09d9951d2c81e1fe599bf1cd058918fb, head 67bbfdc05599450fa503f3d8d42f43542333d011 removes integrated TBT; #125 051941fc02865121210368a5159972aeb0d9c0ba is migration documentation with a different base; do not blindly merge it. #56 ddb994ec03970f177c5cd69a4c77aa22cf51756e requires independent hook/focus review; #80 360df84f56c2e90df2238a6f3cd3aff650665568 expands EV connectors and changes API semantics; #123 62111e9d3e23b18355954b39978593685b177566 targets USB Wi-Fi recovery. Do not assume either #56 or #123 necessary. No runtime pruning before upstream lands.

## Initial settings dispositions, pending final source/manifest verification
| Upstream #124 setting | Candidate disposition |
|---|---|
| bridge | Enable automatically; evaluate explicit wired-only use case separately (global feature flags cannot simply be disabled by a Java toggle). |
| shared_identity | Always publish provider; no contribution means stock. |
| audio | Enable with wireless bridge. |
| now_playing | Normal behavior; review duplicate subscriptions and focus regressions. |
| menu | Preserve settings correction; assess SystemPopup hook against K5 before deleting. |
| usb_drives | Keep USB mass-storage/hub guard; preserve wired phone support. |
| aa_firewall | Default off; Canadian Ioniq-specific evidence, retain conditional compatibility pending broader support decision. |
| cp_firewall | Default off; K5 necessity unproven. Audit scoped rules rather than blanket enabling. |
| carplay_log | Replace with one default-off Diagnostic Logging switch; no raw phone names/credentials. |
| new auto_open | Preserve RC4 one-shot foreground preference, default on subject to user-controlled media/camera behavior. |
No final settings removal until dependencies, parts, feature flags, recipes, test fixtures and legacy settings are mapped. No integrated TBT controls. Migration must prevent old and new mod IDs from concurrently owning native hooks, AP or identity.

## Source salvage map
- RC1 adbf1a9: optional registerTheme(owner,theme,true), native StartSession support. Two-argument registration false; K5 guard and stock fallback. RC4 3790d63: always full tuple 44C9FA31EC:985:19.0 through params 5/6. RC1–RC6 API, registry, codec, native start header identical; retain behavior, audit native bounds and failure handling without later API v3 requirements. RC6 bridge-disabled gate useful. RC7–RC9 advanced identity and quarantine code are not the base.
- RC4 automatic foreground: bfc2753 consolidated historical commit / 604805f31e33 original checkpoint; one-shot after successful wireless startup; no delay, retry or audio arbitration.
- RC5 317f0c035914 / 070fcde6de3f / ca99ff7f3ad0: stale attach and receive readiness guards. RC6 1e535ecd8700 / b7247557a582 / 70304a587e73 / 92e9569f3e49: serialized receive without lock across Binder, generation/USB fencing. RC9 e5f7122d and c3867f1e: bounded scheduling and service recovery, evaluate separately; do not import identity dependencies. Across RC3–RC9 SPP_CONNECT_DELAY_MS remained 3000; no evidence of reduced value. Compare actual timings.
- Projection AP RC10 Wifi.java/WifiAp.java/ProjectionAp.java: same OEM mode-2 startup API, core handles old KMC connectivity-name/key/channel correction, boot/QuickBoot and home-Wi-Fi ownership. Upstream caller ignores boolean return; helper can report started before AP ready and trusts already-up mode 2. Observe AP request result, actual readiness, handover and Wi-Fi association independently; don't mistake startup latency for AP defect. Avoid duplicate AP ownership.
- FileTransfer classes and tests remain in preserved old source; CPU relocation not in this repo. No /info ownership move until 1.1.

## Logging audit
Reviewed rc9-final SessionLogPolicy, SessionRecording, StartupRecording, SessionExporter and export-sessions.sh. Policy has 10s exact-message dedup, bounded 256 keys, 2048 chars, sensitive keyword/address withholding; warnings/errors bypass repetition. It cannot suppress varying per-packet messages reliably and raw native logcat bypasses Java policy. StartupRecording independently rotates 30s segments and is instantiated before projection; current constructor starts its own thread, so default-off gating must happen before construction and root process sampling/native collection. Old Java exporter supports both file and directory formats, a custom SHA-256 implementation, mount-ID guards, marker verification and process observation. Do not blindly carry both formats or shell/Java exporters forward. Select one writer/recording format and one USB publisher; preserve old log archives, not necessarily old writer compatibility with new ID. Verify hashes against independent standard vectors, interrupted export, stale completion markers, changed mount and disk pressure; avoid deleting unexported records. Retain bounded async queues, generation attribution, reserved finalization, startup evidence, finalization recovery. Use fixed event categories and structured counts (send/receive attempts, bytes, failures, queue max/overflow, latency) rather than raw packet lines; dedup repeat state, preserve first failure/transition and summary. No sensitive protocol payloads or identifiers. Native diagnostics require explicit allowlist/sanitization before persistence; don't claim all OEM logcat is safe. One toggle disabled by default, ordinary error reporting stays available. Verify disabled means no new extended recording, root sampler or logcat collector; existing completed logs may be exported only under a clearly documented policy.

Local evidence: supplied log dump latest rc.zip contains 24 WCP .log files; case-insensitive keyword hits send=4706, receive=1263, queue=21, overflow=9, session started=22, finalized=18. Counts are overlapping substring hits, not classified packet totals or unique sessions. rc10 logdump.zip and logdump rc9(1).zip contained no WCP-LOGS .log paths under the tested prefix. No raw log contents committed. Further classify sources before filtering; correlate first failure with CPU/STBT without leaking data.

## Firmware preflight
Locally hashed actual entries in K5FirmwareDump(3).zip:
| File | MD5 | Result |
|---|---|---|
| HKMC_DiPO.odex | edc6f75f5ccf79b63dc85a0902b63d91 | matches upstream kmc stock |
| libCarPlayCore.so | d3a47296437df56fb1ffc7ac3dfca4cb | matches carplay-core-wifi recipe stock |
| libiap2session.so | fc7cb675b46a44bd893a1edc054c5e71 | matches historical K5 StartSession gate |
Other expected BtSettings/GPM/iAP2 ODEX and audio/utils libraries not present under those filenames in this capture; don't treat all firmware checks as passed. Existing collector evidence should be reused; request missing files only when needed. No proprietary files checked in. No 260903 verification.

## Release/build and acceptance
Upstream prep manifest still wireless-carplay-aa 2.2.0-rc.9, SDK a1830a83a8ad4bf3377be32e9064c5018947a2f6. Do not confuse with latest published version or NWP. Old .github/mod-key.pub blob is identical to upstream; historical fork signing uses adjacent public half supplied via MOD_KEY_PUB and validates fork UUID d515981b-afc8-8230-ae0f-62d32de366bc. Keep actual existing key pair in release secrets/owner custody; never sign using upstream public key or commit private keys. New standalone nwp-build.sh guards new ID/version, rebuilds identity library, verifies signature and native payload, packages and writes provenance; no publication. Before release audit workflow triggers, SDK floor and pins, existing tag collisions, package author metadata, paths, conflict declarations, dependency migrations, and release permissions. Use internal build provenance; normal nondraft stable releases only after tests and vehicle acceptance.
Acceptance: upstream clean connection standalone (cold boot, QuickBoot, reconnect, wired/USB coexistence, AP failures), one-shot auto-open, API v2 identity with/without optional StartSession, CPU matched integration (Ultra and Classic fallback), STBT sole navigation publisher, PPS scaling existing path, diagnostics off/on including startup without session, disconnect, restart and USB late/removal/export integrity. AA independently unverified. No public release until evidence.
