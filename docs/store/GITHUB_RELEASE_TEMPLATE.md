# GitHub release template

Copy the block below into a new release and replace every `«…»`. Remove sections that do not
apply. Do not paste checksums you did not compute from the attached file.

---

```markdown
# Veto «versionName»

«One or two sentences: what changed for users.»

## Changes
- «Change, written for users»
- «Change»

## Download
| File | For | SHA-256 |
|---|---|---|
| `«veto_all-platforms.apk»` | Phones, tablets and Android TV (Android 11+) | `«sha256»` |

One universal APK. Native libraries are included for `arm64-v8a`, `armeabi-v7a`, `x86` and
`x86_64`. There is no separate Wear OS app; result notifications appear on a paired watch.

Also available on [F-Droid](https://f-droid.org/packages/com.quantum_prof.vtscansuite/) and via
[Obtainium](https://github.com/ImranR98/Obtainium).

## Verify
```sh
sha256sum «veto_all-platforms.apk»
apksigner verify --print-certs «veto_all-platforms.apk»
```
The signing certificate SHA-256 should be `«certificate sha256»`.
To check that the APK matches the source, build tag `«tag»` as described in
[BUILDING.md](https://github.com/ProfessorQuantumUniverse/Veto/blob/«tag»/BUILDING.md) and
compare with `apksigcopier compare`.

## Requirements and limits
- Android 11 or later. A free VirusTotal API key (4 lookups per minute, 500 per day).
- Files, links and hashes you check are sent to VirusTotal. Veto has no server of its own.
- «Known issues for this release»

## Source and license
Source: https://github.com/ProfessorQuantumUniverse/Veto (tag `«tag»`). License: GPL-3.0.
Veto is not affiliated with or endorsed by VirusTotal.
```
