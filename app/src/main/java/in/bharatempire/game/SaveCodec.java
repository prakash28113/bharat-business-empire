package in.bharatempire.game;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;

/** Versioned, checksummed snapshot. No Android dependencies: migration is host-testable. */
final class SaveCodec {
    static final int VERSION=2;
    static Map<String,String> normalize(Map<String,?> input,long now){
        Map<String,String> out=new TreeMap<>();
        putBits(out,"cash",bits(input,"cash",1000));putBits(out,"xp",bits(input,"xp",0));
        putInt(out,input,"tapLevel",0,200,0);putInt(out,input,"rewardMask",0,31,0);
        putInt(out,input,"dailyClaimDay",-1,Integer.MAX_VALUE,-1);
        out.put("saved",Long.toString(longValue(input.get("saved"),now,0,Long.MAX_VALUE)));
        out.put("market",Long.toString(longValue(input.get("market"),now,0,Long.MAX_VALUE)));
        for(int i=0;i<10;i++)putInt(out,input,"b"+i,0,1000000,0);
        for(int i=0;i<5;i++)putInt(out,input,"r"+i,0,1000000,0);
        double[] base={120,250,80,450};
        for(int i=0;i<4;i++){putInt(out,input,"s"+i,0,1000000,0);putBits(out,"p"+i,Economy.stock(bits(input,"p"+i,base[i]),base[i]));}
        return out;
    }
    private static void putInt(Map<String,String> out,Map<String,?> in,String key,int min,int max,int fallback){out.put(key,Long.toString(longValue(in.get(key),fallback,min,max)));}
    private static long longValue(Object value,long fallback,long min,long max){
        try {if(!(value instanceof Number)&&!(value instanceof String))return fallback;
            long n=Long.parseLong(value.toString());return Math.max(min,Math.min(max,n));
        }catch(RuntimeException e){return fallback;}
    }
    private static double bits(Map<String,?> in,String key,double fallback){
        long raw=longValue(in.get(key),Double.doubleToRawLongBits(fallback),Long.MIN_VALUE,Long.MAX_VALUE);
        return Economy.balance(Double.longBitsToDouble(raw),fallback);
    }
    private static void putBits(Map<String,String> out,String key,double value){out.put(key,Long.toString(Double.doubleToRawLongBits(value)));}
    static byte[] encode(Map<String,?> source,long now) throws IOException {
        Properties props=new Properties();props.putAll(normalize(source,now));props.setProperty("version",Integer.toString(VERSION));
        ByteArrayOutputStream payload=new ByteArrayOutputStream();props.store(payload,"Bharat Business Empire");byte[] body=payload.toByteArray();CRC32 crc=new CRC32();crc.update(body);
        ByteArrayOutputStream result=new ByteArrayOutputStream();result.write(("BBE2 "+Long.toHexString(crc.getValue())+"\n").getBytes(StandardCharsets.UTF_8));result.write(body);return result.toByteArray();
    }
    static Map<String,String> decode(byte[] bytes,long now) throws IOException {
        if(bytes.length>65536)throw new IOException("Save too large");
        int newline=-1;for(int i=0;i<Math.min(bytes.length,64);i++)if(bytes[i]=='\n'){newline=i;break;}
        if(newline<0)throw new IOException("Missing save header");
        String header=new String(bytes,0,newline,StandardCharsets.UTF_8);CRC32 crc=new CRC32();crc.update(bytes,newline+1,bytes.length-newline-1);
        if(!header.equals("BBE2 "+Long.toHexString(crc.getValue())))throw new IOException("Save checksum mismatch");
        Properties props=new Properties();props.load(new ByteArrayInputStream(bytes,newline+1,bytes.length-newline-1));
        String version=props.getProperty("version");if(!"1".equals(version)&&!"2".equals(version))throw new IOException("Unsupported save version");
        Map<String,String> source=new HashMap<>();for(String key:props.stringPropertyNames())source.put(key,props.getProperty(key));return normalize(source,now);
    }
}
