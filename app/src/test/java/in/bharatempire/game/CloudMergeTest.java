package in.bharatempire.game;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class CloudMergeTest {
 static Map<String,String> save(int properties,long saved,long rev){Map<String,Object> m=new HashMap<>();m.put("xp",Double.doubleToRawLongBits(500));m.put("prestige",1);m.put("r0",properties);m.put("saved",saved);m.put("rev",rev);return SaveCodec.normalize(m,saved);}
 static final long T=1_000_000_000_000L;
 @Test public void staleOlderPhoneNeverOverwritesCloudWithoutAsking(){
  Map<String,String> cloudFromB=save(0,T,T);          // phone B sold a property and uploaded (rev T)
  Map<String,String> localA=save(1,T+10*60_000L,0);   // phone A reopened later, so its "saved" is newer, same XP and prestige
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(localA,cloudFromB,T-5_000L));
  assertEquals("Never synced: still asks",CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(localA,cloudFromB,0));
 }
 @Test public void ownLastUploadMayBePushedAgain(){
  Map<String,String> cloud=save(0,T,T);Map<String,String> local=save(1,T+120_000L,0);
  assertEquals(CloudMerge.Decision.UPLOAD,CloudMerge.decide(local,cloud,T));
  assertEquals("Known revision and changed holdings",CloudMerge.Decision.UPLOAD,CloudMerge.decide(save(1,T+30_000L,0),cloud,T));
 }
 @Test public void storageTimestampAndRevisionAloneDoNotMakeAConflict(){
  Map<String,String> cloud=save(1,T,T), local=new HashMap<>(cloud);
  local.put("saved",Long.toString(T+999_000L));local.put("rev","0");
  assertEquals(CloudMerge.Decision.SAME,CloudMerge.decide(local,cloud,0));
 }
 @Test public void higherXpDoesNotAuthorizeAnOverwrite(){
  Map<String,Object> m=new HashMap<>();m.put("xp",Double.doubleToRawLongBits(900));m.put("prestige",1);m.put("saved",T);Map<String,String> ahead=SaveCodec.normalize(m,T);
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(ahead,save(0,T,T),0));
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(save(0,T,0),ahead,0));
  assertEquals(CloudMerge.Decision.UPLOAD,CloudMerge.decide(save(0,T,0),null,0));
 }
 @Test public void financialChangesAndPurchaseStateFromAnotherDeviceNeedAChoice(){
  Map<String,String> cloud=save(1,T,T), local=save(1,T+30_000L,0);
  local.put("cash",Long.toString(Double.doubleToRawLongBits(4400)));
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(local,cloud,0));
  local=save(1,T+30_000L,0);local.put("packTokens","|purchase-X|");
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(local,cloud,0));
 }
 @Test public void delayedUploadCannotReplaceANewerSnapshotOrARecreatedSlot(){
  byte[] reviewed={3,9}, newer={3,8};
  assertTrue(CloudMerge.matchesExpected(reviewed,new byte[]{3,9}));
  assertFalse(CloudMerge.matchesExpected(reviewed,newer));
  assertFalse(CloudMerge.matchesExpected(null,newer));
  assertFalse(CloudMerge.matchesExpected(reviewed,null));
  assertTrue(CloudMerge.matchesExpected(null,new byte[0]));
  assertTrue(CloudMerge.matchesExpected(new byte[0],null));
 }
 @Test public void choosingTheProviderVersionNeverTriggersAnAutomaticLocalUpload(){
  Map<String,String> chosen=save(0,T,T), local=save(1,T+1000,0);
  assertEquals(CloudMerge.Decision.UPLOAD,CloudMerge.decide(local,chosen,T)); // ordinary acknowledged write
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.afterChoosingCloudVersion(local,chosen));
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.afterChoosingCloudVersion(local,null));
  assertEquals(CloudMerge.Decision.SAME,CloudMerge.afterChoosingCloudVersion(chosen,chosen));
 }
 @Test public void purchaseTokensAndRevisionSurviveTheCodec()throws Exception{
  Map<String,Object> m=new HashMap<>();m.put("packTokens","|abc.DEF-1|zz|");m.put("rev",42L);
  Map<String,String> back=SaveCodec.decode(SaveCodec.encode(m,T),T);
  assertEquals("|abc.DEF-1|zz|",back.get("packTokens"));assertEquals("42",back.get("rev"));
  assertEquals("",SaveCodec.normalize(Collections.emptyMap(),T).get("packTokens"));
 }
}
