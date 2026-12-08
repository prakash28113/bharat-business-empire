# Preserve both ledgers during Mumbai save recovery

The existing 12-business game and the opt-in 17-business Mumbai district keep separate ledgers. When the playable district is enabled, its validated committed record can travel inside the existing checksummed, atomic save rather than getting left out of backups. An ordinary legacy-only save is still version 3. A save with a district record uses version 4 so an older client sees it as unsupported rather than silently dropping the district and rewriting the backup.

The district record is retained as-is: wallet, shops, staffing, supplies, manager salary timing, earned optional rewards and loan/tax state are not remapped into or added to the legacy wallet. The legacy test fixture retains holdings, cash, skips and paid receipt history. A build that cannot display the district can still keep an intact district record it already read.

On launch, the game applies a verified district checkpoint only to an empty district store. Existing local district or older pilot data wins over the backup copy at this stage; a corrupt or future checkpoint leaves the original save intact for recovery. A trusted legacy cloud restore may retain the independent district from this phone; an empty/legacy-only candidate cannot silently replace a cloud backup containing the district. Two divergent district histories are held without replacing either. This branch does not yet give players a district-aware conflict chooser.

These are offline protections, not verified multi-device Google Play Games behavior. The full Mumbai feature remains disabled outside QA. The live Alpha was not touched; exact Android recovery, distinct district-choice UI and actual licensed Play/cloud verification still gate rollout.

Verification: 205 QA and 208 production debug unit tests passed. The host SaveStore shim passed 33 checks, including retaining both file generations when a checksummed V4 capsule is malformed and recovering a valid combined save from the previous generation. The existing host regression runner passed after updating old wording expectations and compiling the new pure dependencies. No real Android disk-write interruption or cross-device sync is claimed.

Follow-up: the unrecognized legacy-preferences capsule is also held without manufacturing a replacement; 36 host recovery assertions pass. The production release source passes Gradle lint using the Android SDK's recognized constant for simple Menu wrapping, with no change to the wrapping value. No production bundle was signed or uploaded.
