# Google Play listing (template)

Veto is not on Google Play as of this change. This page collects what a listing would need.
Values in `«…»` are placeholders that must be filled in by the maintainer.

## Text

Use the fastlane files; they fit Play's limits (title ≤ 30, short description ≤ 80, full
description ≤ 4000 characters).

| Field | en-US | de-DE | tr-TR |
|---|---|---|---|
| Title | `fastlane/metadata/android/en-US/title.txt` | `de-DE/title.txt` | `tr-TR/title.txt` |
| Short description | `en-US/short_description.txt` (75) | `de-DE/…` (74) | `tr-TR/…` (79) |
| Full description | `en-US/full_description.txt` (≈ 2700) | `de-DE/…` (≈ 3000) | `tr-TR/…` (≈ 2800) |

Category: «Tools». Contact e-mail: «…». Privacy policy URL: «https://…/docs/PRIVACY.md or the
GitHub Pages copy».

## Graphics

| Asset | Requirement (Play Console) | File | Status |
|---|---|---|---|
| App icon | 512 × 512, 32-bit PNG | `fastlane/…/images/icon.png` | Ready |
| Feature graphic | 1024 × 500, JPEG or 24-bit PNG, no alpha | `docs/store/export/play/featureGraphic-24bit.png` | Ready |
| Phone screenshots | 2–8, 16:9 or 9:16, 320–3840 px | `fastlane/…/images/phoneScreenshots/1–5.png` (1080 × 2160) | Ready |
| 7-inch and 10-inch tablet screenshots | up to 8 each, 320–3840 px | `docs/store/screenshots/tablet/` | Capture again with real data |
| TV banner | 1280 × 720 | `fastlane/…/images/tvBanner.png` | Ready |
| TV screenshots | 1920 × 1080 (or 3840 × 2160) | `docs/store/screenshots/tv/` | Capture again with real data |
| Wear OS screenshots | — | — | Not applicable: no watch app |

Check the current Play Console help before submitting; requirements change.

## Form factors

- Phones and tablets: the universal APK/AAB.
- Android TV: the app declares `LEANBACK_LAUNCHER`, a banner and touchscreen as optional. Play
  reviews TV apps separately («opt in to Android TV in the Play Console»).
- Wear OS: not offered. Result notifications reach a paired watch through the system.

## Data safety form (draft, verify against the code before submitting)

- Data sent off the device: files, URLs and APK hashes the user chooses to check, sent directly to
  VirusTotal with the user's own API key. Veto has no server.
- No analytics, advertising, crash reporting or account system.
- The API key is stored encrypted on the device and excluded from backups.
