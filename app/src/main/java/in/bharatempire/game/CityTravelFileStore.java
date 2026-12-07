package in.bharatempire.game;

import android.util.AtomicFile;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Objects;

/** One atomic QA file. A district and its read-only travel totals commit together. */
final class CityTravelFileStore implements CityTravelState.Store {
    private static final Object LOCK=new Object();
    private static final String UNREADABLE="UNREADABLE_TRAVEL_RECORD", SEP="\n--REGIONAL--\n";
    private final AtomicFile file;

    CityTravelFileStore(File filesDir){this(filesDir,false);}
    CityTravelFileStore(File filesDir,boolean connected){
        file=new AtomicFile(new File(filesDir,connected?"phase3_connected_qa_v1.txt":"phase3_travel_lab_v1.txt"));
    }

    static final class Snapshot {
        final String raw,travel;
        final EnumMap<CityTravelState.City,RegionalDistrict> regions=new EnumMap<>(CityTravelState.City.class);
        final CityTravelState state;
        Snapshot(String raw){
            this.raw=raw;
            String[] rows=raw.split(SEP,-1);
            travel=rows[0];state=CityTravelState.decode(travel);
            if(state==null||rows.length>4)throw new IllegalArgumentException("Invalid travel header");
            int last=0;
            for(int i=1;i<rows.length;i++){
                String[] header=rows[i].split("\\|",3);
                if(header.length<3)throw new IllegalArgumentException("Invalid district record");
                CityTravelState.City city=CityTravelState.City.valueOf(header[1]);
                RegionalDistrict d=RegionalDistrict.decode(city,rows[i]);
                CityTravelState.Account a=state.account(city);
                if(city.ordinal()<=last||d==null||!state.available(city)||d.clock>a.activeMillis
                        ||a.cash!=d.cash||a.investments!=d.netWorthAssets()||a.obligations!=d.localObligations()||a.luxuries!=d.localLuxuries()
                        ||a.businesses!=d.opened()||a.prestige!=d.prestige())throw new IllegalArgumentException("Invalid district totals or clock");
                regions.put(city,d);last=city.ordinal();
            }
        }
        String encode(String header){
            StringBuilder s=new StringBuilder(header);
            for(RegionalDistrict d:regions.values())s.append(SEP).append(d.encode());
            return s.toString();
        }
    }

    private static Snapshot parse(String raw){
        if(raw==null)return null;
        try{return new Snapshot(raw);}catch(IllegalArgumentException e){return null;}
    }
    Snapshot snapshot(){synchronized(LOCK){return parse(readRaw());}}
    @Override public String read(){
        synchronized(LOCK){
            String raw=readRaw();if(raw==null)return null;
            Snapshot s=parse(raw);
            return s==null?raw:s.travel;
        }
    }
    private String readRaw(){
        try(FileInputStream in=file.openRead(); ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] block=new byte[512];int n;
            while((n=in.read(block))!=-1){
                if(out.size()+n>16384)return UNREADABLE;
                out.write(block,0,n);
            }
            return new String(out.toByteArray(),StandardCharsets.UTF_8);
        }catch(FileNotFoundException e){
            File base=file.getBaseFile();
            return base.exists()||new File(base.getPath()+".bak").exists()?UNREADABLE:null;
        }catch(IOException e){return UNREADABLE;}
    }
    @Override public boolean replaceIfUnchanged(String expected,String replacement){
        synchronized(LOCK){
            String raw=readRaw();Snapshot old=parse(raw);
            if(raw==null&&expected!=null||raw!=null&&(old==null||!Objects.equals(old.travel,expected)))return false;
            String next=old==null?replacement:old.encode(replacement);
            return parse(next)!=null&&write(next);
        }
    }
    boolean commitDistrict(Snapshot expected,RegionalDistrict d,CityTravelState live){
        synchronized(LOCK){
            if(expected==null||d.city!=live.active||d.city!=expected.state.active||!Objects.equals(readRaw(),expected.raw))return false;
            Snapshot old=parse(expected.raw);
            old.regions.put(d.city,d);
            String next=old.encode(live.withActiveAccount(d.cash,d.netWorthAssets(),d.localObligations(),d.opened(),d.prestige(),d.localLuxuries()).encode());
            return parse(next)!=null&&write(next);
        }
    }
    private boolean write(String replacement){
        FileOutputStream stream=null;
        try{
            stream=file.startWrite();
            stream.write(replacement.getBytes(StandardCharsets.UTF_8));
            stream.getFD().sync();
            file.finishWrite(stream);
            return replacement.equals(readRaw());
        }catch(IOException e){if(stream!=null)file.failWrite(stream);return false;}
    }
}
