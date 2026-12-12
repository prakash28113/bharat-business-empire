package in.bharatempire.game;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;

/** Versioned, checksummed snapshot. No Android dependencies: migration is host-testable. */
final class SaveCodec {
    static final int VERSION=3;
    static final int VIDEO_DAILY_LIMIT=5, LICENCE_MASK=(1<<Simulation.BUSINESSES)-1;
    private static final long MAX_MANAGER_TIMESTAMP_MS=253_402_300_799_999L;
    private static final long MANAGER_MAX_PAID_WINDOW_MS=86_460_000L; // one day + 1 min clock tolerance
    static final class UnsupportedVersionException extends IOException {
        UnsupportedVersionException(){super("Unsupported save version; keep original progress and use a compatible game version");}
    }
    static final class CheckpointException extends IOException {
        CheckpointException(){super("Mumbai district checkpoint needs recovery");}
    }
    static Map<String,String> normalize(Map<String,?> input,long now){
        Map<String,String> out=new TreeMap<>();
        putBits(out,"cash",bits(input,"cash",1000));putBits(out,"xp",bits(input,"xp",0));
        putInt(out,input,"tapLevel",0,200,0);putInt(out,input,"rewardMask",0,31,0);
        putInt(out,input,"dailyClaimDay",-1,Integer.MAX_VALUE,-1);
        putInt(out,input,"dailyStreak",0,7,0);
        // Leave old absent keys absent so the Android load path can migrate legacy profile values once.
        if(input.containsKey("licences"))putInt(out,input,"licences",0,LICENCE_MASK,0);
        if(input.containsKey("videoDay")){
            putInt(out,input,"videoDay",-1,Integer.MAX_VALUE,-1);
            putInt(out,input,"videoCount",0,VIDEO_DAILY_LIMIT,0);
            out.put("videoNextAt",Long.toString(longValue(input.get("videoNextAt"),0,0,Long.MAX_VALUE)));
        }
        out.put("saved",Long.toString(longValue(input.get("saved"),now,0,Long.MAX_VALUE)));
        out.put("market",Long.toString(longValue(input.get("market"),now,0,Long.MAX_VALUE)));
        for(int i=0;i<Simulation.BUSINESSES;i++)putInt(out,input,"b"+i,0,1000000,0);
        for(int i=0;i<Simulation.BUSINESSES;i++){
            if(longValue(input.get("suInit"+i),0,0,1)==1){
                out.put("suInit"+i,"1");
                double stock=BusinessSupplies.clean(bits(input,"su"+i,0));
                putBits(out,"su"+i,stock);
                if(stock>0&&input.containsKey("suCost"+i))
                    putBits(out,"suCost"+i,Math.max(0,rawManagerNumber(input,"suCost"+i)));
            }
        }
        // Salaried manager opt-in is independent of legacy mN (a previously purchased income bonus).
        long managerSaveTime=Math.min(MAX_MANAGER_TIMESTAMP_MS,Long.parseLong(out.get("saved")));
        long latestManagerDeadline=Math.min(MAX_MANAGER_TIMESTAMP_MS,managerSaveTime+MANAGER_MAX_PAID_WINDOW_MS);
        for(int i=0;i<Simulation.BUSINESSES;i++){
            long optIn=longValue(input.get("smOn"+i),0,Long.MIN_VALUE,Long.MAX_VALUE);
            long paidUntil=longValue(input.get("smUntil"+i),input.containsKey("smUntil"+i)?-1:0,Long.MIN_VALUE,Long.MAX_VALUE);
            boolean validDeadline=paidUntil>=0&&paidUntil<=latestManagerDeadline;
            out.put("smOn"+i,optIn==1&&validDeadline?"1":"0");
            // Pausing automation must not discard the remainder of a paid shift.
            out.put("smUntil"+i,Long.toString(validDeadline?paidUntil:0));
            long profitDay=longValue(input.get("smDay"+i),0,0,Long.MAX_VALUE);
            if(profitDay>0&&profitDay<=ManagerProfit.day(managerSaveTime)){
                out.put("smDay"+i,Long.toString(profitDay));
                putBits(out,"smProfit"+i,rawManagerNumber(input,"smProfit"+i));
            }
        }
        long rescueDue=ChaiRecovery.normalizedDeadline(longValue(input.get(ChaiRecovery.DUE_KEY),0,0,Long.MAX_VALUE),now);
        if(rescueDue>0)out.put(ChaiRecovery.DUE_KEY,Long.toString(rescueDue));
        for(int i=0;i<Simulation.PROPERTIES;i++)putInt(out,input,"r"+i,0,1000000,0);
        double[] base=GameContent.STOCK_BASE;
        for(int i=0;i<base.length;i++){putInt(out,input,"s"+i,0,1000000,0);putBits(out,"p"+i,Economy.stock(bits(input,"p"+i,base[i]),base[i]));}
        for(int i=0;i<Simulation.BUSINESSES;i++){putInt(out,input,"bu"+i,0,Simulation.Business.MAX_LEVEL,0);putInt(out,input,"w"+i,0,20,0);putInt(out,input,"t"+i,0,10,0);putInt(out,input,"m"+i,0,1,0);putInt(out,input,"a"+i,0,5,0);}
        for(int i=0;i<Simulation.PROPERTIES;i++)putInt(out,input,"pu"+i,0,10,0);putInt(out,input,"prLv",0,1,0);for(int i=0;i<Simulation.PROPERTIES;i++)putInt(out,input,"prL"+i,0,1000000,0);
        putInt(out,input,"simpleModel",0,1,0);
        for(int i=0;i<base.length;i++){putBits(out,"basis"+i,bits(input,"basis"+i,bits(input,"p"+i,base[i])*longValue(input.get("s"+i),0,0,1000000)));putInt(out,input,"watch"+i,0,1,0);}for(int i=0;i<Luxury.COUNT;i++)putInt(out,input,"lux"+i,0,1,0);
        for(String key:new String[]{"savings","debt","loanSeconds","dividends","realized","interestPaid","revenueEarned","expensesPaid"})putBits(out,key,key.equals("loanSeconds")?Math.min(86400,bits(input,key,0)):bits(input,key,0));
        putInt(out,input,"missionDay",-1,Integer.MAX_VALUE,-1);putInt(out,input,"missionMask",0,7,0);putInt(out,input,"city",0,7,0);putInt(out,input,"prestige",0,100000,0);putInt(out,input,"founderShares",-1,Prestige.MAX_SHARES,-1);putInt(out,input,"chapterClaimed",-1,7,-1);if(input.get("cityMap")==null){int oc=Math.min(4,Integer.parseInt(out.get("city")));out.put("city",Integer.toString(Simulation.Progression.OLD_CITY[oc]));int ch=Integer.parseInt(out.get("chapterClaimed"));if(ch>=0)out.put("chapterClaimed",Integer.toString(Simulation.Progression.OLD_CITY[Math.min(4,ch)]));}out.put("cityMap","8");putBits(out,"runEarned",Math.max(0,bits(input,"runEarned",0)));putBits(out,"boostSeconds",Boost.clean(bits(input,"boostSeconds",0)));putBits(out,"taxPaid",Math.max(0,bits(input,"taxPaid",0)));for(int i=0;i<Simulation.BUSINESSES;i++){putBits(out,"txa"+i,Math.max(0,bits(input,"txa"+i,0)));out.put("txn"+i,Long.toString(longValue(input.get("txn"+i),0,0,Long.MAX_VALUE)));
            if(input.containsKey("txc"+i)){int c=(int)longValue(input.get("txc"+i),0,0,Tax.Book.MAX_BILLS);out.put("txc"+i,Integer.toString(c));for(int k=0;k<c;k++){putBits(out,"txp"+i+"_"+k,Math.max(0,bits(input,"txp"+i+"_"+k,0)));out.put("txt"+i+"_"+k,Long.toString(longValue(input.get("txt"+i+"_"+k),0,0,Long.MAX_VALUE)));}}
            else if(input.containsKey("txb"+i)){putBits(out,"txb"+i,Math.max(0,bits(input,"txb"+i,0)));out.put("txi"+i,Long.toString(longValue(input.get("txi"+i),0,0,Long.MAX_VALUE)));}}putInt(out,input,"boostDay",-1,Integer.MAX_VALUE,-1);putInt(out,input,"boostCount",0,Boost.PER_DAY,0);
        // Hustles board and Bharat Bank credit score (22 Nov 2026).
        for(int k=0;k<Hustle.MAX_SLOTS;k++){putInt(out,input,"hub"+k,0,Hustle.JOBS.length-1,0);putInt(out,input,"huj"+k,0,9,0);putInt(out,input,"hum"+k,0,60,0);out.put("hus"+k,Long.toString(longValue(input.get("hus"+k),0,0,Long.MAX_VALUE)));out.put("huo"+k,Long.toString(longValue(input.get("huo"+k),0,0,Long.MAX_VALUE)));putBits(out,"hup"+k,Math.max(0,bits(input,"hup"+k,0)));putBits(out,"huc"+k,Math.max(0,bits(input,"huc"+k,0)));}
        putInt(out,input,"huRep",0,1000,0);putInt(out,input,"huDone",0,Integer.MAX_VALUE,0);putInt(out,input,"huStarterPaid",0,1,0);out.put("huSeed",Long.toString(longValue(input.get("huSeed"),1,1,Long.MAX_VALUE)));
        putInt(out,input,"creditScore",Simulation.Bank.SCORE_MIN,Simulation.Bank.SCORE_MAX,Simulation.Bank.SCORE_START);putInt(out,input,"loanLate",0,1,0);
        // Up to three loans (2 Dec 2026). A save with one old loan becomes loan 1.
        boolean hasLoans=input.containsKey("ln0");double oldDebt=Double.longBitsToDouble(Long.parseLong(out.get("debt"))),oldSec=Double.longBitsToDouble(Long.parseLong(out.get("loanSeconds")));
        for(int k=0;k<Simulation.MAX_LOANS;k++){putBits(out,"ln"+k,hasLoans?Math.max(0,bits(input,"ln"+k,0)):(k==0?Math.max(0,oldDebt):0));putBits(out,"lt"+k,hasLoans?Math.max(0,Math.min(86400,bits(input,"lt"+k,0))):(k==0?Math.max(0,oldSec):0));putInt(out,input,"ll"+k,0,1,k==0&&!hasLoans?Integer.parseInt(out.get("loanLate")):0);}
        for(int i=0;i<Simulation.BUSINESSES;i++){putInt(out,input,"bld"+i,0,1000,0);out.put("bldAt"+i,Long.toString(longValue(input.get("bldAt"+i),0,0,Long.MAX_VALUE)));}putInt(out,input,"skips",0,100000,0);putInt(out,input,"taxOnTime",0,Integer.MAX_VALUE,0);out.put("shopBoostUntil",Long.toString(longValue(input.get("shopBoostUntil"),0,0,Long.MAX_VALUE)));
        // Connected-empire progression (Phase B). All optional: a save from before it loads with these defaults.
        putInt(out,input,"pgv",0,1000,0);putInt(out,input,"pgMig",0,1,0);putInt(out,input,"pgGate",0,(1<<Simulation.BUSINESSES)-1,0);
        putInt(out,input,"pgSh",0,1000000,0);putInt(out,input,"pgShc",Integer.MIN_VALUE,Integer.MAX_VALUE,0);putInt(out,input,"pgShd",Integer.MIN_VALUE,Integer.MAX_VALUE,0);
        putInt(out,input,"pgAg",0,(1<<Simulation.PROPERTIES)-1,0);out.put("pgAgAt",Long.toString(longValue(input.get("pgAgAt"),0,0,Long.MAX_VALUE)));putInt(out,input,"pgRent",0,1,0);
        putInt(out,input,"pgTd",0,(1<<Progress.TASKS.length)-1,0);out.put("pgClaim",Long.toString(longValue(input.get("pgClaim"),0,0,Long.MAX_VALUE)));
        for(int i=0;i<Progress.TASKS.length;i++)out.put("pgTs"+i,Long.toString(longValue(input.get("pgTs"+i),0,0,Long.MAX_VALUE)));
        // Cloud revision stamp (set only on an upload) and the Play purchase tokens already granted. The tokens live in the same atomic save as the rewards they paid for.
        out.put("rev",Long.toString(longValue(input.get("rev"),0,0,Long.MAX_VALUE)));out.put("packTokens",cleanTokens(input.get("packTokens")));
        for(int i=0;i<32;i++)putBits(out,"h"+i,Economy.stock(bits(input,"h"+i,base[0]),base[0]));
        MumbaiProgressCapsule.includeValidated(input,out);
        Object intraday=input.get("intradayV3");
        if(intraday instanceof String)out.put("intradayV3",IntradayMarket.Ledger.decode((String)intraday,base.length).encode());
        if(input.containsKey("intradayTestFunded"))putInt(out,input,"intradayTestFunded",0,IntradayMarket.PRACTICE_FUNDING_VERSION,0);
        long testWall=longValue(input.get("intradayTestWall"),0,0,Long.MAX_VALUE);
        long testSlot=longValue(input.get("intradayTestSlot"),-1,-1,253402300799999L);
        if(testWall>0&&testSlot>=0&&IntradayMarket.startAt(testSlot)==testSlot){
            out.put("intradayTestWall",Long.toString(testWall));
            out.put("intradayTestSlot",Long.toString(testSlot));
            out.put("intradayTestPrevious",Long.toString(longValue(input.get("intradayTestPrevious"),-1,-1,testSlot-1)));
        }
        return out;
    }
    static String cleanTokens(Object v){if(!(v instanceof String))return "";StringBuilder b=new StringBuilder();for(char c:((String)v).toCharArray())if(c=='|'||c=='-'||c=='_'||c=='.'||c=='='||Character.isLetterOrDigit(c)&&c<128)b.append(c);String s=b.toString();if(s.length()>8000){s=s.substring(s.length()-8000);int k=s.indexOf('|');s=k<0?"":s.substring(k);}return s;}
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
    private static double rawManagerNumber(Map<String,?> input,String key) {
        return ManagerProfit.clean(Double.longBitsToDouble(longValue(input.get(key),0,Long.MIN_VALUE,Long.MAX_VALUE)));
    }
    private static void putBits(Map<String,String> out,String key,double value){out.put(key,Long.toString(Double.doubleToRawLongBits(value)));}
    static byte[] encode(Map<String,?> source,long now) throws IOException {
        Properties props=new Properties();props.putAll(normalize(source,now));props.setProperty("version",props.containsKey(MumbaiProgressCapsule.KEY)?MumbaiProgressCapsule.SAVE_VERSION:Integer.toString(VERSION));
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
        String version=props.getProperty("version");
        boolean district=MumbaiProgressCapsule.SAVE_VERSION.equals(version);
        if(!"1".equals(version)&&!"2".equals(version)&&!"3".equals(version)&&!district)throw new UnsupportedVersionException();
        if(district!=props.containsKey(MumbaiProgressCapsule.KEY)
                ||(!district&&props.containsKey(MumbaiProgressCapsule.APPLY_KEY)))throw new CheckpointException();
        Map<String,String> source=new HashMap<>();for(String key:props.stringPropertyNames())source.put(key,props.getProperty(key));
        try{return normalize(source,now);}catch(IllegalArgumentException e){if(district)throw new CheckpointException();throw new IOException("Unusable save contents",e);}
    }
}
