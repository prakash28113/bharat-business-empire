import unittest

from check_play_test import blank_report, validate


class PlayReportTemplateTest(unittest.TestCase):
    def setUp(self):
        self.apk = "a" * 64
        self.commit = "b" * 40

    def test_blank_is_bound_and_most_important_fields_are_unfilled(self):
        record = blank_report(self.apk, self.commit, include_managers=True)
        self.assertEqual(record["apk_sha256"], self.apk)
        self.assertEqual(record["source_commit"], self.commit)
        self.assertEqual(set(record["managers"]), {
            "no_charge_test_instrument", "purchase_option_id", "currency", "price_micros",
            "tested_product_ids", "before_purchase", "after_cancel", "after_first_purchase",
            "after_second_purchase", "after_restart", "after_restore",
        })
        for name in ("purchase", "managers", "cloud"):
            self.assertTrue(record[name])
            self.assertTrue(all(value is None for value in record[name].values()))
        with self.assertRaisesRegex(ValueError, "no-charge"):
            validate(record, self.apk, require_managers=True)
        with self.assertRaisesRegex(ValueError, "different APK"):
            validate(record, "c" * 64, require_managers=True)

    def test_managers_are_optional_for_older_builds(self):
        self.assertNotIn("managers", blank_report(self.apk, self.commit))

    def test_rejects_bad_hashes_and_branch_names(self):
        for apk, commit in (("a" * 63, self.commit), (self.apk, "main"),
                            (self.apk, self.commit.upper())):
            with self.subTest(apk=apk, commit=commit), self.assertRaises(ValueError):
                blank_report(apk, commit)
