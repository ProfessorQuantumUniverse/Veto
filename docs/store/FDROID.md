# F-Droid

Veto is published on F-Droid by its maintainer (package `com.quantum_prof.vtscansuite`). This page
lists what F-Droid takes from this repository and what to check when releasing. It does not
change the F-Droid build recipe, which lives in the fdroiddata repository.

## What F-Droid reads from here

- `fastlane/metadata/android/<locale>/` — title, summary (`short_description.txt`), description
  and changelogs. Locales: `en-US`, `de-DE`, `tr-TR`. Changelogs are named after the
  `versionCode` (`changelogs/<versionCode>.txt`); only `en-US` has them.
- `fastlane/metadata/android/en-US/images/` — icon, feature graphic, TV banner, phone
  screenshots. F-Droid accepts PNG with alpha.
- The tagged source. The build must be reproducible against the published APK; see
  [BUILDING.md](../../BUILDING.md) for how this was checked.

## Facts for the listing (verify before each release)

| Item | Value |
|---|---|
| License | GPL-3.0-only (`LICENSE`) |
| Source | https://github.com/ProfessorQuantumUniverse/Veto |
| Issue tracker | https://github.com/ProfessorQuantumUniverse/Veto/issues |
| Proprietary libraries | None. No Google Play services, Firebase, analytics, ads or crash reporting |
| Network service | VirusTotal (proprietary, operated by Google). Core function; the user supplies an API key |
| Anti-features | F-Droid's "NonFreeNet" (promotes or depends on a non-free network service) is likely to apply because of VirusTotal. Whether it is set is F-Droid's decision; check the current listing |
| Permissions | Internet, notifications, vibration, foreground service (data sync), `QUERY_ALL_PACKAGES` |

## Release checklist

1. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (≤ 500 characters).
2. Optionally add the same changelog to `de-DE` and `tr-TR`.
3. Tag the release commit; F-Droid builds the tag.
4. Compare your own build of the tag with the release APK (`apksigcopier compare`).
