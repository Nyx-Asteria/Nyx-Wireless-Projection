# Migrating to Nyx Wireless Projection

NWP 1.0.0 is a new package identity, derived from upstream wireless-only PR #124. It is not an update installed over `wireless-carplay-aa`. This document adapts the migration intent of PR #125 to the Nyx ecosystem. Source is under development; no stable package has been published.

When a validated release is available, while parked:
1. Export existing diagnostics and record settings if needed. Remove official Wireless CarPlay + Android Auto or our legacy WCP package; apply changes and restart. Do not run both providers together. NWP declares a conflict with the old HMG mod ID and a NEMESIS package conflict.
2. Install the signed NWP package, apply changes and restart. Settings use the new ID; do not copy obsolete integrated navigation or recovery settings blindly. Firewall workarounds default off.
3. Confirm wireless projection standalone before enabling Nyx CarPlay Ultra. CPU must be a matched NWP-aware build; the old CPU dependency is not compatible with the new ID.
4. Existing Standalone TBT remains independent and does not need NWP's optional route guidance watchdog contract. Use only one navigation publisher. Do not install upstream Phone Turn-by-Turn alongside STBT. No automatic migration of TBT settings is claimed or needed by NWP.
5. PPS stays independent; verify matching CPU/PPS native ownership when CPU is renamed.

Rollback: remove NWP and apply/restart first, then reinstall the previous matching signed WCP/CPU combination. Keep STBT independent and do not enable two navigation publishers. Do not erase historical releases or pairing data unnecessarily. Re-pair only if the established installation procedure or observed failure requires it.

HMG-API 1.1.0 is the declared minimum and pinned final SDK; existing RC10 vehicle compatibility remains a separate validation target. Firmware and stable release acceptance pending. 260903 K5 is unverified. No public beta or RC train. For development see HANDOFF.md.
