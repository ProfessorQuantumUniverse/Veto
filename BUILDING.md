# Building Veto from source

Veto builds with the Gradle wrapper in this repository and needs no accounts, keys or private
repositories. Signing is a separate step and is not part of the build.

## Toolchain

| Component | Version | Where it is set |
|---|---|---|
| JDK | 17 | `app/build.gradle.kts` (Java and Kotlin target 17); CI uses Temurin 17 |
| Gradle | 9.4.1 | `gradle/wrapper/gradle-wrapper.properties` (the wrapper downloads it) |
| Android Gradle Plugin | 9.2.1 | `gradle/libs.versions.toml` |
| Kotlin | 2.0.21 (KSP 2.0.21-1.0.26) | `gradle/libs.versions.toml` |
| Android SDK | Platform 36 (`compileSdk`); build tools as chosen by the Android Gradle Plugin | `app/build.gradle.kts` |
| NDK | not needed | The app has no native code of its own |

`minSdk` is 30 (Android 11), `targetSdk` is 36.

All dependencies come from Google's Maven repository and Maven Central; the versions are fixed in
the build files. The first build downloads them, later builds work from the Gradle cache.

## Commands

Set `JAVA_HOME` to a JDK 17 and `ANDROID_HOME` (or `local.properties`) to an Android SDK with
platform 36, then run from the repository root:

```bash
./gradlew assembleDebug                         # debug APK
./gradlew testDebugUnitTest                     # unit tests
./gradlew lintDebug                             # lint (existing findings are in app/lint-baseline.xml)
./gradlew assembleRelease                       # unsigned release APK, shrunk with R8
```

On Windows use `gradlew.bat`. CI runs `lintDebug testDebugUnitTest assembleDebug`
(`.github/workflows/ci.yml`).

Outputs:

- `app/build/outputs/apk/debug/app-debug.apk`, signed with the local debug key.
- `app/build/outputs/apk/release/app-release-unsigned.apk`, not signed. Sign it yourself if you
  want to install it; the build does not contain or need a release key.

Build outputs and signing keys are ignored by Git and must not be committed.

## What is in the release APK

- One universal APK. The only native libraries come from AndroidX and are included for
  `arm64-v8a`, `armeabi-v7a`, `x86` and `x86_64`. There are no ABI splits.
- Dependency metadata is not embedded (`dependenciesInfo` is disabled for APK and bundle).
- The Git commit is not embedded (`vcsInfo { include = false }`). F-Droid builds the tagged source
  and compares the result with the published APK, so an embedded commit hash would always differ.
- Code is shrunk with R8 but not obfuscated (`-dontobfuscate`).

To check the ABIs yourself, list the native libraries in the APK:

```bash
unzip -l app/build/outputs/apk/release/app-release-unsigned.apk 'lib/*'
```

## Checking that a build is reproducible

A reproducible build means that the same source and toolchain produce the same APK, byte for byte
apart from the signature. F-Droid's guide: <https://f-droid.org/docs/Reproducible_Builds/>.

To compare two of your own builds:

```bash
./gradlew assembleRelease
cp app/build/outputs/apk/release/app-release-unsigned.apk /tmp/first.apk
./gradlew clean assembleRelease
cmp /tmp/first.apk app/build/outputs/apk/release/app-release-unsigned.apk && echo identical
```

To compare your build with a published, signed release APK, the signature has to be taken into
account, for example with `apksigcopier compare` from F-Droid's tools, or by copying the
signature from the published APK onto your build and comparing the result.

Things that commonly break reproducibility: a different JDK or SDK build tools version, a
different Gradle or plugin version, building from a commit other than the release tag, and local
changes. Build from a clean checkout of the tag with the toolchain above.

For example, to check the published 3.0.1 release against your own build of the tag:

```bash
git clone --depth 1 --branch 3.0.1 https://github.com/ProfessorQuantumUniverse/Veto.git
cd Veto && ./gradlew assembleRelease
# veto_all-platforms.apk is the APK attached to the GitHub release 3.0.1
apksigcopier compare veto_all-platforms.apk --unsigned app/build/outputs/apk/release/app-release-unsigned.apk \
  && echo "matches the published APK"
```

### Verification status

What has been checked, and what has not. Two build environments were used:

- **A:** Windows 11, JDK 17.0.21.1+2, Android SDK platform 36, repository in a Windows directory.
- **B:** Ubuntu 26.04 under WSL 2, OpenJDK 17.0.21.1+2 from Ubuntu, Android SDK platform 36 and
  build tools 36.0.0 installed from Google's command-line tools, a fresh clone in a different
  directory, separate Gradle cache.

Both use the same machine's hardware, so B is a second operating system and toolchain, not a
second machine.

| Check | Source | Result |
|---|---|---|
| Published release | Tag `3.0.1`, built in A and in B | Both unsigned APKs have SHA-256 `e47eb82e…f669` and `apksigcopier compare` against the published `veto_all-platforms.apk` (SHA-256 `d0644efb…dfff`) reports a match. |
| Same machine, twice | This change (commit `2efc6c9`), built twice in A, the second time after `./gradlew clean` | Byte-identical, SHA-256 `9f2a2f2d…9177` |
| Second environment | This change (commit `2efc6c9`), fresh clone built in B | Byte-identical to A, SHA-256 `9f2a2f2d…9177` |

The hashes of this change hold only for the exact tree that was tested; any later edit gives a
new hash, so repeat the check before tagging a release.

What this does not show:

- It is not F-Droid's own verification. F-Droid builds and verifies releases on its build
  server; see the app's page on F-Droid for the status of each version.
- This change has no release yet, so there is no published APK to compare it with.
- The builds were not repeated on a different physical machine or with a different JDK vendor.
