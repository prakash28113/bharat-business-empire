#!/usr/bin/env python3
"""Offline, closed-Alpha-only packaging checks. Never uploads, signs, or declares release approval."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
PACKAGE = "in.gullytycoon.game"
CHECKS = (
    "non_city_scope", "mumbai_hyderabad_scope", "upgrade_and_paid_entitlements",
    "physical_device_and_localization", "play_test_purchase_and_cloud_restore",
    "privacy_and_account_deletion", "existing_closed_alpha_track",
)

def require(condition, message):
    if not condition:
        raise ValueError(message)

def sha256(path):
    digest = hashlib.sha256()
    with path.open("rb") as f:
        for block in iter(lambda: f.read(131072), b""):
            digest.update(block)
    return digest.hexdigest()

def fingerprint(value):
    require(isinstance(value, str), "Invalid upload certificate fingerprint")
    value = value.replace(":", "").lower()
    require(re.fullmatch(r"[a-f0-9]{64}", value), "Invalid upload certificate fingerprint")
    return value

def validate_record(record, actual_digest):
    require(isinstance(record, dict), "Expected a verified evidence record")
    require(record.get("track") == "alpha", "Only the existing closed Alpha is in scope")
    maximum = record.get("highest_play_version_code")
    require(type(maximum) is int and 0 <= maximum < 2100000000, "Missing verified highest Play version code")
    require(record.get("bundle_sha256") == actual_digest, "Evidence does not match these exact bundle bytes")
    revision = record.get("source_commit")
    require(isinstance(revision, str) and re.fullmatch(r"[0-9a-f]{40}", revision), "Missing exact review commit")
    signer = fingerprint(record.get("upload_certificate_sha256"))
    evidence = record.get("verified_checks")
    require(isinstance(evidence, dict), "Missing release evidence")
    for key in CHECKS:
        ref = evidence.get(key)
        require(isinstance(ref, str) and ref.strip() and ref.strip().lower() not in {"none", "pending", "todo", "tbd", "pass"},
                f"Missing specific evidence for {key}")
    return maximum, signer

def validate_manifest(body, maximum):
    try:
        root = ET.fromstring(body)
    except ET.ParseError as e:
        raise ValueError("BundleTool returned an unreadable manifest") from e
    require(root.tag == "manifest" and root.get("package") == PACKAGE, "Not the existing Gully Tycoon Play package")
    version = root.get(ANDROID + "versionCode", "")
    require(version.isascii() and version.isdecimal(), "Invalid versionCode")
    version = int(version)
    require(maximum < version <= 2100000000, "Version code does not exceed the verified highest Play code")
    require(root.get(ANDROID + "versionCodeMajor", "0") == "0", "Unsupported versionCodeMajor")
    app = root.find("application")
    require(app is not None, "Missing application declaration")
    for field in ("debuggable", "testOnly"):
        require(app.get(ANDROID + field, "false") == "false", f"Rejected {field} bundle")
    return version

def run(args):
    result = subprocess.run(args, capture_output=True, text=True, timeout=100, check=False)
    require(result.returncode == 0, f"Offline checker failed: {result.stderr.strip()[:280] or result.stdout.strip()[:280]}")
    return result.stdout

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("bundle", type=Path)
    p.add_argument("verified_evidence", type=Path)
    p.add_argument("--bundletool", type=Path, required=True)
    p.add_argument("--java", default="java")
    options = p.parse_args()
    try:
        bundle = options.bundle.resolve(strict=True)
        require(bundle.suffix == ".aab", "Use the signed app bundle, not an APK")
        digest = sha256(bundle)
        record = json.loads(options.verified_evidence.read_text())
        maximum, expected = validate_record(record, digest)
        signer_check = Path(__file__).resolve().with_name("VerifyBundleSigner.java")
        signer = run([options.java, str(signer_check), str(bundle)]).strip()
        require(signer == expected, "Bundle signer does not match the verified Play upload certificate")
        bundletool = [options.java, "-jar", str(options.bundletool.resolve(strict=True))]
        run(bundletool + ["validate", "--bundle=" + str(bundle)])
        xml = run(bundletool + ["dump", "manifest", "--module=base", "--bundle=" + str(bundle)])
        version = validate_manifest(xml, maximum)
        require(sha256(bundle) == digest, "Bundle changed during verification")
        print(f"Offline package checks passed for {PACKAGE} version code {version}. No Play action taken.")
        print("Evidence references must still be verified by the release operator; this is not release approval.")
    except (OSError, ValueError, subprocess.TimeoutExpired) as e:
        print(f"BLOCKED: {e}", file=sys.stderr)
        return 1
    return 0

if __name__ == "__main__":
    sys.exit(main())
