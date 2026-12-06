package in.bharatempire.game;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.core.app.ActivityScenario;
import org.junit.Test;import org.junit.runner.RunWith;import static org.junit.Assert.*;
import java.io.*;

/** Phase B: a save written before the progression keys existed is installed over, then migrated with gates still inactive. */
@RunWith(AndroidJUnit4.class) public class ProgressMigrationTest {
 static{CityView.animations=false;}
 @Test public void oldSaveMigratesAndPersists()throws Exception{
  android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
  assertTrue("QA variant",context.getPackageName().endsWith(".qa"));
  ByteArrayOutputStream fixture=new ByteArrayOutputStream();
  try(InputStream asset=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("v071-migration.save")){byte[] b=new byte[4096];int n;while((n=asset.read(b))!=-1)fixture.write(b,0,n);}
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();
  android.util.AtomicFile file=new android.util.AtomicFile(new File(context.getFilesDir(),"empire_v2.save"));FileOutputStream out=file.startWrite();try{out.write(fixture.toByteArray());file.finishWrite(out);}catch(Exception e){file.failWrite(out);throw e;}
  // The file on disk is the old format: decoding it yields the safe defaults for every new key.
  java.util.Map<String,String> raw=SaveCodec.decode(fixture.toByteArray(),System.currentTimeMillis());
  assertEquals("old file decodes with the not-migrated default","0",raw.get("pgMig"));assertEquals("0",raw.get("pgv"));assertEquals("0",raw.get("pgGate"));
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{
    assertEquals(1,app.owned[0]);assertEquals(10,app.owned[9]);assertEquals(0,app.owned[10]);assertEquals(0,app.owned[11]);
    assertEquals(2,app.shares[0]);assertEquals(3,app.tapLevel);assertTrue(app.cash>=54321);
    Progress p=app.simulation.progress;assertEquals(1,p.migrated);
    for(int j=0;j<=9;j++)assertTrue("gate "+j+" latched",(p.gateMask>>j&1)!=0);
    assertEquals("business 10 gate not latched",0,p.gateMask>>10&1);
    assertEquals("purchased-share counter starts at zero",0,p.sharesBought);
    assertFalse("gates stay inactive",Progress.GATES_ENFORCED);
    assertTrue("every business stays buildable",p.canBuild(11,app.progressFacts()));
    app.lastSaved=System.currentTimeMillis();app.save();});
   scenario.recreate();
   scenario.onActivity(app->{assertEquals(1,app.simulation.progress.migrated);assertEquals(10,app.owned[9]);assertEquals(2,app.shares[0]);});
  }
  // The roadmap preview opens without crashing and is informational only.
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.openEmpire(10);app.openEmpire(0);});}
  // The file written by the new build carries the new keys and still decodes.
  java.util.Map<String,String> now=new SaveStore(context).load(java.util.Collections.emptyMap(),System.currentTimeMillis());
  assertEquals("1",now.get("pgMig"));assertEquals("1",now.get("pgv"));assertNotNull(now.get("pgClaim"));
 }
}
