package in.bharatempire.game;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;
import java.io.*;
import java.util.*;

/** Primary and previous atomic snapshots; legacy preferences are retained unchanged. */
final class SaveStore {
    private final AtomicFile current,previous;
    SaveStore(Context context){current=new AtomicFile(new File(context.getFilesDir(),"empire_v2.save"));previous=new AtomicFile(new File(context.getFilesDir(),"empire_v2.previous"));}
    private byte[] read(AtomicFile file) throws IOException {try(InputStream in=file.openRead();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[2048];int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>65536)throw new IOException("Save too large");}return out.toByteArray();}}
    Map<String,String> load(Map<String,?> legacy,long now){
        for(AtomicFile file:new AtomicFile[]{current,previous})try{return SaveCodec.decode(read(file),now);}catch(IOException|RuntimeException e){Log.i("EmpireSave","Snapshot unavailable; trying recovery");}
        return SaveCodec.normalize(legacy,now);
    }
    private void write(AtomicFile file,byte[] bytes) throws IOException {FileOutputStream out=null;try{out=file.startWrite();out.write(bytes);file.finishWrite(out);}catch(IOException|RuntimeException e){if(out!=null)file.failWrite(out);throw e;}}
    synchronized boolean save(Map<String,?> state,long now){long started=android.os.SystemClock.elapsedRealtime();try{
        byte[] bytes=SaveCodec.encode(state,now);
        try{byte[] old=read(current);SaveCodec.decode(old,now);write(previous,old);}catch(IOException|RuntimeException e){/* retain last valid previous snapshot */}
        write(current,bytes);Log.d("EmpireSave","durable_save_ms="+(android.os.SystemClock.elapsedRealtime()-started));return true;
    }catch(IOException|RuntimeException e){Log.e("EmpireSave","Unable to save progress",e);return false;}}
}
