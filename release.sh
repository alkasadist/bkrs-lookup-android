#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
tools="$sdk/build-tools/36.0.0"
keys="$HOME/.android/bkrs-lookup"
version=$(sed -n 's/^ *versionName = "\(.*\)"/\1/p' app/build.gradle.kts)
tag="v$version"
[[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]
[[ -z "$(git status --porcelain)" ]] || { echo "Commit changes first"; exit 1; }
./gradlew testDebugUnitTest lintDebug assembleRelease
apk=build/BKRS-Lookup.apk
mkdir -p build
"$tools/apksigner" sign --ks "$keys/release.p12" --ks-pass "file:$keys/password" \
    --out "$apk" app/build/outputs/apk/release/app-release-unsigned.apk
"$tools/apksigner" verify --print-certs "$apk"
shasum -a 256 "$apk"
if [[ "${1:-}" != "--publish" ]]; then exit 0; fi

# Transfer only the signed binary and source revision via a short-lived orphan ref.
# The release tag points to the source commit. No APK is committed to main.
source=$(git rev-parse HEAD)
binary=$(git hash-object -w "$apk")
revision=$(echo "$source" | git hash-object -w --stdin)
tree=$(printf '100644 blob %s\tBKRS-Lookup.apk\n100644 blob %s\tsource\n' "$binary" "$revision" | git mktree)
stage=$(git commit-tree "$tree" -m "Stage signed APK for $tag")
git push --atomic origin "$source:refs/heads/main" "$stage:refs/heads/apk-staging/$tag" "$source:refs/tags/$tag"
