# VectorDraw 029 — Large document capacity
Parent: independent daytime build 028. Version code 29, version name 0.29.0. Codec remains v7; app identity unchanged.

- Raised document and layer object ceilings from 2,000 to 10,000, and aggregate artwork segments from 20,000 to 100,000. The decoder uses the same aggregate ceilings and rejects excessive counts before reading their arrays. Clip geometry and text baselines count toward the aggregate.
- Individual paths, construction folders, tessellation expansion and geometry-operation safeguards retain their old limits. No geometry is automatically simplified or discarded.
- Clear object/curve-limit messages and capacity counts in local diagnostics. Corrected stale diagnostic build number.
- Undo/redo retains a conservative sum of logical geometry across snapshots (240k/300k/400k segments for low/standard/full heap profiles, including current and construction curves), in addition to the existing depth and reference-image budgets. Large projects can retain fewer undo steps; shared geometry is conservatively counted again per snapshot. These are policy limits, not measured heap consumption.
- Workspace backup/recovery per-entry limit increased from 16 to 24 MiB. Aggregate workspace backup limit remains 320 MiB.
- Existing projects remain readable. Older releases will reject projects exceeding their earlier limits even though the binary format remains v7. Keep a backup before upgrading; do not uninstall to resolve signing conflicts.

Verification: all 27 portable JVM suites passed, including 15 new capacity assertions covering upper boundaries, codec round trip, clipping counts, repeat guard, history budget, and backup/restore at the new ceiling. Android compile/lint, real NAS transfer, interactive rendering performance and physical device acceptance remain unverified. No APK built in this environment.
