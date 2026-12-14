#!/usr/bin/env bash
#
# Audio Everything Pro build script (renamed 2026-12-14 from Audio Equalizer Pro; 2026-12-08 from "Kokerqualizer build script") — no Gradle, no wrapper, no network.
#
# Pipeline: aapt2 compile -> aapt2 link -> javac -> d8 -> zip -> zipalign -> apksigner
#
# Usage:
#   ./build-apk.sh                 # installable APK: debug keystore, generated on first use
#   ./build-apk.sh --unsigned      # unsigned, aligned APK (inspection only — not installable)
#   KEYSTORE=release.jks KEYSTORE_PASS=... KEY_ALIAS=... KEY_PASS=... ./build-apk.sh
#
# The debug keystore lives at $DEBUG_KEYSTORE (default ~/.android/debug.keystore) and uses the
# standard android/androiddebugkey identity, so repeated local and CI builds share one signature
# and `adb install -r` can replace the previous build.
#
# Requires an Android SDK with build-tools and a platform, and a JDK (11+).
# See docs/BUILDING.md.
#
# 2026-12-13: the Google Play Billing Library (subscriptions) and the libraries it needs come from
# .deps/libs/, which ./tools/fetch-libs.sh fills (it needs the network; this script still doesn't).
# Run that once before the first build. Override the folder with LIBS_DIR=...

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

UNSIGNED=0
for arg in "$@"; do
    case "$arg" in
        --unsigned) UNSIGNED=1 ;;
        -h|--help) sed -n '2,20p' "$0"; exit 0 ;;
        *) echo "Unknown argument: $arg" >&2; exit 2 ;;
    esac
done

PROPS="app.properties"
[ -f "$PROPS" ] || { echo "error: $PROPS not found" >&2; exit 1; }

prop() {
    # Last wins, so a trailing override in the file behaves as expected.
    sed -n "s/^[[:space:]]*$1[[:space:]]*=[[:space:]]*//p" "$PROPS" | tr -d '\r' | tail -n 1
}

VERSION_CODE="$(prop versionCode)"
VERSION_NAME="$(prop versionName)"
MIN_SDK="$(prop minSdk)"
TARGET_SDK="$(prop targetSdk)"
COMPILE_SDK="$(prop compileSdk)"
# 2026-12-08: the installed package ID. Empty = keep the manifest package.
APPLICATION_ID="$(prop applicationId)"

for v in VERSION_CODE VERSION_NAME MIN_SDK TARGET_SDK COMPILE_SDK; do
    if [ -z "${!v}" ]; then
        echo "error: $v missing from $PROPS (targetSdk/compileSdk are required — see docs/BUILDING.md)" >&2
        exit 1
    fi
done

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
[ -d "$SDK" ] || { echo "error: Android SDK not found at $SDK (set ANDROID_HOME)" >&2; exit 1; }

ANDROID_JAR="$SDK/platforms/android-$COMPILE_SDK/android.jar"
[ -f "$ANDROID_JAR" ] || { echo "error: missing $ANDROID_JAR — install platforms;android-$COMPILE_SDK" >&2; exit 1; }

BUILD_TOOLS="$(ls -d "$SDK"/build-tools/*/ 2>/dev/null | sort -V | tail -n 1 || true)"
[ -n "$BUILD_TOOLS" ] || { echo "error: no build-tools installed under $SDK/build-tools" >&2; exit 1; }
BUILD_TOOLS="${BUILD_TOOLS%/}"

AAPT2="$BUILD_TOOLS/aapt2"
D8="$BUILD_TOOLS/d8"
ZIPALIGN="$BUILD_TOOLS/zipalign"
APKSIGNER="$BUILD_TOOLS/apksigner"

for tool in "$AAPT2" "$D8" "$ZIPALIGN" "$APKSIGNER"; do
    [ -x "$tool" ] || { echo "error: $tool not executable — check build-tools in $BUILD_TOOLS" >&2; exit 1; }
done
command -v javac >/dev/null || { echo "error: javac not on PATH (install a JDK)" >&2; exit 1; }
command -v zip   >/dev/null || { echo "error: zip not on PATH" >&2; exit 1; }
command -v python3 >/dev/null || { echo "error: python3 not on PATH (tools/libs.py merges the library manifests)" >&2; exit 1; }

# 2026-12-13: Play Billing Library and its dependencies (see the header and tools/fetch-libs.sh).
LIBS_DIR="${LIBS_DIR:-$ROOT/.deps/libs}"
for f in jars.txt res.txt packages.txt manifests.txt; do
    [ -f "$LIBS_DIR/$f" ] || { echo "error: $LIBS_DIR/$f missing: run ./tools/fetch-libs.sh first" >&2; exit 1; }
done
LIB_JARS=()
while IFS= read -r line; do [ -n "$line" ] && LIB_JARS+=("$line"); done < "$LIBS_DIR/jars.txt"
LIB_CP="$(IFS=:; echo "${LIB_JARS[*]}")"
EXTRA_PACKAGES="$(paste -sd: "$LIBS_DIR/packages.txt")"

OUT="$ROOT/build"
GEN="$OUT/gen"
CLASSES="$OUT/classes"
DEX="$OUT/dex"
# 2026-12-08 renamed; old: DIST="$OUT/kokerqualizer-$VERSION_NAME.apk"
DIST="$OUT/audio-everything-pro-$VERSION_NAME.apk"

rm -rf "$OUT"
mkdir -p "$GEN" "$CLASSES" "$DEX"

echo "==> Audio Everything Pro $VERSION_NAME ($VERSION_CODE)  minSdk=$MIN_SDK targetSdk=$TARGET_SDK compileSdk=$COMPILE_SDK"
echo "==> SDK $SDK"
echo "==> build-tools $BUILD_TOOLS"

echo "==> aapt2 compile"
"$AAPT2" compile --dir res -o "$OUT/res.zip"

# 2026-12-13: library resources (Play services, AndroidX). They are linked first, as overlays the
# app's own resources can override; lib-res.txt keeps the order for tools/build-aab.sh.
echo "==> aapt2 compile (libraries)"
LIB_RES_ARGS=()
: > "$OUT/lib-res.txt"
n=0
while IFS=$'\t' read -r pkg dir; do
    [ -n "$dir" ] || continue
    n=$((n + 1))
    "$AAPT2" compile --dir "$dir" -o "$OUT/lib-res-$n.zip"
    LIB_RES_ARGS+=(-R "$OUT/lib-res-$n.zip")
    echo "$OUT/lib-res-$n.zip" >> "$OUT/lib-res.txt"
done < "$LIBS_DIR/res.txt"
echo "==> $n libraries with resources"

# 2026-12-11: Podcast Index credentials come from the environment (CI secrets), never the source.
# They go into an overlay that replaces the empty strings in res/values/podcastindex.xml.
PI_OVERLAY=()
if [ -n "${PODCASTINDEX_API_KEY:-}" ] && [ -n "${PODCASTINDEX_API_SECRET:-}" ]; then
    PI_RES="$OUT/pi-res/values"
    mkdir -p "$PI_RES"
    xml_escape() { printf '%s' "$1" | sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g' -e "s/'/\\\\'/g" -e 's/"/\\"/g'; }
    {
        echo '<?xml version="1.0" encoding="utf-8"?>'
        echo '<resources>'
        echo "    <string name=\"podcastindex_api_key\" translatable=\"false\">$(xml_escape "$PODCASTINDEX_API_KEY")</string>"
        echo "    <string name=\"podcastindex_api_secret\" translatable=\"false\">$(xml_escape "$PODCASTINDEX_API_SECRET")</string>"
        echo '</resources>'
    } > "$PI_RES/podcastindex.xml"
    "$AAPT2" compile --dir "$OUT/pi-res" -o "$OUT/pi-res.zip"
    PI_OVERLAY=(-R "$OUT/pi-res.zip")
    echo "==> Podcast Index key: set"
else
    echo "==> Podcast Index key: not set (podcast search will say it isn't set up)"
fi

# 2026-12-13: the app manifest plus what the libraries declare (billing permission, Play Store
# <queries>, ProxyBillingActivity, Play services version, ...). Package IDs in it use the installed
# applicationId.
MERGED_MANIFEST="$OUT/AndroidManifest.merged.xml"
python3 -I "$ROOT/tools/libs.py" merge-manifest AndroidManifest.xml "$LIBS_DIR" "$MERGED_MANIFEST" \
    "${APPLICATION_ID:-$(sed -n 's/.*package="\([^"]*\)".*/\1/p' AndroidManifest.xml | head -n 1)}"

echo "==> aapt2 link"
# 2026-12-08: --rename-manifest-package sets the installed package ID from app.properties while
# R and the Java classes stay in the manifest's own package (--custom-package keeps R there).
RENAME_ARGS=()
if [ -n "$APPLICATION_ID" ]; then
    MANIFEST_PKG="$(sed -n 's/.*package="\([^"]*\)".*/\1/p' AndroidManifest.xml | head -n 1)"
    RENAME_ARGS=(--rename-manifest-package "$APPLICATION_ID" --custom-package "$MANIFEST_PKG")
    echo "==> package ID $APPLICATION_ID (code package $MANIFEST_PKG)"
fi
"$AAPT2" link \
    -A assets \
    -o "$OUT/base.apk" \
    -I "$ANDROID_JAR" \
    --manifest "$MERGED_MANIFEST" \
    ${LIB_RES_ARGS[@]+"${LIB_RES_ARGS[@]}"} \
    -R "$OUT/res.zip" \
    ${PI_OVERLAY[@]+"${PI_OVERLAY[@]}"} \
    --java "$GEN" \
    --extra-packages "$EXTRA_PACKAGES" \
    --min-sdk-version "$MIN_SDK" \
    --target-sdk-version "$TARGET_SDK" \
    --version-code "$VERSION_CODE" \
    --version-name "$VERSION_NAME" \
    --auto-add-overlay \
    ${RENAME_ARGS[@]+"${RENAME_ARGS[@]}"}

echo "==> javac"
# 2026-12-13: library jars on the class path; --release 11 (was 8) so javac can read library classes
# built for Java 11. d8 turns Java 11 bytecode into dex for minSdk 28 the same way.
# old: javac --release 8 -Xlint:-options -encoding UTF-8 \
# old:     -classpath "$ANDROID_JAR" \
# shellcheck disable=SC2046
javac --release 11 -Xlint:-options -encoding UTF-8 \
    -classpath "$ANDROID_JAR:$LIB_CP" \
    -d "$CLASSES" \
    $(find java "$GEN" -name '*.java' | sort)

echo "==> d8"
# 2026-12-13: the library jars are dexed with the app; the result can be more than one dex file
# (classes.dex, classes2.dex, ...), all packaged below.
# shellcheck disable=SC2046
"$D8" --release --min-api "$MIN_SDK" --lib "$ANDROID_JAR" --output "$DEX" \
    $(find "$CLASSES" -name '*.class' | sort) \
    "${LIB_JARS[@]}"

echo "==> package classes*.dex"
# old: ( cd "$DEX" && zip -q -j "$OUT/base.apk" classes.dex )
( cd "$DEX" && zip -q -j "$OUT/base.apk" classes*.dex )

DEBUG_KEYSTORE="${DEBUG_KEYSTORE:-$HOME/.android/debug.keystore}"
DEBUG_KS_PASS="android"
DEBUG_KS_ALIAS="androiddebugkey"

if [ "$UNSIGNED" -eq 1 ]; then
    "$ZIPALIGN" -f -p 4 "$OUT/base.apk" "$DIST"
    echo "==> unsigned APK: installable only after you sign it yourself"
elif [ -n "${KEYSTORE:-}" ]; then
    echo "==> sign with $KEYSTORE"
    : "${KEYSTORE_PASS:?set KEYSTORE_PASS}"
    : "${KEY_ALIAS:?set KEY_ALIAS}"
    KEY_PASS="${KEY_PASS:-$KEYSTORE_PASS}"
    "$ZIPALIGN" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"
    "$APKSIGNER" sign \
        --ks "$KEYSTORE" \
        --ks-pass "pass:$KEYSTORE_PASS" \
        --ks-key-alias "$KEY_ALIAS" \
        --key-pass "pass:$KEY_PASS" \
        --out "$DIST" \
        "$OUT/aligned.apk"
    "$APKSIGNER" verify --print-certs "$DIST"
else
    # No release key: sign with the shared debug identity so the APK can be sideloaded. Android
    # refuses to install an unsigned APK, so an unsigned default output was only good for
    # inspection while pretending to be a debug build.
    echo "==> no KEYSTORE set — signing with the debug keystore (not for release)"
    if [ ! -f "$DEBUG_KEYSTORE" ]; then
        command -v keytool >/dev/null 2>&1 || {
            echo "error: keytool not found; a JDK is required to create $DEBUG_KEYSTORE" >&2
            echo "       pass --unsigned for an inspection-only APK" >&2
            exit 1
        }
        mkdir -p "$(dirname "$DEBUG_KEYSTORE")"
        keytool -genkeypair -v \
            -keystore "$DEBUG_KEYSTORE" \
            -storepass "$DEBUG_KS_PASS" -keypass "$DEBUG_KS_PASS" \
            -alias "$DEBUG_KS_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
            -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1 \
            || { echo "error: could not create $DEBUG_KEYSTORE" >&2; exit 1; }
        echo "==> created $DEBUG_KEYSTORE"
    fi
    "$ZIPALIGN" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"
    "$APKSIGNER" sign \
        --ks "$DEBUG_KEYSTORE" \
        --ks-pass "pass:$DEBUG_KS_PASS" \
        --ks-key-alias "$DEBUG_KS_ALIAS" \
        --key-pass "pass:$DEBUG_KS_PASS" \
        --out "$DIST" \
        "$OUT/aligned.apk"
    "$APKSIGNER" verify --print-certs "$DIST"
fi

# sed reads the whole stream: `head` would close the pipe early, and under `pipefail` the
# resulting SIGPIPE made a successful build exit 141 before the checksum was written.
echo "==> verify manifest"
"$AAPT2" dump badging "$DIST" | sed -n '1,3p'

( cd "$OUT" && sha256sum "$(basename "$DIST")" > SHA256SUMS.txt )

echo
echo "APK:      $DIST"
echo "Checksum: $OUT/SHA256SUMS.txt"
