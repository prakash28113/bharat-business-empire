import unittest
from copy import deepcopy
from preflight import CHECKS, FLAGS, FLAG_PREFIX, validate_manifest, validate_record

A = "a" * 64
B = "b" * 64
OFF = dict.fromkeys(FLAGS, False)
def verified():
    return {"track": "alpha", "highest_play_version_code": 20, "bundle_sha256": A,
            "source_commit": "c" * 40, "upload_certificate_sha256": B,
            "expected_build_flags": dict(OFF),
            "verified_checks": {key: "synthetic evidence reference" for key in CHECKS}}

def manifest(package="in.gullytycoon.game", version=21, attrs="", flags=OFF):
    metadata = "".join(f'<meta-data android:name="{FLAG_PREFIX}{key}" android:value="{str(value).lower()}"/>' for key, value in flags.items())
    return f'<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{package}" android:versionCode="{version}"><application {attrs}>{metadata}</application></manifest>'

class PreflightTest(unittest.TestCase):
    def test_accepts_only_bound_record(self):
        self.assertEqual((20, B, OFF), validate_record(verified(), A))

    def test_rejects_changed_binary(self):
        with self.assertRaisesRegex(ValueError,"exact bundle"):
            validate_record(verified(), B)

    def test_rejects_production_track_and_missing_check(self):
        for track in ("production","beta","internal"):
            record=deepcopy(verified());record["track"]=track
            with self.assertRaisesRegex(ValueError,"closed Alpha"):
                validate_record(record,A)
        record=verified();record["verified_checks"]["existing_closed_alpha_track"]="pending"
        with self.assertRaisesRegex(ValueError,"existing_closed_alpha_track"):
            validate_record(record,A)

    def test_accepts_store_package_with_incremented_code(self):
        self.assertEqual(21,validate_manifest(manifest(),20,OFF))

    def test_rejects_qa_package_and_debug_flags(self):
        with self.assertRaisesRegex(ValueError,"Play package"):
            validate_manifest(manifest(package="in.gullytycoon.game.qa.phase3travel"),20,OFF)
        for attr in ("debuggable","testOnly"):
            with self.assertRaisesRegex(ValueError,attr):
                validate_manifest(manifest(attrs=f'android:{attr}="true"'),20,OFF)

    def test_rejects_missing_or_qa_flag_contract(self):
        r = verified()
        del r["expected_build_flags"]["SUPPLY_TRIAL_BUILD"]
        with self.assertRaisesRegex(ValueError, "reviewed build flags"):
            validate_record(r, A)
        r = verified()
        r["expected_build_flags"]["GATE_TEST_BUILD"] = True
        with self.assertRaisesRegex(ValueError, "QA-only"):
            validate_record(r, A)

    def test_rejects_unmarked_bundle_and_omitted_or_extra_gameplay(self):
        with self.assertRaisesRegex(ValueError, "Missing packaged build flag"):
            validate_manifest(manifest(flags={}), 20, OFF)
        reviewed_supply = dict(OFF, SUPPLY_TRIAL_BUILD=True)
        with self.assertRaisesRegex(ValueError, "SUPPLY_TRIAL_BUILD differs"):
            validate_manifest(manifest(), 20, reviewed_supply)
        with self.assertRaisesRegex(ValueError, "MUMBAI_PHASE3_BUILD differs"):
            validate_manifest(manifest(flags=dict(OFF, MUMBAI_PHASE3_BUILD=True)), 20, OFF)
        self.assertEqual(21, validate_manifest(manifest(flags=reviewed_supply), 20, reviewed_supply))

    def test_rejects_equal_or_rollback_version(self):
        for version in (19,20):
            with self.assertRaisesRegex(ValueError,"does not exceed"):
                validate_manifest(manifest(version=version),20,OFF)

if __name__=="__main__":
    unittest.main()
