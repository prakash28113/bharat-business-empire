#!/usr/bin/env python3
"""Check the shape and pass conditions of a tester's Play checks. No network or release actions."""
import argparse
import json
from pathlib import Path
import re
import sys
from preflight import sha256, require


def validate(results, apk_digest):
    require(isinstance(results, dict), "Expected a test report object")
    require(results.get("apk_sha256") == apk_digest, "Test report refers to a different APK")
    require(re.fullmatch(r"[0-9a-f]{40}", str(results.get("source_commit", ""))),
            "Missing the commit used to build the test APK")

    purchase = results.get("purchase")
    require(isinstance(purchase, dict), "Missing purchase results")
    require(purchase.get("no_charge_test_instrument") is True, "Purchase must use a no-charge Play test instrument")
    before = purchase.get("before_skips")
    require(type(before) is int and before >= 0, "Missing valid starting skip count")
    require(type(purchase.get("after_cancel_skips")) is int and purchase["after_cancel_skips"] == before,
            "Cancelled purchase changed inventory")
    expected = before + 5
    for step in ("after_purchase_skips", "after_restore_skips"):
        require(type(purchase.get(step)) is int and purchase[step] == expected,
                f"{step} must equal starting skips plus exactly five")
    restarts = purchase.get("after_restart_skips")
    require(isinstance(restarts, list) and len(restarts) >= 3
            and all(type(count) is int and count == expected for count in restarts),
            "Expected at least three restarts with exactly five new skips")

    cloud = results.get("cloud")
    require(isinstance(cloud, dict), "Missing Play Games cloud results")
    require(cloud.get("client_setup") in {"two_phones", "phone_and_play_emulator"},
            "One profile or two profiles on one phone is preliminary only")
    require(type(cloud.get("wait_after_sync_seconds")) is int and cloud["wait_after_sync_seconds"] >= 61,
            "Wait at least 61 seconds after sync before opening the older client")
    for check in ("same_disposable_test_account", "newer_sale_persisted_after_restart",
                  "older_client_prompted_before_upload", "cancel_preserved_newer_sale",
                  "explicit_restore_kept_newer_sale", "other_test_account_did_not_overwrite"):
        require(cloud.get(check) is True, f"Missing or failed cloud result: {check}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("report", type=Path)
    args = parser.parse_args()
    try:
        validate(json.loads(args.report.read_text()), sha256(args.apk))
    except (OSError, ValueError) as exc:
        print(f"BLOCKED: {exc}", file=sys.stderr)
        return 1
    print("The reported Play outcomes meet this checklist for these APK bytes.")
    print("Verify the real tester evidence separately. Hardware QA and release approval remain separate.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
