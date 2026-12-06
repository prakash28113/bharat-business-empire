# ci-results cleanup proposal (NOTHING has been deleted, reset or rewritten)

Measured 26 Nov 2026.

## Size before
- GitHub reports the repository at **17,052,314 KB (about 16.3 GiB)**. Normal limit guidance: stay under 1 GB ideal, 5 GB strong.
- `ci-results` holds 173 commits (19 Nov to 26 Nov), one pack of 16.25 GiB, 36,240 objects. Almost all of it is old screenshots, full logcat, and APKs that earlier CI runs committed.
- Other branches (`main`, `dev/*`, `claude/v0.8-r2-baseline`) are about 33 MB together.
- Actions artifacts (separate from repo size): 827 artifacts, 24.1 GB, none expired yet.

## Refs affected by the proposed cleanup
Only `refs/heads/ci-results`. It is an orphan branch (no common ancestor with `main`), has no tags, releases or pull requests pointing at it. Untouched: `main`, `dev/v0.7.1-reliability`, `dev/v0.8-simulator`, `claude/v0.8-r2-baseline`, `refs/pull/1` and `refs/pull/2`, all tags (none), all releases (none), repository visibility and billing.

## Proposal (needs your final approval)
1. Keep the verified backup (below).
2. Replace `ci-results` with a new orphan commit containing only the newest evidence (last 5 commit folders, about 5 to 20 MB with the slimmed CI) by force-pushing that branch only.
3. GitHub removes unreachable objects on its own garbage collection; the displayed repo size can take days to shrink, and old commits stay fetchable by SHA until then. If the size does not fall, ask GitHub Support to run a gc (free).
4. Expected size afterward: about 50 to 100 MB.
5. Artifacts: delete 777 of 827 (about 22.0 GB), keep 11 runs (about 2.1 GB): the 3 newest runs, the newest success per branch, and the recent failed runs. Failure evidence for those runs is also inside the backup. The list is in `/home/claude/artifact_plan.json` (ids), ready for `gh api -X DELETE repos/<repo>/actions/artifacts/<id>`.

## Backup (done, verified)
- Location in this workspace: `/home/claude/backup/ci-results.git` (bare clone, 17 GB). It is NOT external yet: this workspace is temporary and the disk has only 13 GB free, so a second 17 GB bundle copy does not fit.
- Checks: `git fsck --full` clean; tip `4b2bbeca…` (173 commits); SHA-256 of the pack and refs in `/home/claude/backup/MANIFEST.sha256`: pack `383c20ea47ba2887def07c1ac9afced8bdc75cc2d531637011ee2dabca413663`.
- Restore tested: `tools/ci-results-restore.sh` cloned the backup to a scratch repo, tip matched, and a file from an old commit checked out correctly.
- Since the backup was taken, CI has added newer commits to GitHub's `ci-results` (tip now `1e0ef4da…`); those are small.
- To make it external at zero cost you must choose a destination (for example your own Google Drive or an external disk). It needs about 16 GB; a free 15 GB Drive is not enough. Option: back up only the newest 40 commits plus all `job-status.txt` / failure logs (about 1 GB), which keeps the recovery evidence, and discard the screenshot history.

## Cost and billing exposure
- Public repository, standard GitHub-hosted runners: free. No paid runners, storage or LFS are enabled by me. Billing pages and APIs are blocked from this workspace, so I could not read your actual billing page: please open Settings > Billing and confirm "$0".
- Risk to avoid: larger runners are always billed; private repos have 2,000 min and 500 MB artifact limits.
