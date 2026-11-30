# NWP / NCPU — deferred StartSession experiment

Owner decision, 2026-11-30: **1.0.0 restores established RC1–RC6 behavior. StartSession preparation redesign is a 1.1.0 candidate, not a 1.0.x change.** Later RC connection failures motivated the reset; StartSession was suspected but not proven causal. A design inspired by failed-RC recovery work is too consequential to introduce into the restoration baseline solely because it looks cleaner or passes CI.

## Frozen baseline and preserved research

- NWP 1.0 branch: RC6 preparation restored at `3e24a77fd2f9f24f0c2f5b85a557922b2ba4402a`, CI 46514186692 passed. Original API v2, registry, encoder and StartSession.java are byte-identical to RC6. Proactive preparation, 2 s polling, historical credential fallback/channel encoding and pre-connect refresh remain. Native build/JNI validation and input bounds safeguards remain.
- Preserved event-driven experiment: `1bcc31a0ee867c75f109dffe4c7b4bb99195e60b` (CI 46510495710 passed, no vehicle verification), also pinned by `archive/startsession-event-driven`. Do not merge that branch into 1.0. Retain it as a source reference, not a future base that discards subsequent maintenance.
- NCPU reference inspected: `e4b500690536fe136485185555c053c374dc3a57`, legacy provider ID still in development, ThemeContribution requests true when Ultra Sidebars is enabled. No NCPU files modified. Consumer request defaults are not changed by this decision. NWP remains sole native StartSession owner, NCPU supplies theme identity/request only.

## Release boundaries

| Line | Scope |
|---|---|
| 1.0.0 | RC6-compatible preparation; no event-driven redesign |
| 1.0.0-spp-log | Separate approved timing-only internal build from stable 1.0.0; 3000/1500/500/0 ms initial SPP options; USB recovery unchanged initially |
| 1.0.x | Evidence-backed SPP timing improvement may land as maintenance, independent of StartSession |
| 1.1.0-StS-log | Future internal matched NWP/NCPU experiment, based on latest validated 1.0.x, no public release |
| 1.1.0 | Adopt redesigned StartSession only if experiment demonstrates acceptable reliability and behavior; otherwise retain baseline or revise separately |

Do not create the 1.1.0-StS-log branch, implement changes or start testing during 1.0 development. When the 1.1 workstream is explicitly opened, port/review the saved delta against the then-current baseline and create matching commit-identified test builds. No speculative 1.0.x backport of StartSession lifecycle changes.

## Coordinated NCPU experiment

Hold NCPU theme tuple, receiver version, Ultra profile, sidebars, native INFO/SETUP, STBT/PPS versions, NWP transport timing, firmware and phone/iOS constant for comparative sessions. The CPU test build needs a test-only independent request switch (false/true) or two otherwise identical internal builds; do not couple it to Ultra Sidebars or change production defaults without approval. Verify consumer provider ID, API version and registration outcome. No duplicate native provider, no API v3, no FileTransfer or wallpaper change bundled into the comparison.

Test matrix (parked; repeat cold boot, warm reconnect, QuickBoot, USB takeover, wired-to-wireless and fresh/existing pairing under controlled conditions):
1. Baseline NWP without NCPU (ordinary CarPlay).
2. Matched NCPU, full tuple and sidebars, StartSession request false.
3. Matched NCPU, same settings, original RC6-style StartSession requested true.
4. Matched NCPU, same settings, event-driven candidate requested true.
5. Event-driven candidate requested false: verify ordinary fallback remains equivalent.

Keep the experimental SPP delay fixed throughout. Compare same-firmware runs separately; do not combine 260507 and 260903 results. Record pairing state and avoid conflating persistent phone Ultra opt-out with a provider failure. Repeat enough matched attempts to detect intermittent failures; agree sample count/acceptance before testing, no arbitrary success claim.

## Logging requirements

Use the standard NWP/NCPU diagnostic export, monotonic timestamps, local session IDs/build pins, correlated events (no raw credentials, network addresses, phone/device identifiers, keys or payloads).
- NWP: contribution/opt-in and native configure result; source of preparation (registration, initialization, watcher, component 4, identification); component connect/disconnect/USB takeover; AP mode/enabled/readiness and credential-field presence only; packet preparation/arming/clear reasons and native return codes; availability offers, attempted responses and send result; elapsed timings, retries, timeouts, termination reason. Retain actual outcome counters in the candidate without resurrecting credential polling merely for diagnostics.
- NCPU: provider lookup and registration result; requested vs observed Ultra profile; INFO/SETUP milestones, sidebars, layout/theme selector/wallpaper observations, fallback and termination; no claims of phone acceptance based solely on native sends.
- Compare cold/warm connection success and latency distribution, reliability of reconnect, phone acceptance where observable, Classic fallback, sidebars/theme behavior and absence of stale offers across component changes. Include screen/navigation-away scenario from NCPU's existing projection-loss investigation as a separate controlled condition, not an asserted StartSession root cause.

Acceptance: no regression in ordinary or Ultra connection, reconnection, USB/wired fallback, sidebar functionality or termination behavior; evidence that revised preparation arms when needed, does not miss late AP readiness, and does not retain stale payloads; any claimed benefit must be observed rather than assumed. Native dispatch slot lifetime and in-flight send limitations must be acknowledged and exercised. If the candidate fails or provides insufficient evidence, retain the RC6 implementation in 1.1.0. CI alone is not acceptance.

## Handoff to NCPU workstream

For 1.0.0 keep existing API v2 contract and historical preparation. Do not introduce the saved event-driven redesign or associated experimental request setting into production merely for this test. Plan matched `1.1.0-StS-log` consumer build only when future experiment begins; independent request selection is for isolation, and final default/feature policy requires owner approval based on logs. Read this file and NWP HANDOFF.md when resuming.
