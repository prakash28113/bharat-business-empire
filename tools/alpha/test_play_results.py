import unittest
from check_play_test import validate

D = "d" * 64


def complete():
    return {
        "apk_sha256": D,
        "source_commit": "b" * 40,
        "purchase": {
            "no_charge_test_instrument": True,
            "before_skips": 2,
            "after_cancel_skips": 2,
            "after_purchase_skips": 7,
            "after_restart_skips": [7, 7, 7],
            "after_restore_skips": 7,
        },
        "cloud": {
            "client_setup": "two_phones",
            "wait_after_sync_seconds": 61,
            "same_disposable_test_account": True,
            "newer_sale_persisted_after_restart": True,
            "older_client_prompted_before_upload": True,
            "cancel_preserved_newer_sale": True,
            "explicit_restore_kept_newer_sale": True,
            "other_test_account_did_not_overwrite": True,
        },
    }


class PlayReportTest(unittest.TestCase):
    def test_phone_or_play_capable_emulator_as_second_client(self):
        for setup in ("two_phones", "phone_and_play_emulator"):
            r = complete()
            r["cloud"]["client_setup"] = setup
            validate(r, D)

    def test_rejects_different_apk(self):
        with self.assertRaisesRegex(ValueError, "different APK"):
            validate(complete(), "e" * 64)

    def test_rejects_real_money_and_duplicate_or_missing_grants(self):
        for key, value in [
            ("no_charge_test_instrument", False), ("after_cancel_skips", 7),
            ("after_purchase_skips", 6), ("after_purchase_skips", 12),
            ("after_restart_skips", [7, 12, 7]), ("after_restart_skips", [7, 7]),
            ("after_restore_skips", 12),
        ]:
            r = complete()
            r["purchase"][key] = value
            with self.assertRaises(ValueError):
                validate(r, D)

    def test_rejects_one_phone_a_short_wait_or_any_failed_cloud_check(self):
        for key, value in [
            ("client_setup", "one_phone_two_profiles"), ("wait_after_sync_seconds", 60),
            ("same_disposable_test_account", False), ("newer_sale_persisted_after_restart", False),
            ("older_client_prompted_before_upload", False), ("cancel_preserved_newer_sale", False),
            ("explicit_restore_kept_newer_sale", False), ("other_test_account_did_not_overwrite", False),
        ]:
            r = complete()
            r["cloud"][key] = value
            with self.assertRaises(ValueError):
                validate(r, D)
