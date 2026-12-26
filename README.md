<div align="center">

<img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="100%" alt="Veto, the open source VirusTotal client"/>

# Veto

### An open source VirusTotal client for Android

Free and open source. Bring your own VirusTotal API key to scan files, links, and installed applications against over 70 engines, built with a Material 3 interface. No accounts, no tracking, no ads.

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![minSdk](https://img.shields.io/badge/minSdk-30-4A50E0?style=flat-square)](https://developer.android.com/tools/releases/platforms)

<!-- INSTALL BUTTONS START -->
<p align="center">
  <a href="https://f-droid.org/packages/com.quantum_prof.vtscansuite/"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80"></a>
  <a href="https://play.google.com/store/apps/details?id=com.quantum_prof.vtscansuite"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80"></a>
  <a href="https://github.com/ProfessorQuantumUniverse/Veto/releases/latest"><img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" alt="Get it on GitHub" height="80"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/ProfessorQuantumUniverse/Veto"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a>
</p>
<!-- INSTALL BUTTONS END -->

<sub>These are the only official sources. <a href="SECURITY.md#verifying-your-copy">How to verify your copy</a></sub>

</div>

---

## What is Veto?

Veto is an Android client for VirusTotal. Submit a file, a link, or an installed application to view real-time analysis results. The application displays a clear report ranging from a single unified verdict to the complete set of fields returned by the service.

The project is free and open source, containing no user accounts, tracking systems, or advertising. Because users supply their own VirusTotal API key, all scans run directly under their personal account without being routed through intermediate third-party servers.

---

## Screenshots

<div align="center">
<table>
  <tr>
    <td><img src="docs/store/screenshots/home.png" width="200" alt="Home screen with the ring of installed apps"/></td>
    <td><img src="docs/store/screenshots/three-vetoes.png" width="200" alt="Example report with three vetoes"/></td>
    <td><img src="docs/store/screenshots/engine.png" width="200" alt="One engine and its result in the ring"/></td>
  </tr>
</table>
<table>
  <tr>
    <td><img src="docs/store/screenshots/apps.png" width="200" alt="List of installed apps with their results"/></td>
    <td><img src="docs/store/screenshots/upload-question.png" width="200" alt="Question before a file is uploaded"/></td>
    <td><img src="docs/store/screenshots/settings.png" width="200" alt="Settings with the choice of wording"/></td>
  </tr>
</table>
</div>

---

## Feature Set

* **Scan Capability:** Scan installed apps, local files, or target URLs.
* **Multi-Engine Aggregation:** Combines diagnostics from over 70 antivirus engines.
* **Dual Reporting Modes:** Quick mode for rapid verification summaries, and Detailed mode for deep inspection.
* **Contextual Explanations:** Explanatory text is available for every section, with a setting to hide explanations if desired.
* **High-Fidelity Reports:** Displays file hashes, threat classifications, history, community votes, sandbox behaviors, YARA matches, Android application internals, and all additional API payload fields.
* **Background Execution:** Real-time upload and analysis progress tracking that persists inside a background service.
* **Offline Access:** Saves reports locally to allow review at a later time, even without an internet connection.
* **Rate Limit Warnings:** Displays clear notifications when the local API key reaches its rate limit.
* **Theming:** Full Material 3 support with dynamic system colors, supporting both light and dark themes.

---

### Core Architecture Implementation Details

* **State Synchronization:** The application scoped `ScanManager` serves as the centralized source of truth for all scanning states. This ensures that the user interface remains synchronized whether the app is active in the foreground, suspended in the background, or destroyed by the operating system.
* **Resilient Polling:** The app polls the `/analyses/{id}` endpoint using a six-minute wall clock cap. If a rate limit response is encountered, the process waits rather than failing. The report is re-fetched until the results are populated, returning a structured failure state if the timeout limit is reached.
* **Process Lifecycle:** While the `ScanState` resides within the `ScanManager` to survive Activity destruction, `ScanService` maintains the process lifecycle during active operations and manages ongoing and completion notifications.
* **Full Fidelity Parsing:** Common fields are captured using typed models, while the complete raw `attributes` JSON is retained via a custom serializer. This allows the Detailed report view to render all returned fields, including any new fields added to the API payload over time.

---

## Tech Stack

| Layer | Technology | Role in Project |
| :--- | :--- | :--- |
| **Language** | Kotlin | Primary programming language |
| **UI Framework** | Jetpack Compose | Declarative UI structure |
| **Design System** | Material 3 | Visual styling, dynamic systems coloring, and extended icons |
| **Dependency Injection** | Hilt | Dependency management |
| **Networking** | Retrofit & OkHttp | HTTP communication with the VirusTotal API |
| **Serialization** | `kotlinx.serialization` | Type-safe JSON parsing and custom attribute preservation |
| **Asynchrony** | Kotlin Coroutines | Asynchronous programming and background processing |
| **Persistence** | Jetpack DataStore | Dynamic settings storage and saved scan reports |
| **Compatibility** | SDK 30 to 36 | Compiled with JDK 17, minSdk 30, targetSdk 36 |

---

## Project Structure

```
└── app/src/main/java/com/quantum_prof/vtscansuite/
    ├── data/          # Models, remote API, and repository implementation
    ├── domain/        # Repository interface and business use cases
    ├── di/            # Hilt dependency injection modules
    ├── scan/          # ScanManager, ScanService, and system notifications
    └── ui/            # UI components and presentation layers
        ├── intro/     # Splash screen and API key configuration
        ├── dashboard/ # Navigation hub: link, file, and app scanning modules
        ├── results/   # Quick and Detailed report visualizers
        ├── components/# Reusable UI elements and layouts
        ├── theme/     # Color, shapes, typography, and motion configurations
        └── util/      # Haptic feedback, gestures, and deep linking utilities
```

* Store listing assets and text resources are available in `fastlane/metadata/android/en-US/`.
* The store pictures are rendered from `docs/store/screenshots/` with `node website/store/render.mjs`.
* The website lives in `docs/`. Edit the pages in `website/pages/` and run `python website/build.py`.
* The launch film is rendered from code with `node website/film/render.mjs`.

---

## Getting Started

### Prerequisites
* Android Studio (latest stable version)
* JDK 17
* A free VirusTotal API key, which can be acquired at: https://www.virustotal.com/gui/my-apikey

### Build and Run

Clone the repository and compile the debug build using the command line:

```bash
git clone https://github.com/ProfessorQuantumUniverse/Veto.git
cd Veto
./gradlew :app:assembleDebug
```

Alternatively, open the root directory inside Android Studio and select the Run configuration.

On the initial launch, enter your VirusTotal API key in the introduction setup screen. The key is stored locally on your device, encrypted with an AES-256-GCM key from the Android Keystore, and excluded from cloud backup and device to device transfer. Free API keys are typically subject to a limit of four lookups per minute.

---

## Official Sources and Verification

Veto is published only on [F-Droid](https://f-droid.org/packages/com.quantum_prof.vtscansuite/), [Google Play](https://play.google.com/store/apps/details?id=com.quantum_prof.vtscansuite) and [GitHub Releases](https://github.com/ProfessorQuantumUniverse/Veto/releases) (also through Obtainium). APKs offered anywhere else are not from this project, even when they carry the same name and icon.

GitHub and F-Droid builds are signed with the same key. F-Droid rebuilds every release from source and only publishes it if the result matches the signed release exactly.

```
Signing certificate SHA-256 (GitHub, F-Droid)
A1:5A:53:19:48:0A:98:DA:0E:3A:B7:1D:3D:8D:68:4A:A3:A2:8E:16:8D:2D:15:63:7A:80:3C:BA:61:39:2D:F8

Signing certificate SHA-256 (Google Play)
72:09:12:F5:6D:1A:3F:14:14:0B:B8:98:CA:A8:87:DE:1B:90:00:0A:1E:C6:C3:55:65:A2:4D:6F:C7:C0:F6:65
```

The genuine app never asks for "All files access" and has no server of its own. See [SECURITY.md](SECURITY.md) for how to check your copy, known unofficial copies, and how to report a security issue.

---

## Privacy Policy

The application communicates exclusively with the VirusTotal API using the credentials you provide. Uploaded files, submitted URLs, and dynamic results are sent directly to VirusTotal's servers. The API key is stored locally on your device, encrypted with an AES-256-GCM key from the Android Keystore, and is excluded from cloud backup and device to device transfer, so it never leaves the device. HTTP logging is limited to debug builds and redacts the key header. Veto does not collect analytics data and contains no advertising SDKs.

---

## License

This project is licensed under the terms of the **GNU General Public License v3.0**.

### Key Terms of GPLv3:
* **Commercial use:** Permitted
* **Modification:** Permitted
* **Distribution:** Permitted
* **Source code disclosure:** Required upon distribution
* **Same license:** Modified code must also use GPLv3
* **Liability & Warranty:** None provided by authors

For more details, please see the [LICENSE](LICENSE) file in this repository.

---

<div align="center">
<a href="https://ko-fi.com/professorquantumuniverse"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Support me on Ko-fi" height="30"></a>
<br /><br />

Powered by the VirusTotal API. Not affiliated with or endorsed by VirusTotal.
</div>

## Star History

<a href="https://www.star-history.com/?repos=professorquantumuniverse%2Fveto&type=date&releases=&legend=bottom-right">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=professorquantumuniverse/veto&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=professorquantumuniverse/veto&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=professorquantumuniverse/veto&type=date&legend=top-left" />
 </picture>
</a>
