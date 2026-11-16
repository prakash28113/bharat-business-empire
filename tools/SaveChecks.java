package in.bharatempire.game;
import java.util.*;
import java.io.*;
public class SaveChecks {
 static int passed;
 static void check(boolean value){if(!value)throw new AssertionError("Save check "+(passed+1));passed++;}
 public static void main(String[] args)throws Exception {
  Map<String,Object> legacy=new HashMap<>();legacy.put("cash",Double.doubleToRawLongBits(125000));legacy.put("xp",Double.doubleToRawLongBits(9000));legacy.put("b0",5);legacy.put("s1",12);legacy.put("r0",2);legacy.put("tapLevel",4);legacy.put("saved",1000L);legacy.put("rewardMask",3);
  Map<String,String> migrated=SaveCodec.normalize(legacy,2000);
  check(Double.longBitsToDouble(Long.parseLong(migrated.get("cash")))==125000);
  check(migrated.get("b0").equals("5"));check(migrated.get("r0").equals("2"));check(migrated.get("s1").equals("12"));check(migrated.get("rewardMask").equals("3"));
  byte[] encoded=SaveCodec.encode(legacy,2000);check(SaveCodec.decode(encoded,9000).equals(migrated));
  legacy.put("cash",Double.doubleToRawLongBits(-500));legacy.put("xp",Double.doubleToRawLongBits(Double.NaN));legacy.put("b0","broken");legacy.put("r0",-2);legacy.put("tapLevel",Integer.MAX_VALUE);legacy.put("s0",new Object());
  Map<String,String> repaired=SaveCodec.normalize(legacy,3000);
  check(Double.longBitsToDouble(Long.parseLong(repaired.get("cash")))==1000);check(Double.longBitsToDouble(Long.parseLong(repaired.get("xp")))==0);check(repaired.get("b0").equals("0"));check(repaired.get("r0").equals("0"));check(repaired.get("tapLevel").equals("200"));check(repaired.get("s0").equals("0"));
  for(int length=0;length<encoded.length;length++){try{SaveCodec.decode(Arrays.copyOf(encoded,length),3000);throw new AssertionError("Truncated save accepted");}catch(IOException expected){passed++;}}
  for(int i=0;i<encoded.length;i++){byte[] corrupt=encoded.clone();corrupt[i]^=4;try{SaveCodec.decode(corrupt,3000);throw new AssertionError("Corruption accepted");}catch(IOException expected){passed++;}}
  Random random=new Random(8);for(int n=0;n<1000;n++){Map<String,Object> state=new HashMap<>();state.put("cash",random.nextLong());state.put("b0",random.nextInt());state.put("s2",random.nextInt());Map<String,String> norm=SaveCodec.normalize(state,3000);check(SaveCodec.decode(SaveCodec.encode(state,3000),3000).equals(norm));}
  System.out.println("PASS: "+passed+" save migration, truncation, corruption and round-trip assertions");
 }
}
