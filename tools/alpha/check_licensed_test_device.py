#!/usr/bin/env python3
"""Read-only prerequisites for an isolated Google Play billing test emulator."""
import argparse
import re
import subprocess
import sys

PACKAGE = "in.gullytycoon.game"


def approved_target(serial, shell):
    if not re.fullmatch(r"emulator-[0-9]{4,5}", serial):
        raise ValueError("Use an explicitly selected emulator, not a physical phone")
    if shell("getprop", "ro.kernel.qemu").strip() != "1":
        raise ValueError("Device did not identify itself as an emulator")
    if shell("getprop", "sys.boot_completed").strip() != "1":
        raise ValueError("Emulator has not finished booting")

    # Keep the smoke target single-profile. A clean owner user does not imply
    # the same APK or save is absent in another profile on the same emulator.
    profile_records = [
        line.strip() for line in shell("pm", "list", "users").splitlines()
        if line.strip() and line.strip() != "Users:"
    ]
    profiles = [re.match(r"^UserInfo\{([0-9]+):", line) for line in profile_records]
    if len(profiles) != 1 or not profiles[0] or profiles[0].group(1) != "0":
        raise ValueError("Use a fresh single-profile Google Play emulator")
    if shell("am", "get-current-user").strip() != "0":
        raise ValueError("Expected the isolated emulator's default profile")

    def packages(*section):
        listing = shell("pm", "list", "packages", *section, "--user", "0")
        lines = [line.strip() for line in listing.splitlines() if line.strip()]
        if not lines or any(not re.fullmatch(r"package:[A-Za-z0-9_.]+", line) for line in lines):
            raise ValueError("Could not verify the installed packages")
        return {line.removeprefix("package:") for line in lines}

    enabled_system = packages("-s", "-e")
    if not {"com.android.vending", "com.google.android.gms"} <= enabled_system:
        raise ValueError("Select an official Google Play system image; the Play Store or Play services is missing or disabled")
    if any(name == PACKAGE or name.startswith(PACKAGE + ".") for name in packages("-u")):
        raise ValueError("A Gully Tycoon package already exists; keep it intact and use a fresh isolated emulator")


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--serial", required=True, help="Explicit Android emulator serial from adb devices")
    p.add_argument("--adb", default="adb")
    a = p.parse_args(argv)

    def shell(*parts):
        r = subprocess.run([a.adb, "-s", a.serial, "shell", *parts], check=True, text=True,
                           capture_output=True, timeout=12)
        return r.stdout

    try:
        approved_target(a.serial, shell)
    except (OSError, ValueError, subprocess.SubprocessError) as exc:
        print(f"BLOCKED: {exc}", file=sys.stderr)
        return 1
    print("Device checks passed. No install, sign-in or purchase was attempted.")
    print("The owner must sign in privately with an authorized license tester. Stop unless checkout offers a no-charge Play test instrument.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
