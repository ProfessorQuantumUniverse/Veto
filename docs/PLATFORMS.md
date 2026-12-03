# Platforms and devices

This page describes where Veto runs, what was tested, and what was not. "Tested" below always
means the check was actually run; the environment is named next to it. Emulators are not
physical devices, and no physical TV, tablet or watch was used for these checks.

## Summary

| Device class | Status | Basis |
|---|---|---|
| Phones (Android 11+) | Supported, unchanged layout | Existing app; compact-width layout verified on an emulator |
| Tablets and large windows | Adaptive layout | Verified on an emulator in landscape, portrait and phone-size windows |
| Android TV / Google TV | TV launcher entry, remote navigation | Verified on a Google TV emulator with D-pad key events |
| Wear OS watches | Companion through phone notifications; no watch app | Notice screen verified on a Wear OS emulator; notification bridging not tested (see below) |
| HarmonyOS / other non-Wear OS watches | Not supported | These do not run Android apps from this project |

The same universal APK is used for phones, tablets and TVs. There is no separate TV build.

## Phones and tablets

The layout follows the width of the app's window, not the device model, using the Material
window size classes:

| Window width | Layout |
|---|---|
| under 600 dp (phones, narrow split screen) | The existing phone layout: one column, back arrow in the top bar |
| 600 dp and wider (tablets, phones in landscape, wide windows) | Navigation rail on the left, two columns on the home screen, content centred with a maximum width (720 dp medium, 840 dp expanded) |

Because the decision is made from the window size, split screen and free-form windows switch
between the layouts when they are resized.

Tested on an Android 14 (API 34) emulator, Pixel Tablet profile (2560 x 1600 px, 320 dpi):

- Landscape, 1280 x 800 dp: rail and two columns.
- Portrait, 800 x 1280 dp: rail and two columns.
- Window forced to 1080 x 2400 px at 420 dpi (411 x 914 dp, a typical phone): phone layout, no rail.
- Window forced to 2400 x 1080 px at 420 dpi (914 x 411 dp, phone in landscape): rail; the rail and content fit, the home screen scrolls.

Not tested: physical tablets, foldables, desktop windowing, hardware keyboards other than
emulated key events.

## Android TV and Google TV

- **Launcher:** The app declares a `LEANBACK_LAUNCHER` entry and a TV banner made from the
  existing launcher icon. It declares the touchscreen as not required, so TV devices are not
  excluded. Phones and tablets keep the normal launcher entry.
- **Layout:** On a TV the navigation rail is always shown. Content keeps a safe margin of 48 dp
  left and right and 27 dp top and bottom (about 5 % of a 960 x 540 dp screen) for TVs that
  crop the picture edges.
- **Remote control:** Every card, rail item and button can be reached with the D-pad and has a
  visible focus ring. Right from the rail moves into the current screen. Back returns to the
  home screen, and Back on the home screen leaves the app. Up and Down leave text fields; on a
  TV, Left and Right do too (text is edited on the on-screen keyboard).
- **Text entry:** Moving the focus onto a text field does not open the on-screen keyboard. The
  field shows "Press OK to type"; OK (D-pad centre or Enter) starts typing and opens the
  keyboard. Back closes the keyboard first and leaves the focus on the field; a second Back
  navigates as usual. Phones and tablets are unchanged: one tap opens the keyboard.
- **Focus after navigation:** Opening a home card with the remote or a keyboard moves the
  focus into the new screen (with touch nothing is focused, so no keyboard opens). Back
  returns the focus to the card that was opened, also after the activity is recreated (for
  example by a theme change).
- **Files:** Many TVs have no system file picker. Choosing a file then shows a short message
  instead of failing silently.

Tested on a Google TV emulator (Android 14, API 34, x86), profile "TV 1080p": 1920 x 1080 px at
320 dpi, which is 960 x 540 dp. Checked with key events and the UI hierarchy:

- The app appears in the TV launcher and starts from it.
- Onboarding: the screen scrolls when it is taller than 540 dp; the API key field, "Get started"
  and "Skip for now" are all reachable with the D-pad.
- Home: all four cards and every rail item are reachable; the focused element always shows a
  focus ring.
- Back behaviour as described above.
- Text entry, checked with `dumpsys input_method`: with the focus on the API key field the
  keyboard stays hidden (`mInputShown=false`) and the hint is shown; OK shows the keyboard
  (`mInputShown=true`); Back hides it while the app and the field focus remain; Down then moves
  to the next button without opening the keyboard.
- Focus return: the URL card and the file card were each opened and closed three times; every
  time the focus moved into the screen and came back to the same card. Also checked for the
  installed-apps card and after a recreation. The empty "Saved scans" screen has nothing
  focusable, so the focus stays on the rail there.
- English, Turkish and German: onboarding, home, link, app and settings screens at
  960 x 540 dp; the texts fit. The rail grows with its longest label ("Einstellungen" in
  German), keeps at least 16 dp between label and focus ring, and the content moves right by
  the same amount; in English it stays 80 dp wide.

- Reanalysis: on the TV emulator a UI test focuses "Reanalyze on VirusTotal", sends D-pad
  centre and gets the confirmation dialog (English, Turkish, German). The same test cannot run on
  a phone or tablet: those start in touch mode, where Android gives buttons no focus, so it is
  skipped there.

Known limitations on TV:

- Scanning installed apps, links and the API key setup work as on a phone, but typing an API key
  on a TV keyboard is slow. Pasting is not possible on most TVs.
- Not tested on physical devices (for example Chromecast with Google TV, Xiaomi Mi Box), on
  4K TV profiles, or with the TV accessibility services (TalkBack).

## Wear OS

Veto is not a standalone watch app. The watch side is a companion built on Android's own
notification bridging:

- **Results on the watch:** The result notifications (single scan, app check, upload batch) are
  ordinary notifications. A watch paired with the phone through the Wear OS companion app mirrors
  them, so a finished scan can be read on the wrist and opened on the phone.
- **Progress stays on the phone:** The ongoing progress notifications are marked local-only, so
  the watch does not buzz for every progress update.
- **Phone APK on a watch:** If the APK is installed on a watch anyway (for example with adb), it
  shows a short screen that says Veto runs on the phone and that results arrive as
  notifications, instead of a cut-off phone layout.

API key entry, file and app selection, hashing and the detailed reports stay on the phone. No
Google Play services library (Wearable Data Layer) is used, no server is involved and the API key
never leaves the phone. Google Play does not offer the app to watches, because it does not
declare `android.hardware.type.watch`.

What was checked: the universal APK on a Wear OS 5 emulator (API 34, small round profile,
384 x 384 px at 320 dpi = 192 x 192 dp). The notice screen appears in English, Turkish and German,
stays inside the round display and scrolls to the end of the text.

Not tested: mirroring of the result notifications to a paired watch. Pairing an emulator watch
needs the Wear OS companion app from Google Play on the phone emulator, which was not set up.
Notification bridging is a system feature; Veto does not control how a watch displays them.

Why there is no full watch app:

- It needs its own module, Wear Compose components, rotary input and a separate APK.
- The core tasks do not fit a watch: entering a 64-character API key, hashing and uploading APK
  files, and reading long multi-engine reports.
- Sharing live data between phone and watch apps needs the Wearable Data Layer from Google Play
  services, which this project does not use.

HarmonyOS watches (Huawei) and watches running other systems (for example many Xiaomi models)
do not run Wear OS apps. Supporting them would mean a separate app for each platform; this
project does not attempt that.

## Processor architectures (ABIs)

The release build is one universal APK. The app has no native code of its own; the only native
libraries come from AndroidX dependencies and are included for all four ABIs that those
libraries ship:

- `arm64-v8a`
- `armeabi-v7a`
- `x86`
- `x86_64`

There are no ABI splits. The ABI list was checked by reading the `lib/` entries of a locally
built release APK; see [BUILDING.md](../BUILDING.md). A universal APK covers these processor
types; it does not mean that every device with them is supported (the app still needs Android 11).

## GrapheneOS and hardened Android systems

Memory and process hardening such as `hardened_malloc`, memory tagging (on supported hardware),
secure app spawning and ASLR are features of the operating system and the hardware. Veto does
not implement them and cannot turn them on; it can only avoid getting in their way.

Review of the source (not a test on a GrapheneOS device):

- **Native code:** Veto has no JNI code. The two bundled native libraries are small AndroidX
  libraries (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`). No memory-tagging
  or allocator-related problems are known for them, but this was not verified on a device.
- **Permissions:** Internet, notifications, vibration, foreground service (data sync) and
  `QUERY_ALL_PACKAGES` (needed to list installed apps for scanning). No location, contacts,
  storage, camera or microphone permissions. Files are opened through the system file picker.
- **Components:** Only the main activity is exported (launcher entries and "share text").
  Services are not exported. Notification intents are immutable.
- **Network:** HTTPS only (cleartext traffic is disabled). There is no custom network security
  configuration, so with target SDK 36 only system certificate authorities are trusted, not
  user-installed ones. The VirusTotal API key is sent only to `virustotal.com` over HTTPS,
  including after redirects. No analytics, advertising or crash reporting SDKs.
- **Logging:** HTTP logging exists only in debug builds, and the `x-apikey` header is redacted
  there too. Release builds log no requests.
- **Shared links:** Another app can share a web address with Veto ("share text"). Veto shows the
  address and asks before sending it to VirusTotal; Cancel, Back or tapping outside sends
  nothing. The question is asked once per share: it does not come back after a rotation, and a
  restart from the recent-apps list does not repeat it.
- **Clipboard:** Veto does not read the clipboard on its own. On the link screen, "Paste URL"
  reads it once when tapped and puts the text into the field; nothing is sent until "Analyze
  link" is tapped.
- **Storage:** The API key is encrypted with an AES-256-GCM key in the Android Keystore and
  excluded from backups and device-to-device transfer.

No hardening change was needed from this review.

Not tested: running on a GrapheneOS device, with memory tagging enabled, or with Google Play
services absent. No GrapheneOS device or image was available. Veto does not use Google Play
services.

## Reanalysis on VirusTotal

A report has a "Reanalyze on VirusTotal" button. It uses the two documented VirusTotal API v3
endpoints `POST /files/{id}/analyse` and `POST /urls/{id}/analyse`, then `GET /analyses/{id}`
for the status, then reloads the report. Both endpoints are documented without a premium
marker, so they are expected to work with a free key; this was not tried with a real key.

- Requests go through the same HTTP client as every other call (API-key guard, request counter),
  reserve from the shared daily budget first, and take the same lock as scans, the app check
  and uploads, so only one VirusTotal operation runs at a time.
- The status card separates "Analysis requested" (accepted by VirusTotal, result pending; the
  report still shows the previous analysis) from "New analysis finished". The button is
  disabled while a request runs. One run costs at most 10 requests; the confirmation says so.
- Errors have their own texts: no API key, budget used up, rate limit (with the wait time from
  VirusTotal), key rejected (401/403), item no longer on VirusTotal (404), not accepted (other
  4xx), server error, network error. When VirusTotal accepted the request but fetching the
  result failed, the card says the analysis may still finish.
- The run continues when the report is closed. When it finishes, a saved scan is updated and a
  notification is shown (mirrored to a paired Wear OS watch like other result notifications).
  There is no reanalysis control on the watch itself.
- The run lives in memory. If Android ends the app while it waits, VirusTotal still finishes the
  analysis; reopening a saved report then loads the current result, because opening a saved
  report always refreshes it when a key is set.

Tests: 16 unit tests with a mocked backend (no network, no key, no quota; 2 of them are the bounded stress tests below) cover the state
sequence, errors, budget, lock and duplicate requests. 10 UI tests render the real results
screen with mocked states on emulators. TV: 10 of 10 in English, Turkish and German. Tablet: the
9 state tests pass in all three languages; the remote-control test is skipped there (TV only).
Phone: the 9 state tests pass in all three languages (run before the remote-control test was
added). **Not tested:**
a live reanalysis against VirusTotal (no API key was used).

## Robustness checks

Bounded checks, all on emulators with networking switched off (airplane mode; a ping confirmed
"Network is unreachable"), so random input could not send anything to VirusTotal:

| Check | Workload | Result |
|---|---|---|
| Random input, phone | Android `monkey`, 3 seeds × 5,000 events, 40 ms apart, app only | No crash or ANR in Veto; one process throughout; about 70 MB PSS afterwards |
| Language switching, phone | 12 per-app language changes (tr, de, en) with the app in front | No crash; same process |
| Large text, phone | Font scale 1.3, German onboarding | Text wraps, nothing clipped |
| Rotation, tablet | 20 rotations on the app list (German), then 3,000 random events including rotations | No crash or ANR; same process |
| Remote only, TV | 3,000 random D-pad and key events, no touch (Turkish) | No crash or ANR; about 103 MB PSS afterwards |
| Reanalysis flow (unit test) | 500 runs against a backend that fails at random (network errors, timeouts, 429, 4xx/5xx, malformed and empty bodies); 20 rounds of 50 concurrent starts | Every run ended in exactly one final state, stayed within 10 requests, released the lock and left no budget reservation behind |

These checks look for crashes and broken state; they do not measure battery use and do not
replace testing on physical devices. During the phone runs the debug build logged no HTTP
request and no `x-apikey` header.

## Languages

Veto ships in English (default), Turkish and German. All user-facing texts are Android string
resources, including notifications, accessibility labels and error messages. Counts use plural
resources ("1 app", "2 apps"; "1 App", "2 Apps"). Dates and file sizes follow the app language.
On Android 13 and later, the app language can be set separately in the system settings
(Apps > Veto > Language), because the build lists the shipped languages in the manifest. On
Android 11 and 12 the app follows the device language; there is no in-app language switch.

Error messages: the VirusTotal integration reports errors as fixed English sentences. The
interface recognises each of them and shows the translation instead, with HTTP status codes
kept as numbers. Messages that come from the network stack or the operating system (for
example "Unable to resolve host …") are not fixed texts; Veto shows a translated explanation
("No internet connection, or virustotal.com could not be found.") and the original message
below it as "Details". Unit tests check that every fixed message of the integration is
translated in Turkish and German.

Tested on emulators in all three languages: phone (411 x 914 dp), tablet in landscape and
portrait, Google TV (960 x 540 dp, D-pad) and Wear OS (round, 192 dp). Not tested on physical
devices or with right-to-left languages (none is shipped).
