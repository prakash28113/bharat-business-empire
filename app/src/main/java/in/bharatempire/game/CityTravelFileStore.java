package in.bharatempire.game;

import android.util.AtomicFile;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Separate QA file, never reads, imports or writes either of the Mumbai gameplay saves. */
final class CityTravelFileStore implements CityTravelState.Store {
    private static final Object LOCK=new Object();
    private static final String UNREADABLE="UNREADABLE_TRAVEL_RECORD";
    private final AtomicFile file;

    CityTravelFileStore(File filesDir){file=new AtomicFile(new File(filesDir,"phase3_travel_lab_v1.txt"));}
    @Override public String read(){
        synchronized(LOCK){
            try(FileInputStream in=file.openRead(); ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] block=new byte[512];int n;
                while((n=in.read(block))!=-1){
                    if(out.size()+n>2048)return UNREADABLE;
                    out.write(block,0,n);
                }
                return new String(out.toByteArray(),StandardCharsets.UTF_8);
            }catch(FileNotFoundException e){
                File base=file.getBaseFile();
                return base.exists()||new File(base.getPath()+".bak").exists()?UNREADABLE:null;
            }catch(IOException e){return UNREADABLE;}
        }
    }
    @Override public boolean replaceIfUnchanged(String expected,String replacement){
        synchronized(LOCK){
            if(CityTravelState.decode(replacement)==null||!Objects.equals(read(),expected)
                    ||(expected!=null&&CityTravelState.decode(expected)==null))return false;
            FileOutputStream stream=null;
            try{
                stream=file.startWrite();
                stream.write(replacement.getBytes(StandardCharsets.UTF_8));
                stream.getFD().sync();
                file.finishWrite(stream);
                return replacement.equals(read());
            }catch(IOException e){if(stream!=null)file.failWrite(stream);return false;}
        }
    }
}
