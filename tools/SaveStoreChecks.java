package in.bharatempire.game;
import java.nio.file.*;
import java.util.*;

/** Host contract checks using minimal Android API shims; not an AtomicFile durability test. */
public class SaveStoreChecks {
 static int checks;
 static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Check "+checks);}
 static byte[] futureSave()throws Exception {
  java.util.Properties props=new java.util.Properties();props.setProperty("version","99");props.setProperty("b0","900");
  java.io.ByteArrayOutputStream body=new java.io.ByteArrayOutputStream();props.store(body,"future save fixture");
  byte[] bytes=body.toByteArray();java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(bytes);
  java.io.ByteArrayOutputStream result=new java.io.ByteArrayOutputStream();result.write(("BBE2 "+Long.toHexString(crc.getValue())+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));result.write(bytes);return result.toByteArray();
 }
 public static void main(String[] args)throws Exception {
  Path dir=Files.createTempDirectory("save-recovery-");
  android.content.Context context=new android.content.Context(dir.toFile());
  SaveStore fresh=new SaveStore(context);
  check(fresh.load(Collections.emptyMap(),1000)!=null);
  check(fresh.save(Collections.singletonMap("b0",7),1000));
  check("7".equals(new SaveStore(context).load(Collections.emptyMap(),1000).get("b0")));
  byte[] bad={3,1,4};
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})Files.write(dir.resolve(name),bad);
  SaveStore blocked=new SaveStore(context);
  try{blocked.load(Collections.singletonMap("b0",2),1000);throw new AssertionError("Must not silently fall back to stale preferences");}catch(SaveStore.RecoveryRequiredException expected){check(true);}
  check(!blocked.save(Collections.singletonMap("b0",99),1000));
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})check(Arrays.equals(bad,Files.readAllBytes(dir.resolve(name))));
  Map<String,Object> state=new HashMap<>();state.put("b0",8);
  Files.write(dir.resolve("empire_v2.previous"),SaveCodec.encode(state,1000));
  check("8".equals(new SaveStore(context).load(Collections.emptyMap(),1000).get("b0")));
  Files.delete(dir.resolve("empire_v2.previous"));Files.delete(dir.resolve("empire_v2.save"));
  Files.write(dir.resolve("empire_v2.save.bak"),bad);
  try{new SaveStore(context).load(Collections.emptyMap(),1000);throw new AssertionError("Backup-only corruption must be protected");}catch(SaveStore.RecoveryRequiredException expected){check(true);}
  Files.delete(dir.resolve("empire_v2.save.bak"));
  byte[] future=futureSave(),supported=SaveCodec.encode(state,1000);
  for(boolean futurePrimary:new boolean[]{true,false}){
   byte[] primary=futurePrimary?future:supported,previous=futurePrimary?supported:future;
   Files.write(dir.resolve("empire_v2.save"),primary);Files.write(dir.resolve("empire_v2.previous"),previous);
   SaveStore downgrade=new SaveStore(context);
   try{downgrade.load(Collections.emptyMap(),1000);throw new AssertionError("Must protect future version in either generation");}catch(SaveStore.RecoveryRequiredException expected){check(true);}
   check(!downgrade.save(Collections.singletonMap("b0",99),1000));
   check(!new SaveStore(context).save(Collections.singletonMap("b0",99),1000));
   check(Arrays.equals(primary,Files.readAllBytes(dir.resolve("empire_v2.save"))));
   check(Arrays.equals(previous,Files.readAllBytes(dir.resolve("empire_v2.previous"))));
  }
  System.out.println("PASS: "+checks+" SaveStore host recovery contract assertions (Android shims; no durability claim)");
 }
}
