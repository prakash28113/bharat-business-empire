package in.bharatempire.game;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;
import java.io.*;
import java.util.*;

/** Primary and previous atomic snapshots; legacy preferences are retained unchanged. */
final class SaveStore {
    private final AtomicFile current,previous;
    private boolean recoveryBlocked;
    static final class RecoveryRequiredException extends IllegalStateException {
        RecoveryRequiredException(){this("Existing save snapshots could not be recovered. Original files have been preserved.");}
        RecoveryRequiredException(String reason){super(reason);}
    }
    SaveStore(Context context){current=new AtomicFile(new File(context.getFilesDir(),"empire_v2.save"));previous=new AtomicFile(new File(context.getFilesDir(),"empire_v2.previous"));}
    private byte[] read(AtomicFile file) throws IOException {try(InputStream in=file.openRead();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[2048];int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>65536)throw new IOException("Save too large");}return out.toByteArray();}}
    /** New game: deletes both save generations and their backups, then refuses further writes from this instance. */
    synchronized void wipe(){recoveryBlocked=true;for(AtomicFile f:new AtomicFile[]{current,previous}){f.getBaseFile().delete();new File(f.getBaseFile().getPath()+".bak").delete();new File(f.getBaseFile().getPath()+".new").delete();}}
    synchronized Map<String,String> load(Map<String,?> legacy,long now){
        boolean existing=current.getBaseFile().exists()||previous.getBaseFile().exists()
            ||new File(current.getBaseFile().getPath()+".bak").exists()
            ||new File(previous.getBaseFile().getPath()+".bak").exists();
        Map<String,String> recovered=null;
        // Inspect both generations before selecting one: an unsupported but valid
        // snapshot must never be replaced by a supported older generation.
        for(AtomicFile file:new AtomicFile[]{current,previous})try{
            Map<String,String> decoded=SaveCodec.decode(read(file),now);
            if(recovered==null)recovered=decoded;
        }catch(SaveCodec.CheckpointException e){recoveryBlocked=true;throw new RecoveryRequiredException("A Mumbai district checkpoint needs recovery. Original progress has been preserved.");}
        catch(SaveCodec.UnsupportedVersionException e){recoveryBlocked=true;throw new RecoveryRequiredException("An existing save needs a different game version. Original files have been preserved. Use a compatible version to continue.");}
        catch(IOException|RuntimeException e){Log.i("EmpireSave","Snapshot unavailable; trying recovery");}
        if(recovered!=null)return recovered;
        if(existing){recoveryBlocked=true;throw new RecoveryRequiredException();}
        try{return SaveCodec.normalize(legacy,now);}
        catch(IllegalArgumentException invalidCheckpoint){recoveryBlocked=true;throw new RecoveryRequiredException("A Mumbai district checkpoint needs recovery. Original progress has been preserved.");}
    }
    private void write(AtomicFile file,byte[] bytes) throws IOException {FileOutputStream out=null;try{out=file.startWrite();out.write(bytes);file.finishWrite(out);}catch(IOException|RuntimeException e){if(out!=null)file.failWrite(out);throw e;}}
    /** Test hook: makes every save report failure, to prove a failed save never consumes a purchase. */
    static volatile boolean testFailSave;
    synchronized boolean save(Map<String,?> state,long now){if(recoveryBlocked||testFailSave)return false;long started=android.os.SystemClock.elapsedRealtime();try{
        // Revalidate before writing, including callers that have not loaded yet.
        load(Collections.emptyMap(),now);
        byte[] bytes=SaveCodec.encode(state,now);
        try{byte[] old=read(current);SaveCodec.decode(old,now);write(previous,old);}catch(IOException|RuntimeException e){/* retain last valid previous snapshot */}
        write(current,bytes);Log.d("EmpireSave","durable_save_ms="+(android.os.SystemClock.elapsedRealtime()-started));return true;
    }catch(IOException|RuntimeException e){Log.e("EmpireSave","Unable to save progress",e);return false;}}
}
