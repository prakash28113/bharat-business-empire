#!/usr/bin/env bash
# Builds and verifies a local closed-Alpha candidate. Never contacts Play or uploads a file.
set -euo pipefail
if [[ $# != 4 ]]; then
  echo "Usage: $0 DRAFT_COMMIT VERIFIED_PLAY_MAX UNUSED_NEW_CODE EXPECTED_UPLOAD_CERT_SHA256" >&2
  exit 2
fi
source_commit=$1
highest=$2
version=$3
certificate=${4//:/}
if [[ ! $source_commit =~ ^[a-f0-9]{40}$ || ! $highest =~ ^(0|[1-9][0-9]{0,9})$ || ! $version =~ ^[1-9][0-9]{0,9}$ || ! $certificate =~ ^[A-Fa-f0-9]{64}$ ]]; then
  echo "Pass the exact source commit, verified Play codes and upload SHA-256." >&2
  exit 2
fi
if (( highest >= version || version <= 20 || version > 2100000000 )); then
  echo "Choose an unused version above both the verified Play maximum and build 20." >&2
  exit 2
fi

root=$(cd "$(dirname "$0")/../..";pwd)
cd "$root"
if [[ "$(git rev-parse HEAD)" != "$source_commit" || -n "$(git status --porcelain)" ]]; then
  echo "Use a clean checkout pinned to the reviewed source." >&2
  exit 2
fi
if [[ ! -f "${BBE_KEYSTORE_FILE:-}" || -z "${BBE_KEYSTORE_PASSWORD:-}" || -z "${BBE_KEY_ALIAS:-}" || -z "${BBE_KEY_PASSWORD:-}" ]]; then
  echo "Set the existing authorized upload key in the signing environment. Do not send signing secrets in chat." >&2
  exit 2
fi
[[ -f "${BUNDLETOOL_JAR:-}" ]] || { echo "Point BUNDLETOOL_JAR at the prepared offline BundleTool." >&2; exit 2; }
out=$(mktemp -d "${TMPDIR:-/tmp}/gully-alpha-signed.XXXXXX")
trap 'rm -rf "$out"' EXIT
"${GRADLE_BIN:-./gradlew}" --no-daemon --offline -PgullyClosedAlphaSupply=true -PgullyClosedAlphaVersionCode="$version" \
  :app:testProductionDebugUnitTest :app:bundleProductionRelease >"$out/build.log"
source_file=app/build/outputs/bundle/productionRelease/app-production-release.aab
test -s "$source_file"
candidate="$out/Gully-Tycoon-Closed-Alpha-$version-${source_commit:0:8}.aab"
cp "$source_file" "$candidate"
j="${JAVA_HOME:+$JAVA_HOME/bin/}java"
actual=$("$j" tools/alpha/VerifyBundleSigner.java "$candidate")
if [[ "${actual,,}" != "${certificate,,}" ]]; then
  echo "Rejected: signer is not the verified Play upload certificate." >&2
  exit 1
fi
"$j" -jar "$BUNDLETOOL_JAR" validate --bundle="$candidate" >"$out/bundletool.log"
"$j" -jar "$BUNDLETOOL_JAR" dump manifest --module=base --bundle="$candidate" >"$out/manifest.xml"
PYTHONPATH=tools/alpha python3 - "$out/manifest.xml" "$highest" "$version" <<'PY'
from pathlib import Path
import sys
from preflight import FLAGS, validate_manifest
p, highest, expected = sys.argv[1:]
flags = {flag: flag == "SUPPLY_TRIAL_BUILD" for flag in FLAGS}
assert validate_manifest(Path(p).read_text(),int(highest),flags)==int(expected)
PY
sha256sum "$candidate" > "$out/SHA256SUMS.txt"
trap - EXIT
printf 'Built and checked %s\n' "$candidate"
printf 'No Play action taken. This is not verification of purchase, saves or rollout readiness.\n'
