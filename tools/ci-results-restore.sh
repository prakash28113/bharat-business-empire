#!/bin/sh
# Restore procedure for the ci-results backup (tested 26 Nov 2026). Read-only until step 4.
# usage: tools/ci-results-restore.sh /path/to/ci-results.git [/path/to/work-dir]
set -eu
BK="${1:?path to ci-results.git backup}"; WORK="${2:-./ci-results-restored}"
echo "1. verify checksums"; (cd "$(dirname "$BK")" && sha256sum -c MANIFEST.sha256)
echo "2. verify git integrity"; git -C "$BK" fsck --full --no-dangling
echo "3. restore to a scratch bare repo"; rm -rf "$WORK"; git clone --bare "$BK" "$WORK"; git -C "$WORK" rev-parse ci-results
echo "Backup is readable. To publish it back (ONLY with the owner's explicit approval):"
echo "  git -C $WORK push git@github.com:prakash28113/bharat-business-empire.git ci-results:refs/heads/ci-results --force"
