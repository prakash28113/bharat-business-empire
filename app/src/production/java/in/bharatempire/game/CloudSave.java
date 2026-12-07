package in.bharatempire.game;

import android.app.Activity;
import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.PlayGamesSdk;
import com.google.android.gms.games.SnapshotsClient;
import com.google.android.gms.games.snapshot.Snapshot;
import com.google.android.gms.games.snapshot.SnapshotMetadataChange;

/** Cloud save through Google Play Games Services (saved games). Store build only; the test build has a stub. */
final class CloudSave {
    interface Result<T> { void ok(T value); void fail(String reason); }
    static final String SLOT = "gully_tycoon_save";
    private static boolean signedIn;
    private CloudSave() {}

    static boolean available() { return true; }
    static boolean signedIn() { return signedIn; }

    static void init(Activity activity) { PlayGamesSdk.initialize(activity.getApplicationContext()); }

    /** Asks Play Games whether the player is signed in. Play Games signs in automatically on most phones. */
    static void check(Activity activity, Result<Boolean> result) {
        PlayGames.getGamesSignInClient(activity).isAuthenticated().addOnCompleteListener(task -> {
            signedIn = task.isSuccessful() && task.getResult() != null && task.getResult().isAuthenticated();
            if (task.isSuccessful()) result.ok(signedIn); else result.fail("sign-in check failed");
        });
    }

    /** Player-initiated sign-in from Settings. */
    static void signIn(Activity activity, Result<Boolean> result) {
        PlayGames.getGamesSignInClient(activity).signIn().addOnCompleteListener(task -> {
            signedIn = task.isSuccessful() && task.getResult() != null && task.getResult().isAuthenticated();
            if (task.isSuccessful()) result.ok(signedIn); else result.fail("sign-in failed");
        });
    }

    /** Reads the cloud save bytes; null when no cloud save exists yet. */
    static void download(Activity activity, Result<byte[]> result) {
        SnapshotsClient client = PlayGames.getSnapshotsClient(activity);
        client.open(SLOT, true, SnapshotsClient.RESOLUTION_POLICY_MANUAL).addOnCompleteListener(task -> {
            try {
                if (!task.isSuccessful() || task.getResult() == null) { result.fail("open failed"); return; }
                SnapshotsClient.DataOrConflict<Snapshot> opened = task.getResult();
                if (opened.isConflict() || opened.getData() == null) { result.fail("conflict"); return; }
                Snapshot snapshot = opened.getData();
                byte[] bytes = snapshot.getSnapshotContents().readFully();
                client.discardAndClose(snapshot);
                result.ok(bytes == null || bytes.length == 0 ? null : bytes);
            } catch (java.io.IOException | RuntimeException e) {
                result.fail("read failed");
            }
        });
    }

    /** Re-read the opened slot and refuse a write over anything newer than the reviewed bytes. */
    static void upload(Activity activity, byte[] expected, byte[] data, String description, long progress, Result<Boolean> result) {
        SnapshotsClient client = PlayGames.getSnapshotsClient(activity);
        client.open(SLOT, true, SnapshotsClient.RESOLUTION_POLICY_MANUAL).addOnCompleteListener(task -> {
            Snapshot snapshot = null;
            try {
                if (!task.isSuccessful() || task.getResult() == null) { result.fail("open failed"); return; }
                SnapshotsClient.DataOrConflict<Snapshot> opened = task.getResult();
                if (opened.isConflict() || opened.getData() == null) { result.fail("conflict"); return; }
                snapshot = opened.getData();
                byte[] current = snapshot.getSnapshotContents().readFully();
                if (!CloudMerge.matchesExpected(expected, current)) {
                    client.discardAndClose(snapshot);
                    result.fail(CloudMerge.CHANGED);
                    return;
                }
                if (!snapshot.getSnapshotContents().writeBytes(data)) {
                    client.discardAndClose(snapshot);
                    result.fail("write failed");
                    return;
                }
                SnapshotMetadataChange change = new SnapshotMetadataChange.Builder().setDescription(description).setProgressValue(progress).build();
                client.commitAndClose(snapshot, change).addOnCompleteListener(done -> {
                    if (done.isSuccessful()) result.ok(true); else result.fail("save failed");
                });
            } catch (java.io.IOException | RuntimeException e) {
                if (snapshot != null) client.discardAndClose(snapshot);
                result.fail("write failed");
            }
        });
    }
}
