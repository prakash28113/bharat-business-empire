#!/usr/bin/env python3
"""Check the shape and pass conditions of a tester's Play checks. No network or release actions."""
import argparse
import json
from pathlib import Path
import re
import sys
from preflight import MANAGER_PRODUCTS, sha256, require


def validate_manager_results(results):
    require(isinstance(results, dict), "Missing permanent-manager results")
    require(results.get("no_charge_test_instrument") is True,
            "Manager tests must use a no-charge Play test instrument")
    require(results.get("purchase_option_id") == "permanent"
            and type(results.get("price_micros")) is int
            and results["price_micros"] == 199_000_000 and results.get("currency") == "INR",
            "Expected the permanent INR 199 Play purchase option")
    products = results.get("tested_product_ids")
    require(isinstance(products, list) and len(products) == 2
            and all(isinstance(v, str) and v in MANAGER_PRODUCTS for v in products)
            and len(set(products)) == 2, "Use two distinct permanent manager products")
    first, second = products
    # Use a disposable account with no prior paid managers. Record observed in-game
    # entitlements, not a raw purchase token, receipt, account, or save file.
    expected = {
        "before_purchase": [], "after_cancel": [], "after_first_purchase": [first],
        "after_second_purchase": [first, second], "after_restart": [first, second],
        "after_restore": [first, second],
    }
    for step, entitlements in expected.items():
        observed = results.get(step)
        require(isinstance(observed, list) and all(isinstance(v, str) for v in observed)
                and sorted(observed) == sorted(entitlements),
                f"Missing or incorrect permanent manager entitlements: {step}")


def validate(results, apk_digest, *, require_managers=False):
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

    if require_managers or "managers" in results:
        validate_manager_results(results.get("managers"))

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


def blank_report(apk_digest, source_commit, *, include_managers=False):
    require(re.fullmatch(r"[0-9a-f]{64}", apk_digest), "Invalid APK fingerprint")
    require(re.fullmatch(r"[0-9a-f]{40}", source_commit), "Use the exact source commit of the APK")
    report = {
        "apk_sha256": apk_digest,
        "source_commit": source_commit,
        "purchase": {key: None for key in (
            "no_charge_test_instrument", "before_skips", "after_cancel_skips",
            "after_purchase_skips", "after_restart_skips", "after_restore_skips",
        )},
        "cloud": {key: None for key in (
            "client_setup", "wait_after_sync_seconds", "same_disposable_test_account",
            "newer_sale_persisted_after_restart", "older_client_prompted_before_upload",
            "cancel_preserved_newer_sale", "explicit_restore_kept_newer_sale",
            "other_test_account_did_not_overwrite",
        )},
    }
    if include_managers:
        report["managers"] = {key: None for key in (
            "no_charge_test_instrument", "purchase_option_id", "currency", "price_micros",
            "tested_product_ids", "before_purchase", "after_cancel", "after_first_purchase",
            "after_second_purchase", "after_restart", "after_restore",
        )}
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("report", type=Path, nargs="?")
    parser.add_argument("--blank-report", action="store_true", help="Print a blank report; never fills test outcomes")
    parser.add_argument("--source-commit", help="Exact source commit used to build the test APK")
    parser.add_argument("--require-managers", action="store_true",
                        help="Require the no-charge permanent manager purchase and restore checks")
    args = parser.parse_args()
    if args.blank_report:
        if args.report is not None or not args.source_commit:
            parser.error("--blank-report requires --source-commit and no input report")
        try:
            require(args.apk.suffix == ".apk" and args.apk.is_file(), "Use the exact test APK")
            report = blank_report(sha256(args.apk), args.source_commit, include_managers=args.require_managers)
            print(json.dumps(report, indent=2))
            return 0
        except (OSError, ValueError) as exc:
            print(f"BLOCKED: {exc}", file=sys.stderr)
            return 1
    if args.report is None or args.source_commit:
        parser.error("Provide the completed report; --source-commit only goes with --blank-report")
    try:
        validate(json.loads(args.report.read_text()), sha256(args.apk), require_managers=args.require_managers)
    except (OSError, ValueError) as exc:
        print(f"BLOCKED: {exc}", file=sys.stderr)
        return 1
    print("The reported Play outcomes meet this checklist for these APK bytes.")
    print("Verify the real tester evidence separately. Hardware QA and release approval remain separate.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
