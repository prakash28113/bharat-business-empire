package in.bharatempire.game;
import java.nio.file.*;
import java.util.*;
/** Compile against the preserved v0.7.1 Economy and SaveCodec, never the current codec. */
public class GenerateV071Fixture {
 public static void main(String[] args)throws Exception {
  if(SaveCodec.class.getDeclaredField("VERSION").getInt(null)!=2)throw new IllegalStateException("Requires the original v0.7.1 version-2 codec");
  Map<String,Object> state=new HashMap<>();state.put("cash",Double.doubleToRawLongBits(54321));state.put("xp",Double.doubleToRawLongBits(100));state.put("tapLevel",3);state.put("rewardMask",1);state.put("saved",1700000000000L);state.put("market",1700000000000L);
  for(int i=0;i<10;i++)state.put("b"+i,i+1);
  for(int i=0;i<5;i++)state.put("r"+i,i+1);
  double[] base={120,250,80,450};for(int i=0;i<4;i++){state.put("s"+i,i+2);state.put("p"+i,Double.doubleToRawLongBits(base[i]+10));}
  Files.write(Path.of(args[0]),SaveCodec.encode(state,1700000000000L));
 }
}
