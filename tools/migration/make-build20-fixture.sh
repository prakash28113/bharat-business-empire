#!/usr/bin/env bash
# Use only an immutable checkout of original build 20, never a real player's data.
set -euo pipefail
if [ "$#" != 2 ]; then
  echo "Usage: $0 CHECKOUT_OF_0ca7d36 OUTPUT.save" >&2
  exit 2
fi
source_checkout=$(realpath "$1")
destination=$(realpath -m "$2")
root=$(cd "$(dirname "$0")";pwd)
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
cd "$source_checkout"
# Checksums of the exact source fetched from build 20. No current SaveCodec source is used.
sha256sum -c "$root/build20-baseline.sha256"
p=app/src/main/java/in/bharatempire/game
"${JAVA_HOME:?Set JAVA_HOME}/bin/javac" -d "$classes" "$p"/{Economy,GameContent,Simulation,SaveCodec,Luxury,Prestige,Boost,Tax,Hustle,Progress,FinanceDisplay}.java "$root/GenerateBuild20Save.java"
"$JAVA_HOME/bin/java" -cp "$classes" in.bharatempire.game.GenerateBuild20Save "$destination"
