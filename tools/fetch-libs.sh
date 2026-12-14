#!/usr/bin/env bash
#
# Fetch the Google Play Billing Library and the libraries it needs (2026-12-13, subscriptions).
#
# build-apk.sh has no Gradle and no network, so the billing library is downloaded here once, before
# the build, and unpacked into .deps/libs/ (git-ignored). CI runs this before ./build-apk.sh; run it
# yourself once before a local build, and again whenever tools/billing-deps/build.gradle changes.
#
#   ./tools/fetch-libs.sh
#
# Steps:
#   1. Gradle 9.6.0 (needed by Android Gradle plugin 9.5.3) is downloaded to .deps/gradle/ unless
#      GRADLE points at one already; the zip is checked against the SHA-256 pinned below.
#   2. tools/billing-deps/ (a resolver-only Gradle project) copies every AAR and JAR of
#      com.android.billingclient:billing and its dependencies into .deps/maven/.
#   3. tools/libs.py unpacks them into .deps/libs/ (jars, resources, manifests) for build-apk.sh.
#
# Needs network access to services.gradle.org, maven.google.com (dl.google.com) and Maven Central,
# a JDK 17+, an Android SDK with platforms;android-<compileSdk> (ANDROID_HOME), and python3.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

DEPS="$ROOT/.deps"
GRADLE_VERSION="9.6.0"
# sha256sum of gradle-9.6.0-bin.zip, downloaded from services.gradle.org on 2026-12-13.
GRADLE_SHA256="bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01"

mkdir -p "$DEPS"

if [ -z "${GRADLE:-}" ]; then
    GRADLE_HOME_DIR="$DEPS/gradle/gradle-$GRADLE_VERSION"
    GRADLE="$GRADLE_HOME_DIR/bin/gradle"
    if [ ! -x "$GRADLE" ]; then
        echo "==> download Gradle $GRADLE_VERSION"
        mkdir -p "$DEPS/gradle"
        ZIP="$DEPS/gradle/gradle-$GRADLE_VERSION-bin.zip"
        curl -fsSL -o "$ZIP" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
        echo "$GRADLE_SHA256  $ZIP" | sha256sum -c -
        ( cd "$DEPS/gradle" && unzip -q -o "$ZIP" )
        rm -f "$ZIP"
    fi
fi
echo "==> Gradle: $GRADLE"

# The Android Gradle plugin reads the SDK location from ANDROID_HOME or local.properties.
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
[ -d "$SDK" ] || { echo "error: Android SDK not found at $SDK (set ANDROID_HOME)" >&2; exit 1; }
export ANDROID_HOME="$SDK"

echo "==> resolve the billing library and its dependencies"
"$GRADLE" --no-daemon --no-configuration-cache --console=plain -q \
    -p "$ROOT/tools/billing-deps" copyDeps -PdepsOut="$DEPS/maven"

echo "==> unpack into .deps/libs"
python3 -I "$ROOT/tools/libs.py" prepare "$DEPS/maven" "$DEPS/libs"

echo
echo "Libraries ready in $DEPS/libs (list: $DEPS/libs/libraries.txt)"
