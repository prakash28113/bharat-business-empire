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
    static final String SLOT = CloudBackupTarget.SLOT;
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

    /** Reads the cloud slot. Provider conflicts must go through a visible, explicit choice. */
    static void download(Activity activity, Result<byte[]> result, java.util.function.Consumer<CloudConflictChoice> chooser) {
        SnapshotsClient client = PlayGames.getSnapshotsClient(activity);
        client.open(SLOT, true, SnapshotsClient.RESOLUTION_POLICY_MANUAL).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) { result.fail("open failed"); return; }
            opened(client,task.getResult(),result,chooser);
        });
    }

    private static void close(SnapshotsClient client,Snapshot snapshot){
        if (snapshot != null) try { client.discardAndClose(snapshot); } catch (RuntimeException ignored) {}
    }

    private static void opened(SnapshotsClient client,SnapshotsClient.DataOrConflict<Snapshot> data,
                               Result<byte[]> result,java.util.function.Consumer<CloudConflictChoice> chooser){
        if (!data.isConflict()) {
            Snapshot snapshot=data.getData();
            if(snapshot==null){result.fail("read failed");return;}
            byte[] bytes;
            try { bytes=snapshot.getSnapshotContents().readFully(); }
            catch(java.io.IOException|RuntimeException e){result.fail("read failed");return;}
            finally{close(client,snapshot);}
            result.ok(bytes==null||bytes.length==0?null:bytes);
            return;
        }
        SnapshotsClient.SnapshotConflict conflict=data.getConflict();
        if(conflict==null){result.fail("read failed");return;}
        Snapshot first=conflict.getSnapshot(),second=conflict.getConflictingSnapshot();
        try {
            if(first==null||second==null)throw new java.io.IOException("Incomplete conflict");
            byte[] a=first.getSnapshotContents().readFully(),b=second.getSnapshotContents().readFully();
            if(a==null||b==null||a.length==0||b.length==0)throw new java.io.IOException("Incomplete conflict");
            chooser.accept(new CloudConflictChoice(a,b,index->{
                Snapshot choice=index==0?first:second,other=index==0?second:first;
                try {
                    client.resolveConflict(conflict.getConflictId(),choice).addOnCompleteListener(task -> {
                        close(client,other);
                        if(!task.isSuccessful()||task.getResult()==null){close(client,choice);result.fail("resolution failed");return;}
                        opened(client,task.getResult(),result,chooser);
                    });
                } catch(RuntimeException e) {
                    close(client,choice);close(client,other);result.fail("resolution failed");
                }
            },()->{close(client,first);close(client,second);result.fail("cancelled");}));
        }catch(java.io.IOException|RuntimeException e){
            close(client,first);close(client,second);result.fail("read failed");
        }
    }

    /** Re-read the opened slot and refuse a write over anything newer than the reviewed bytes. */
    static void upload(Activity activity, byte[] expected, byte[] data, String description, long progress, Result<Boolean> result) {
        SnapshotsClient client = PlayGames.getSnapshotsClient(activity);
        client.open(SLOT, true, SnapshotsClient.RESOLUTION_POLICY_MANUAL).addOnCompleteListener(task -> {
            Snapshot snapshot = null;
            try {
                if (!task.isSuccessful() || task.getResult() == null) { result.fail("open failed"); return; }
                SnapshotsClient.DataOrConflict<Snapshot> opened = task.getResult();
                if (opened.isConflict()) {
                    SnapshotsClient.SnapshotConflict conflict=opened.getConflict();
                    if(conflict!=null){close(client,conflict.getSnapshot());close(client,conflict.getConflictingSnapshot());}
                    result.fail(CloudMerge.CHANGED);return;
                }
                if (opened.getData() == null) { result.fail("open failed"); return; }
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
                close(client,snapshot);
                result.fail("write failed");
            }
        });
    }

    private interface SlotResult {
        void found(CloudBackupTarget target, com.google.android.gms.games.snapshot.SnapshotMetadata metadata);
        void fail();
    }

    /** Read the exact named slot, using fresh provider results for the currently active player. */
    private static void locateBackup(Activity activity,SlotResult result){
        if(activity.isFinishing()||activity.isDestroyed()){result.fail();return;}
        PlayGames.getPlayersClient(activity).getCurrentPlayerId().addOnCompleteListener(identity->{
            String player=identity.isSuccessful()?identity.getResult():null;
            if(player==null||player.isEmpty()||activity.isFinishing()||activity.isDestroyed()){result.fail();return;}
            PlayGames.getSnapshotsClient(activity).load(true).addOnCompleteListener(loaded->{
                if(!loaded.isSuccessful()||loaded.getResult()==null){result.fail();return;}
                var entry=loaded.getResult();
                var buffer=entry.get();
                if(buffer==null){result.fail();return;}
                com.google.android.gms.games.snapshot.SnapshotMetadata metadata=null;
                try {
                    if(entry.isStale()){result.fail();return;}
                    for(int i=0;i<buffer.getCount();i++){
                        var item=buffer.get(i);
                        if(item==null||!SLOT.equals(item.getUniqueName()))continue;
                        if(metadata!=null){result.fail();return;}
                        metadata=item.freeze();
                    }
                } catch(RuntimeException error){result.fail();return;}
                finally {buffer.release();}
                final var selectedMetadata=metadata;
                final CloudBackupTarget target=selectedMetadata==null?null:CloudBackupTarget.reviewed(player,selectedMetadata.getUniqueName(),
                        selectedMetadata.getSnapshotId(),selectedMetadata.getLastModifiedTimestamp());
                if(selectedMetadata!=null&&target==null){result.fail();return;}
                PlayGames.getPlayersClient(activity).getCurrentPlayerId().addOnCompleteListener(current->{
                    if(!current.isSuccessful()||!player.equals(current.getResult())
                            ||activity.isFinishing()||activity.isDestroyed()){result.fail();return;}
                    result.found(target,selectedMetadata);
                });
            });
        });
    }

    static void inspectBackup(Activity activity,Result<CloudBackupTarget> result){
        locateBackup(activity,new SlotResult(){
            public void found(CloudBackupTarget target,com.google.android.gms.games.snapshot.SnapshotMetadata metadata){result.ok(target);}
            public void fail(){result.fail("Could not get current backup");}
        });
    }

    /** Only call after the player's explicit confirmation; never delete a changed review target. */
    static void removeReviewedBackup(Activity activity,CloudBackupTarget expected,Result<Boolean> result){
        if(expected==null){result.fail("No reviewed backup");return;}
        locateBackup(activity,new SlotResult(){
            public void found(CloudBackupTarget fresh,com.google.android.gms.games.snapshot.SnapshotMetadata metadata){
                if(!expected.sameVersion(fresh)||metadata==null){result.fail("Backup or account changed");return;}
                PlayGames.getPlayersClient(activity).getCurrentPlayerId().addOnCompleteListener(identity->{
                    if(!identity.isSuccessful()||!expected.playerId.equals(identity.getResult())
                            ||activity.isFinishing()||activity.isDestroyed()){result.fail("Backup or account changed");return;}
                    PlayGames.getSnapshotsClient(activity).delete(metadata).addOnCompleteListener(removed->{
                        if(removed.isSuccessful()&&expected.receiptMatches(removed.getResult()))result.ok(true);
                        else result.fail("Removal not confirmed");
                    });
                });
            }
            public void fail(){result.fail("Could not recheck current backup");}
        });
    }
}
