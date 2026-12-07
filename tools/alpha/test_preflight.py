import unittest
from copy import deepcopy
from preflight import CHECKS, validate_manifest, validate_record

A = "a" * 64
B = "b" * 64
def verified():
    return {"track": "alpha", "highest_play_version_code": 20, "bundle_sha256": A,
            "source_commit": "c" * 40, "upload_certificate_sha256": B,
            "verified_checks": {key: "synthetic evidence reference" for key in CHECKS}}

def manifest(package="in.gullytycoon.game", version=21, attrs=""):
    return f'<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{package}" android:versionCode="{version}"><application {attrs}/></manifest>'

class PreflightTest(unittest.TestCase):
    def test_accepts_only_bound_record(self):
        self.assertEqual((20, B), validate_record(verified(), A))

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
        self.assertEqual(21,validate_manifest(manifest(),20))

    def test_rejects_qa_package_and_debug_flags(self):
        with self.assertRaisesRegex(ValueError,"Play package"):
            validate_manifest(manifest(package="in.gullytycoon.game.qa.phase3travel"),20)
        for attr in ("debuggable","testOnly"):
            with self.assertRaisesRegex(ValueError,attr):
                validate_manifest(manifest(attrs=f'android:{attr}="true"'),20)

    def test_rejects_equal_or_rollback_version(self):
        for version in (19,20):
            with self.assertRaisesRegex(ValueError,"does not exceed"):
                validate_manifest(manifest(version=version),20)

if __name__=="__main__":
    unittest.main()
