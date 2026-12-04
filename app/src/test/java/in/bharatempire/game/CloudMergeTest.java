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
  assertEquals("Under 60 s later: nothing to do",CloudMerge.Decision.SAME,CloudMerge.decide(save(1,T+30_000L,0),cloud,T));
 }
 @Test public void identicalHoldingsFromAnotherPhoneAreTheSame(){
  assertEquals(CloudMerge.Decision.SAME,CloudMerge.decide(save(1,T+999_000L,0),save(1,T,T),0));
 }
 @Test public void furtherAlongStillWins(){
  Map<String,Object> m=new HashMap<>();m.put("xp",Double.doubleToRawLongBits(900));m.put("prestige",1);m.put("saved",T);Map<String,String> ahead=SaveCodec.normalize(m,T);
  assertEquals(CloudMerge.Decision.UPLOAD,CloudMerge.decide(ahead,save(0,T,T),0));
  assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(save(0,T,0),ahead,0));
  assertEquals(CloudMerge.Decision.UPLOAD,CloudMerge.decide(save(0,T,0),null,0));
 }
 @Test public void purchaseTokensAndRevisionSurviveTheCodec()throws Exception{
  Map<String,Object> m=new HashMap<>();m.put("packTokens","|abc.DEF-1|zz|");m.put("rev",42L);
  Map<String,String> back=SaveCodec.decode(SaveCodec.encode(m,T),T);
  assertEquals("|abc.DEF-1|zz|",back.get("packTokens"));assertEquals("42",back.get("rev"));
  assertEquals("",SaveCodec.normalize(Collections.emptyMap(),T).get("packTokens"));
 }
}
