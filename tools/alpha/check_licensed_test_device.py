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

    def packages(*section):
        return set(line.strip().removeprefix("package:") for line in shell("pm", "list", "packages", *section).splitlines()
                   if line.strip().startswith("package:"))

    system = packages("-s")
    if not {"com.android.vending", "com.google.android.gms"} <= system:
        raise ValueError("Select an official Google Play system image; the Play Store or Play services is missing")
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
