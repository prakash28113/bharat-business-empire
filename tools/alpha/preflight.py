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
# Release contract checked against Google Play's December 2026 submission rules.
MIN_TARGET_SDK = 36
MIN_BILLING_MAJOR = 8
BILLING_METADATA = "com.google.android.play.billingclient.version"
BILLING_PERMISSION = "com.android.vending.BILLING"
FLAG_PREFIX = PACKAGE + ".flags."
FLAGS = ("GATE_TEST_BUILD", "SUPPLY_TRIAL_BUILD", "MUMBAI_PHASE2_BUILD", "MUMBAI_PHASE3_BUILD", "MANAGER_CHECKOUT_BUILD")
MANAGER_PRODUCTS = frozenset("manager_" + slug for slug in (
    "chai_stall", "kirana_shop", "food_truck", "restaurant", "delivery_fleet", "textile_factory",
    "it_startup", "shopping_mall", "solar_farm", "business_conglomerate", "pharma_lab", "ev_manufacturing",
))
CHECKS = (
    "non_city_scope", "mumbai_hyderabad_scope", "upgrade_and_paid_entitlements",
    "economy_rules_and_supply",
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
    flags = record.get("expected_build_flags")
    require(isinstance(flags, dict) and set(flags) == set(FLAGS)
            and all(type(flag) is bool for flag in flags.values()), "Missing reviewed build flags")
    require(not flags["GATE_TEST_BUILD"], "QA-only gates cannot ship to closed Alpha")
    if flags["MANAGER_CHECKOUT_BUILD"]:
        require(flags["SUPPLY_TRIAL_BUILD"], "Permanent managers require the reviewed supply build")
        verify_managers(record.get("manager_checkout"))
    return maximum, signer, flags

def verify_managers(evidence):
    require(isinstance(evidence, dict), "Missing live manager checkout evidence")
    for field in ("play_catalog_reference", "license_test_reference"):
        loc = evidence.get(field)
        require(isinstance(loc, str) and len(loc.strip()) >= 8
                and loc.strip().lower() not in {"not tested", "synthetic", "simulation"},
                f"Missing specific manager checkout evidence: {field}")
    price = evidence.get("india_price_micros")
    require(type(price) is int and price == 199_000_000 and evidence.get("purchase_option_id") == "permanent",
            "Manager checkout must be the India ₹199 permanent offer")
    catalog = evidence.get("verified_product_ids")
    require(isinstance(catalog, list) and len(catalog) == len(MANAGER_PRODUCTS)
            and all(isinstance(v, str) for v in catalog) and set(catalog) == MANAGER_PRODUCTS,
            "Inconsistent permanent manager catalogue")
    tested = evidence.get("licensed_test_product_ids")
    require(isinstance(tested, list) and all(isinstance(v, str) for v in tested)
            and 2 <= len(tested) == len(set(tested)) and set(tested) <= MANAGER_PRODUCTS,
            "Use two different manager products in Play license tests")
    require(evidence.get("restored_after_restart") is True and evidence.get("test_payment_only") is True,
            "Manager purchase requires a verified test-payment restore")

def validate_manifest(body, maximum, flags):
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
    sdk = root.find("uses-sdk")
    target = sdk.get(ANDROID + "targetSdkVersion", "") if sdk is not None else ""
    require(re.fullmatch(r"[0-9]{1,4}", target) and int(target) >= MIN_TARGET_SDK,
            f"Target SDK must be at least API {MIN_TARGET_SDK}")
    require(any(p.get(ANDROID + "name") == BILLING_PERMISSION for p in root.findall("uses-permission")),
            "Store bundle lacks the Play Billing permission")
    app = root.find("application")
    require(app is not None, "Missing application declaration")
    for field in ("debuggable", "testOnly"):
        require(app.get(ANDROID + field, "false") == "false", f"Rejected {field} bundle")
    billing = [tag.get(ANDROID + "value","") for tag in app.findall("meta-data")
               if tag.get(ANDROID + "name") == BILLING_METADATA]
    require(len(billing) == 1 and re.fullmatch(r"[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}", billing[0])
            and int(billing[0].split(".")[0]) >= MIN_BILLING_MAJOR,
            f"Packaged Play Billing Library must be version {MIN_BILLING_MAJOR} or higher")
    declared = {}
    for tag in app.findall("meta-data"):
        name = tag.get(ANDROID + "name", "")
        if not name.startswith(FLAG_PREFIX):
            continue
        key = name.removeprefix(FLAG_PREFIX)
        value = tag.get(ANDROID + "value")
        require(key in FLAGS and key not in declared and value in {"true", "false"}, "Invalid build flag metadata")
        declared[key] = value == "true"
    for key in FLAGS:
        require(key in declared, f"Missing packaged build flag {key}")
        require(declared[key] == flags[key], f"Packaged build flag {key} differs from reviewed scope")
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
        maximum, expected, flags = validate_record(record, digest)
        signer_check = Path(__file__).resolve().with_name("VerifyBundleSigner.java")
        signer = run([options.java, str(signer_check), str(bundle)]).strip()
        require(signer == expected, "Bundle signer does not match the verified Play upload certificate")
        bundletool = [options.java, "-jar", str(options.bundletool.resolve(strict=True))]
        run(bundletool + ["validate", "--bundle=" + str(bundle)])
        xml = run(bundletool + ["dump", "manifest", "--module=base", "--bundle=" + str(bundle)])
        version = validate_manifest(xml, maximum, flags)
        require(sha256(bundle) == digest, "Bundle changed during verification")
        print(f"Offline package checks passed for {PACKAGE} version code {version}. No Play action taken.")
        print("Evidence references must still be verified by the release operator; this is not release approval.")
    except (OSError, ValueError, subprocess.TimeoutExpired) as e:
        print(f"BLOCKED: {e}", file=sys.stderr)
        return 1
    return 0

if __name__ == "__main__":
    sys.exit(main())
