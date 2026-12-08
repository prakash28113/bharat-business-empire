import unittest
from check_licensed_test_device import approved_target


class DeviceGateTest(unittest.TestCase):
    def setUp(self):
        self.values = {
            ("getprop", "ro.kernel.qemu"): "1\n",
            ("getprop", "sys.boot_completed"): "1\n",
            ("pm", "list", "users"): "Users:\n\tUserInfo{0:Owner:13} running\n",
            ("am", "get-current-user"): "0\n",
            ("pm", "list", "packages", "-s", "-e", "--user", "0"): "package:com.android.vending\npackage:com.google.android.gms\n",
            ("pm", "list", "packages", "-u", "--user", "0"): "package:com.android.vending\npackage:com.google.android.gms\n",
        }
        self.calls = []

    def shell(self, *parts):
        self.calls.append(parts)
        return self.values[parts]

    def test_accepts_only_read_operations_on_fresh_play_instance(self):
        approved_target("emulator-5554", self.shell)
        self.assertEqual(self.calls, list(self.values))

    def test_never_probes_physical_or_network_target(self):
        for serial in ("RF8965", "127.0.0.1:5555", "emulator-5554;other", ""):
            with self.subTest(serial=serial), self.assertRaisesRegex(ValueError, "emulator"):
                approved_target(serial, self.shell)
        self.assertEqual(self.calls, [])

    def test_refuses_non_virtual_or_unbooted_emulator(self):
        for p in ("ro.kernel.qemu", "sys.boot_completed"):
            self.values[("getprop", p)] = ""
            with self.subTest(p=p), self.assertRaises(ValueError):
                approved_target("emulator-5554", self.shell)
            self.values[("getprop", p)] = "1"

    def test_refuses_partial_or_sideloaded_play(self):
        self.values[("pm", "list", "packages", "-s", "-e", "--user", "0")] = "package:com.google.android.gms\n"
        with self.assertRaisesRegex(ValueError, "Play Store"):
            approved_target("emulator-5554", self.shell)

    def test_preserves_existing_apps_and_saves(self):
        for pkg in ("in.gullytycoon.game", "in.gullytycoon.game.qa.playtestfixes"):
            with self.subTest(pkg=pkg):
                self.values[("pm", "list", "packages", "-u", "--user", "0")] = f"package:{pkg}"
                with self.assertRaisesRegex(ValueError, "already exists"):
                    approved_target("emulator-5554", self.shell)


    def test_refuses_secondary_or_unreadable_profile_list(self):
        for listing in ("", "Users:\nmalformed", "Users:\n UserInfo{10:Guest:4}",
                        "Users:\n UserInfo{0:Owner:13} running\n UserInfo{10:Work:4}"):
            with self.subTest(listing=listing), self.assertRaisesRegex(ValueError, "single-profile"):
                self.values[("pm", "list", "users")] = listing
                approved_target("emulator-5554", self.shell)

    def test_refuses_wrong_active_profile(self):
        self.values[("am", "get-current-user")] = "10\n"
        with self.assertRaisesRegex(ValueError, "default profile"):
            approved_target("emulator-5554", self.shell)

    def test_fails_closed_when_package_output_is_unreadable(self):
        for output in ("", "SecurityException: permission denied", "package:invalid path"):
            with self.subTest(output=output), self.assertRaisesRegex(ValueError, "installed packages"):
                self.values[("pm", "list", "packages", "-u", "--user", "0")] = output
                approved_target("emulator-5554", self.shell)
