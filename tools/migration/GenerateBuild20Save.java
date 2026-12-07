package in.bharatempire.game;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Run with build 20's source classes, never against a tester's actual save. */
public final class GenerateBuild20Save {
    public static void main(String[] args) throws Exception {
        long now=1790000000000L;
        Map<String,Object> in=new HashMap<>();
        in.put("cityMap","8");in.put("city",0);in.put("saved",now);in.put("rev",now-1000);
        in.put("cash",Double.doubleToRawLongBits(84250.75));
        in.put("xp",Double.doubleToRawLongBits(3780.5));
        in.put("savings",Double.doubleToRawLongBits(12345.25));
        in.put("prestige",2);in.put("founderShares",7);in.put("skips",8);in.put("rewardMask",5);
        in.put("packTokens","|fixture-old-receipt.A|fixture-old-receipt.B|");
        for(int i=0;i<Simulation.BUSINESSES;i++){
            in.put("b"+i,i+1);in.put("bu"+i,i%5);in.put("w"+i,i%4);in.put("m"+i,i%2);
        }
        for(int i=0;i<Simulation.PROPERTIES;i++){in.put("r"+i,2+i);in.put("pu"+i,i%6);}
        for(int i=0;i<Simulation.STOCKS;i++)in.put("s"+i,20+i);
        in.put("ln0",Double.doubleToRawLongBits(14500.5));
        in.put("lt0",Double.doubleToRawLongBits(3600));
        in.put("market", now-2000);
        Files.write(Path.of(args[0]),SaveCodec.encode(in,now));
    }
}
