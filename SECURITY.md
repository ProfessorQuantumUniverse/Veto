# Security

Veto is a security tool, so it should be easy to check that the copy on your phone is the real one. This page lists where the genuine app comes from, how to verify it, and how to report a problem.

## Official sources

Veto is only published here:

| Source | Link |
| :--- | :--- |
| F-Droid | https://f-droid.org/packages/com.quantum_prof.vtscansuite/ |
| Google Play | https://play.google.com/store/apps/details?id=com.quantum_prof.vtscansuite |
| GitHub Releases | https://github.com/ProfessorQuantumUniverse/Veto/releases |
| Obtainium | Points to the GitHub Releases above |

The website is https://professorquantumuniverse.github.io/Veto/. It links to these sources and does not host APK files itself.

Any other website, file-sharing link, Telegram channel or "mod" offering a Veto APK is not from this project, even if it uses the same name, icon and package name.

## Verifying your copy

The APKs on GitHub Releases and on F-Droid are signed with the same developer key. F-Droid builds Veto from source and only publishes the result if it is byte-for-byte identical to the signed GitHub release ([reproducible build](https://f-droid.org/docs/Reproducible_Builds/)).

**Signing certificate SHA-256:**

```
A1:5A:53:19:48:0A:98:DA:0E:3A:B7:1D:3D:8D:68:4A:A3:A2:8E:16:8D:2D:15:63:7A:80:3C:BA:61:39:2D:F8
```

You can check it in several ways:

- **[AppVerifier](https://github.com/soupslurpr/AppVerifier)**: copy the block below, open Veto in AppVerifier's app list and paste it. It covers GitHub, F-Droid and Google Play installs.
  ```
  com.quantum_prof.vtscansuite
  A1:5A:53:19:48:0A:98:DA:0E:3A:B7:1D:3D:8D:68:4A:A3:A2:8E:16:8D:2D:15:63:7A:80:3C:BA:61:39:2D:F8
  72:09:12:F5:6D:1A:3F:14:14:0B:B8:98:CA:A8:87:DE:1B:90:00:0A:1E:C6:C3:55:65:A2:4D:6F:C7:C0:F6:65
  ```
- **Command line:**
  ```bash
  apksigner verify --print-certs veto_all-platforms.apk
  ```
  The line `Signer #1 certificate SHA-256 digest` must match the value above.

Copies installed from Google Play are signed by Google Play (Play App Signing) with a different key:

```
72:09:12:F5:6D:1A:3F:14:14:0B:B8:98:CA:A8:87:DE:1B:90:00:0A:1E:C6:C3:55:65:A2:4D:6F:C7:C0:F6:65
```

Because the keys differ, Android cannot update a Play install with an APK from GitHub or F-Droid, or the other way round. To switch, uninstall first.

Veto also checks its own signature when it starts. If the copy is signed with neither of the keys above, the home screen shows a notice that it is not an official build. A determined attacker can remove that check, so it complements the steps above but does not replace them.

Android also protects you after installation: an APK signed with a different key cannot be installed as an update over the genuine Veto. If Android refuses an "update" with a message about a conflicting or incompatible package, do not uninstall Veto to make room for it.

## What the genuine Veto does and does not do

Use this to spot a modified copy:

- Veto only talks to the VirusTotal API (`www.virustotal.com`). It has no server of its own.
- Veto **never** asks for "All files access" (`MANAGE_EXTERNAL_STORAGE`). Files are only read when you pick them yourself in the system file picker or share them to Veto.
- Veto does not ask to start on boot, and it only scans when you start it. The notification goes away when the scan ends. If you placed the widget, Android wakes Veto briefly to redraw it, for example after a restart or when an app is removed. The widget only reads stored results and sends nothing.
- Since version 4.0, Veto has the permission to request the removal of apps (`REQUEST_DELETE_PACKAGES`). It only opens Android's uninstall dialog, where you confirm or cancel.
- The genuine APK is about 5 MB and is not a debug build.

If a copy asks for broad file access or shows a permanent "protected" notification, it is not the genuine app.

## Unofficial copies found so far

Modified copies of Veto have been distributed outside the official sources. They are rebuilt from the public source code with code added, and they are signed with a different key. The official builds are not affected. This list is updated when new copies are reported.

| | |
| :--- | :--- |
| Seen since | December 2026 |
| Based on | Veto 2.3 |
| Signing certificate SHA-256 | `2f83f91d4ee2fcd9297420c46646a71ecaaedd21d751d972f5e05628feebb5ce` (generic "Android Debug" key) |
| APK SHA-256 | `b627b5bbae3ea6e10ad2917721444e230fc719192209c34545fcf41e78b7b62a` |
| Domains | `totalveto[.]site`, `vpnrapidsessionid0cfe3d553e54920ac33397e6558207de[.]site` |

If you installed Veto from anywhere else:

1. Uninstall it.
2. Revoke its file access first if it had any (Settings → Apps → Veto → Permissions).
3. Install Veto again from one of the official sources above.
4. Create a new VirusTotal API key, since the old one was entered into an untrusted app.

## How the app is hardened

- **One server only.** Every request goes to `virustotal.com` over HTTPS. Anything else is blocked inside the app, including redirects, and the API key is never sent anywhere else.
- **No user-installed certificates.** Only the system's certificate authorities are trusted, and `virustotal.com` is pinned to Google Trust Services. A certificate installed on the device cannot be used to read the traffic.
- **No new permissions or servers by accident.** CI fails when a change adds a permission, a host or a package source that is not on the reviewed lists in [`.github/surface/`](.github/surface/).

## Releases

Checklist for maintainers before each release:

1. Check the pins in `app/src/main/res/xml/network_security_config.xml` against https://pki.goog/roots.pem and move the `expiration` date about a year ahead. After that date the pinning switches itself off, so an outdated version keeps working if Google changes its certificate authorities.
2. Confirm the release APK is signed with the fingerprint above (`apksigner verify --print-certs`).

## Reporting a security issue

Please use [GitHub's private vulnerability reporting](https://github.com/ProfessorQuantumUniverse/Veto/security/advisories/new) for problems in Veto itself.

To report another unofficial copy, open an issue with the download link (written as `hxxps://` so it is not clickable) and the APK's SHA-256. Please do not attach the APK.
