package in.bharatempire.game;

import android.app.Activity;

/** QA build: no Google services, so cloud save is off and device tests stay offline and deterministic. */
final class CloudSave {
    interface Result<T> { void ok(T value); void fail(String reason); }
    private CloudSave() {}
    static boolean available() { return false; }
    static boolean signedIn() { return false; }
    static void init(Activity activity) {}
    static void check(Activity activity, Result<Boolean> result) { result.ok(false); }
    static void signIn(Activity activity, Result<Boolean> result) { result.ok(false); }
    static void download(Activity activity, Result<byte[]> result, java.util.function.Consumer<CloudConflictChoice> chooser) { result.ok(null); }
    static void upload(Activity activity, byte[] expected, byte[] data, String description, long progress, Result<Boolean> result) { result.ok(false); }
    static void inspectBackup(Activity activity,Result<CloudBackupTarget> result){result.fail("Unavailable in offline QA");}
    static void removeReviewedBackup(Activity activity,CloudBackupTarget expected,Result<Boolean> result){result.fail("Unavailable in offline QA");}
}
