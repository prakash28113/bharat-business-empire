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


def manager_results():
    first, second = "manager_chai_stall", "manager_kirana_shop"
    return {
        "no_charge_test_instrument": True,
        "purchase_option_id": "permanent",
        "price_micros": 199_000_000,
        "currency": "INR",
        "tested_product_ids": [first, second],
        "before_purchase": [],
        "after_cancel": [],
        "after_first_purchase": [first],
        "after_second_purchase": [first, second],
        "after_restart": [second, first],
        "after_restore": [first, second],
    }


class ManagerPlayReportTest(unittest.TestCase):
    def test_manager_report_is_required_for_enabled_candidate(self):
        with self.assertRaisesRegex(ValueError, "Missing permanent-manager results"):
            validate(complete(), D, require_managers=True)
        r = complete()
        r["managers"] = manager_results()
        validate(r, D, require_managers=True)

    def test_rejects_wrong_price_plan_and_live_charge(self):
        for k, v in [
            ("no_charge_test_instrument", False), ("currency", "USD"),
            ("price_micros", 200_000_000), ("price_micros", 199_000_000.0),
            ("purchase_option_id", "other"), ("tested_product_ids", ["manager_chai_stall"] * 2),
            ("tested_product_ids", ["starter_pack", "manager_kirana_shop"]),
        ]:
            with self.subTest(key=k, value=v):
                r = complete()
                r["managers"] = manager_results()
                r["managers"][k] = v
                with self.assertRaises(ValueError):
                    validate(r, D, require_managers=True)

    def test_rejects_cross_business_cancel_restart_and_duplicate_grants(self):
        r = complete()
        for k, v in [
            ("before_purchase", ["manager_chai_stall"]), ("after_cancel", ["manager_chai_stall"]),
            ("after_first_purchase", ["manager_kirana_shop"]),
            ("after_second_purchase", ["manager_chai_stall"] * 2),
            ("after_restart", ["manager_chai_stall"]),
            ("after_restore", ["manager_chai_stall", "manager_kirana_shop", "manager_food_truck"]),
            ("after_restore", ["manager_chai_stall", {}]),
        ]:
            with self.subTest(key=k, value=v):
                r["managers"] = manager_results()
                r["managers"][k] = v
                with self.assertRaises(ValueError):
                    validate(r, D)
