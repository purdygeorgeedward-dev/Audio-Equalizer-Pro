#!/usr/bin/env bash
#
# 2026-12-12: Android App Bundle (.aab) for Google Play ("Then build the aab.").
# Run after ./build-apk.sh, which leaves the compiled resources (build/res.zip, build/pi-res.zip)
# and build/dex/classes.dex. Pipeline: aapt2 link --proto-format -> module zip -> bundletool
# build-bundle -> jarsigner with the release key.
#
# Usage:
#   BUNDLETOOL=/path/bundletool-all.jar KEYSTORE=release.jks KEYSTORE_PASS=... KEY_ALIAS=... KEY_PASS=... tools/build-aab.sh
# Without KEYSTORE the bundle is left unsigned (Play only accepts it signed with the upload key).

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

prop() { sed -n "s/^[[:space:]]*$1[[:space:]]*=[[:space:]]*//p" app.properties | tr -d '\r' | tail -n 1; }
VERSION_CODE="$(prop versionCode)"
VERSION_NAME="$(prop versionName)"
MIN_SDK="$(prop minSdk)"
TARGET_SDK="$(prop targetSdk)"
COMPILE_SDK="$(prop compileSdk)"
APPLICATION_ID="$(prop applicationId)"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
ANDROID_JAR="$SDK/platforms/android-$COMPILE_SDK/android.jar"
BUILD_TOOLS="$(ls -d "$SDK"/build-tools/*/ 2>/dev/null | sort -V | tail -n 1)"
AAPT2="${BUILD_TOOLS%/}/aapt2"
: "${BUNDLETOOL:?set BUNDLETOOL to the bundletool-all jar}"

OUT="$ROOT/build"
[ -f "$OUT/res.zip" ] && [ -f "$OUT/dex/classes.dex" ] || { echo "error: run ./build-apk.sh first" >&2; exit 1; }
AAB_DIR="$OUT/aab"
rm -rf "$AAB_DIR"
mkdir -p "$AAB_DIR/module/manifest" "$AAB_DIR/module/dex"

PI_OVERLAY=()
[ -f "$OUT/pi-res.zip" ] && PI_OVERLAY=(-R "$OUT/pi-res.zip")

# 2026-12-13: Play Billing Library. build-apk.sh leaves the merged manifest, the compiled library
# resources (in link order) and the library package list; the bundle uses the same ones.
LIBS_DIR="${LIBS_DIR:-$ROOT/.deps/libs}"
[ -f "$OUT/AndroidManifest.merged.xml" ] && [ -f "$OUT/lib-res.txt" ] || { echo "error: run ./build-apk.sh first" >&2; exit 1; }
LIB_RES_ARGS=()
while IFS= read -r z; do [ -n "$z" ] && LIB_RES_ARGS+=(-R "$z"); done < "$OUT/lib-res.txt"
EXTRA_PACKAGES="$(paste -sd: "$LIBS_DIR/packages.txt")"
RENAME_ARGS=()
if [ -n "$APPLICATION_ID" ]; then
    MANIFEST_PKG="$(sed -n 's/.*package="\([^"]*\)".*/\1/p' AndroidManifest.xml | head -n 1)"
    RENAME_ARGS=(--rename-manifest-package "$APPLICATION_ID" --custom-package "$MANIFEST_PKG")
fi

echo "==> aapt2 link (proto format) $VERSION_NAME ($VERSION_CODE)"
"$AAPT2" link --proto-format \
    -A assets \
    -o "$AAB_DIR/base-proto.zip" \
    -I "$ANDROID_JAR" \
    --manifest "$OUT/AndroidManifest.merged.xml" \
    ${LIB_RES_ARGS[@]+"${LIB_RES_ARGS[@]}"} \
    -R "$OUT/res.zip" \
    ${PI_OVERLAY[@]+"${PI_OVERLAY[@]}"} \
    --java "$AAB_DIR/gen" \
    --extra-packages "$EXTRA_PACKAGES" \
    --min-sdk-version "$MIN_SDK" \
    --target-sdk-version "$TARGET_SDK" \
    --version-code "$VERSION_CODE" \
    --version-name "$VERSION_NAME" \
    --auto-add-overlay \
    ${RENAME_ARGS[@]+"${RENAME_ARGS[@]}"}

echo "==> module layout"
( cd "$AAB_DIR/module" && unzip -q "$AAB_DIR/base-proto.zip" )
mv "$AAB_DIR/module/AndroidManifest.xml" "$AAB_DIR/module/manifest/AndroidManifest.xml"
# old: cp "$OUT/dex/classes.dex" "$AAB_DIR/module/dex/classes.dex"
# 2026-12-13: every dex file (the libraries can make more than one).
cp "$OUT"/dex/classes*.dex "$AAB_DIR/module/dex/"
( cd "$AAB_DIR/module" && zip -q -r -D "$AAB_DIR/base.zip" . )

DIST="$OUT/audio-everything-pro-$VERSION_NAME.aab"
echo "==> bundletool build-bundle"
java -jar "$BUNDLETOOL" build-bundle --modules="$AAB_DIR/base.zip" --output="$DIST" --overwrite

if [ -n "${KEYSTORE:-}" ]; then
    echo "==> sign with $KEYSTORE"
    : "${KEYSTORE_PASS:?set KEYSTORE_PASS}"
    : "${KEY_ALIAS:?set KEY_ALIAS}"
    KEY_PASS="${KEY_PASS:-$KEYSTORE_PASS}"
    jarsigner -sigalg SHA256withRSA -digestalg SHA-256 \
        -keystore "$KEYSTORE" -storepass "$KEYSTORE_PASS" -keypass "$KEY_PASS" \
        "$DIST" "$KEY_ALIAS" >/dev/null
    jarsigner -verify "$DIST" | tail -n 1
    keytool -printcert -jarfile "$DIST" | sed -n '1,3p'
else
    echo "==> no KEYSTORE set: bundle left unsigned (Play needs it signed with the upload key)"
fi

echo "==> validate"
java -jar "$BUNDLETOOL" validate --bundle="$DIST" | head -n 20

( cd "$OUT" && sha256sum "$(basename "$DIST")" > SHA256SUMS-aab.txt )
echo
echo "AAB: $DIST"
