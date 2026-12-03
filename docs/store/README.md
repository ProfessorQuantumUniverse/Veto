# Store and distribution assets

Everything needed to describe Veto on Google Play, F-Droid and GitHub Releases. Nothing here
has been submitted or published; the files are sources and templates.

## Layout

| Path | What | Status |
|---|---|---|
| `fastlane/metadata/android/<locale>/` | Title, short and full description in `en-US`, `de-DE`, `tr-TR`; changelogs (en-US) | Final text. F-Droid reads this folder directly. |
| `fastlane/metadata/android/en-US/images/icon.png` | App icon, 512 × 512, 32-bit PNG | Final (existing) |
| `fastlane/metadata/android/en-US/images/featureGraphic.png` | Feature graphic, 1024 × 500, 32-bit PNG | Final for F-Droid (existing) |
| `fastlane/metadata/android/en-US/images/tvBanner.png` | TV banner, 1280 × 720, 24-bit PNG | Final |
| `fastlane/metadata/android/en-US/images/phoneScreenshots/` | Phone screenshots, 1080 × 2160 | Final (existing mockups built from real screenshots) |
| `docs/store/svg/` | Editable SVG sources: feature graphic, store mockups 1–5, `tv-banner.svg` | Sources |
| `docs/store/export.html` | Exports every SVG to PNG at its target size (see the file for how) | Tool |
| `docs/store/export/play/featureGraphic-24bit.png` | Feature graphic without alpha channel, 1024 × 500, 24-bit | Final for Google Play, which rejects alpha |
| `docs/store/screenshots/tablet/` | Tablet screenshots: 2 × landscape 2560 × 1600, 1 × portrait 1600 × 2560 | Genuine emulator captures, **to be replaced** (see below) |
| `docs/store/screenshots/tv/` | TV screenshots, 1920 × 1080 | Genuine emulator captures, **to be replaced** |
| `docs/store/screenshots/wear/` | Phone-APK notice on a round watch, 384 × 384 | Genuine capture, documentation only (not a store asset) |
| `docs/store/PLAY_LISTING.md` | Google Play listing template and checklist | Template |
| `docs/store/FDROID.md` | F-Droid metadata notes | Template |
| `docs/store/GITHUB_RELEASE_TEMPLATE.md` | Release notes template | Template |

## Screenshots: what is genuine and what is still missing

The tablet and TV screenshots are unedited captures of the current app on Android emulators
(Pixel Tablet profile; Google TV 1080p profile). They were taken without an API key, so the home
screen shows "API key required" and the lists show no scan results. They prove the layouts but
are not good listing images. Before a submission, capture them again with a key, a few checked
apps and one report, on the same profiles, and keep them unedited.

The reanalysis feature has no screenshot yet: it needs a real report from VirusTotal. The UI
test (`app/src/androidTest/.../ReanalysisUiTest.kt`) renders it with mocked states; those
images show test data and must not be used as store screenshots.

There are no Wear OS store assets on purpose: Veto has no watch app, so it cannot have a Wear OS
listing. See `docs/PLATFORMS.md`.
