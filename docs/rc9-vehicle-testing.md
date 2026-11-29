# RC9 parked vehicle-test plan (preparation, not release authorization)

Target: WCP 2.2.1-rc.9, Kia K5 DL322 USA 260507, HMG-API >=1.1.0-rc.10, existing working Nemesis/hotspot configuration. The rc9-final candidate manifest is RC9; the preserved rc9-recovery branch remains RC8. Run only with a permanent-author-signed candidate and exact companion pins; CI disposable keys are not installable updates over the permanent author. This plan does not claim any RC9 vehicle pass.

## Preflight and rollback

- Verify package filename/version, SHA256SUMS, BUILD-PROVENANCE source commit and author UUID against the agreed candidate. Keep signed known-working rollback ZIPs and installed version/settings record. Do not remove working Wi-Fi provisioning or enable a competing projection patch.
- Record firmware, HMG-API/Nemesis versions, phone OS, CPUL/STBT/PPS versions and settings, whether USB is mounted, and wall-clock label. No VIN, MAC, SSID/PSK or pairing secrets in shared evidence.
- Park for all tests. Stop on repeated connection failures, system instability or loss of normal infotainment; restore known-good settings/package. Do not repeatedly cycle while an unexplained native failure is occurring.
- Before changing versions or clearing data, allow export of retained finalized local recordings. USB can be absent during capture, but recovery depends on local retention and completed writes. Leave a mounted writable USB attached for export and check completion manifests. Keep original logs private; share reviewed sanitized excerpts.

## Baseline and isolation matrix

Start with all ten RC7 recovery switches false (restart-scoped). Keep bridge=true; explicitly set tbt=false if STBT installed, even if defaults already say false. Keep existing hotspot and auto-open settings constant. For gasoline K5 use k5_vehicle_identity=true only during the indicated K5 integration/Ultra cells; never on another vehicle by assumption. Reapply/restart between restart-scoped changes. First test RC9 alone, then add the known companion combination. Change one dimension at a time wherever practical.

| Cell | Configuration | Required observation |
| --- | --- | --- |
| A | WCP only, K5 identity off, standard CarPlay | Pair/connect, auto-open if enabled, audio, Now Playing, normal disconnect/reconnect |
| B | WCP only, K5 identity on | Same positive controls; no new delay or failure |
| C | CPU integration, Ultra off / Sidebars off | Standard projection, normal native controls and audio |
| D | CPU Ultra on, Sidebars off, UI Sync off | Ultra, vehicle/radio apps, audio and reconnection |
| E | Same as D, Sidebars on, UI Sync off | Connection completes, sidebars visible, compare startup/authentication and native construction evidence |
| F | Same as E, UI Sync on | Only after E passes; note cluster versus center stream and wallpaper separately |
| G | Standard fallback and return to successful Ultra configuration | Standard connects, then Ultra returns without loss of core functionality |
| H | STBT present with WCP integrated TBT explicitly off | Apple Maps and Google Maps positive controls; Waze observation only, no forced support |

If E fails, stop and preserve logs before trying F. Do not enable all RC7 switches to mask a failure. A targeted single-switch experiment may be appropriate after review, with baseline restored before the next change. Android Auto is not validated by these CarPlay tests.

## Transport and retention

For each successful cell perform normal disconnect/reconnect, parked inactivity and restart, music metadata track change, and standard audio. Test USB phone projection only when the car supports it and compare wired takeover/fallback; distinguish USB phone connection from diagnostic USB storage. Do not intentionally kill OEM services on the vehicle. Record times from Bluetooth attachment through session creation and component 5 authentication, disconnect reasons if actually logged, and any service-loss / process-observer correlation. A process not observed is not a proven fatal signal.

Record one normal finalized session without diagnostic USB, then insert writable USB and allow the root exporter to finish. Verify WCP-LOGS/sessions and WCP-LOGS/startup-dipo, startup-iap2, startup-processes as available; directory bundles require COMPLETE.txt, flat logs use per-file completion markers. A process observer baseline or transition may be absent due to sampling/capacity. Extended native diagnostics are opt-in and may contain private device data; keep off initially, enable only for focused approved private capture. The RC7 directory recorder is optional; if enabled, verify its bounded local spool separately. Keep CPUL-LOGS and TBT-LOGS for matched comparison.

## Evidence per attempt

Record pass/fail/not tested, configuration cell, attempt alias, connection timing, component 4/5 milestones, native configure entry/return, generation and identity/capability evidence, observer gap/replacement markers, whether sidebars actually appeared, fallback and export status. Distinguish source-level ARMED/ADVERTISED and StartSession builder evidence from phone acceptance. Preserve successful controls as well as failures. A missing log is missing evidence, not a pass.

## Release gates

Candidate preparation requires final meaningful consolidation on an isolated branch with exact runtime tree proof, fresh CI, version parity, full changelog, permanently signed artifact and provenance verification. Public release is held until vehicle evidence is reviewed and owner authorizes publication. The public source repo's Actions artifacts are not a private distribution channel. Owner-controlled local signing using the existing release script and pinned SDK is an available option after version alignment; use an access-controlled delivery channel. Do not place signing secrets in source or the research archive.
