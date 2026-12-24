#!/usr/bin/env bash
# Wächter für die Angriffsfläche der App.
#
# Vergleicht zwei Dinge mit eingecheckten Listen und schlägt fehl, wenn sie abweichen:
#   1. die Berechtigungen im fertig gebauten APK  -> .github/surface/permissions.txt
#   2. alle Hosts, die in App-Code, Ressourcen und Build-Skripten vorkommen
#                                                  -> .github/surface/hosts.txt
#
# Eine neue Berechtigung oder ein neuer Server ist damit nie "nebenbei" in einem PR:
# Wer sie wirklich braucht, ergänzt die Liste im selben PR, und genau diese Zeile
# fällt dann im Review auf.
#
# Aufruf: .github/scripts/check-surface.sh <pfad/zur.apk>
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
surface="$root/.github/surface"
apk="${1:?Pfad zur APK fehlt}"
status=0

# --- 1. Berechtigungen -------------------------------------------------------------
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
aapt2="$(ls -d "$sdk"/build-tools/*/ 2>/dev/null | sort -V | tail -1)aapt2"
[ -x "$aapt2" ] || [ -x "$aapt2.exe" ] || { echo "aapt2 nicht gefunden (ANDROID_HOME=$sdk)"; exit 2; }
[ -x "$aapt2" ] || aapt2="$aapt2.exe"

actual_perms="$("$aapt2" dump permissions "$apk" \
  | sed -nE "s/^uses-permission: name='([^']+)'.*/\1/p" \
  | tr -d '\r' | sort -u)"
expected_perms="$(grep -vE '^\s*(#|$)' "$surface/permissions.txt" | tr -d '\r' | sort -u)"

if [ "$actual_perms" != "$expected_perms" ]; then
  echo "::error::Die Berechtigungen der App haben sich geändert."
  diff <(echo "$expected_perms") <(echo "$actual_perms") | sed -nE 's/^> /  NEU:     /p; s/^< /  ENTFERNT: /p'
  echo "Falls gewollt: .github/surface/permissions.txt im selben PR anpassen."
  status=1
else
  echo "Berechtigungen unverändert ($(echo "$actual_perms" | wc -l | tr -d ' '))."
fi

# --- 2. Hosts ----------------------------------------------------------------------
# Alles, was nach http(s)://host aussieht, in App-Quellen, Ressourcen und Build-Dateien.
# Alle Ordner unter app/src außer den Tests, damit auch supportOn und künftige dazugehören.
actual_hosts="$(cd "$root" && grep -rhoE 'https?\\?://[A-Za-z0-9.-]+' \
    $(find app/src -mindepth 1 -maxdepth 1 -type d ! -name 'test*' ! -name 'androidTest*') \
    app/build.gradle.kts build.gradle.kts settings.gradle.kts \
    gradle/libs.versions.toml gradle/wrapper/gradle-wrapper.properties \
    app/proguard-rules.pro 2>/dev/null \
  | sed -E 's#^https?\\?://##' | tr 'A-Z' 'a-z' | tr -d '\r' | sort -u)"
expected_hosts="$(grep -vE '^\s*(#|$)' "$surface/hosts.txt" | tr -d '\r' | tr 'A-Z' 'a-z' | sort -u)"

new_hosts="$(comm -13 <(echo "$expected_hosts") <(echo "$actual_hosts"))"
gone_hosts="$(comm -23 <(echo "$expected_hosts") <(echo "$actual_hosts"))"

if [ -n "$new_hosts" ]; then
  echo "::error::Neue Hosts in Code oder Build-Dateien:"
  echo "$new_hosts" | sed 's/^/  NEU:     /'
  echo "Falls gewollt: .github/surface/hosts.txt im selben PR anpassen."
  status=1
fi
if [ -n "$gone_hosts" ]; then
  echo "Hinweis: nicht mehr verwendet, kann aus hosts.txt raus:"
  echo "$gone_hosts" | sed 's/^/  /'
fi
[ -z "$new_hosts" ] && echo "Hosts unverändert ($(echo "$actual_hosts" | wc -l | tr -d ' '))."

# --- 3. Paketquellen ---------------------------------------------------------------
# Eine zusätzliche Maven-Quelle ist der einfachste Weg, fremden Code in den Build zu
# holen. google() und mavenCentral() tauchen nicht als URL auf, deshalb eigens prüfen.
actual_repos="$(cd "$root" && grep -hoE '\b(google|mavenCentral|gradlePluginPortal|mavenLocal|jcenter|maven|ivy|flatDir)\s*[({]' \
    settings.gradle.kts build.gradle.kts app/build.gradle.kts \
  | tr -d '\r' | sed -E 's/\s*[({]$//' | sort | uniq -c | sed -E 's/^\s+//' | sort)"
expected_repos="$(grep -vE '^\s*(#|$)' "$surface/repositories.txt" | tr -d '\r' | sort)"

if [ "$actual_repos" != "$(echo "$expected_repos" | sort)" ]; then
  echo "::error::Die Paketquellen in den Gradle-Dateien haben sich geändert."
  diff <(echo "$expected_repos" | sort) <(echo "$actual_repos") | sed -nE 's/^> /  JETZT:   /p; s/^< /  VORHER:  /p'
  echo "Falls gewollt: .github/surface/repositories.txt im selben PR anpassen."
  status=1
else
  echo "Paketquellen unverändert."
fi

exit $status
