import javax.tools.ToolProvider;
import java.nio.file.*;
/** Host API shims exercise SaveStore policy; Android instrumentation verifies real AtomicFile/lifecycle behavior. */
public class RunSaveStoreChecks {
 public static void main(String[] args)throws Exception{
  Path src=Files.createTempDirectory("save-store-contract-");
  String[][] files={
   {"android/content/Context.java","package android.content; public class Context {private final java.io.File dir; public Context(java.io.File dir){this.dir=dir;} public java.io.File getFilesDir(){return dir;}}"},
   {"android/os/SystemClock.java","package android.os; public class SystemClock { public static long elapsedRealtime(){return 0;} }"},
   {"android/util/Log.java","package android.util; public class Log { public static int i(String a,String b){return 0;} public static int d(String a,String b){return 0;} public static int e(String a,String b,Throwable t){return 0;} }"},
   {"android/util/AtomicFile.java","package android.util; public class AtomicFile {private final java.io.File file; public AtomicFile(java.io.File f){file=f;} public java.io.File getBaseFile(){return file;} public java.io.InputStream openRead()throws java.io.IOException{return new java.io.FileInputStream(file);} public java.io.FileOutputStream startWrite()throws java.io.IOException{return new java.io.FileOutputStream(file);} public void finishWrite(java.io.FileOutputStream out)throws java.io.IOException{out.close();} public void failWrite(java.io.FileOutputStream out){try{out.close();}catch(Exception ignored){}} }"}
  };
  java.util.List<String> cmd=new java.util.ArrayList<>();cmd.add("-d");cmd.add(src.toString());
  for(String[] f:files){Path p=src.resolve(f[0]);Files.createDirectories(p.getParent());Files.writeString(p,f[1]);cmd.add(p.toString());}
  for(String file:new String[]{"Economy.java","GameContent.java","Simulation.java","SaveCodec.java","MumbaiProgressCapsule.java","MumbaiDistrict.java","MumbaiDistrictData.java","MumbaiDistrictInvestments.java","MumbaiDistrictMissions.java","MumbaiManagedRefills.java","MumbaiCatalogue.java","MumbaiVadaPav.java","ChaiRecovery.java","BusinessSupplies.java","Luxury.java","Prestige.java","Boost.java","Tax.java","Hustle.java","Progress.java","FinanceDisplay.java","SaveStore.java"})cmd.add("app/src/main/java/in/bharatempire/game/"+file);
  cmd.add("tools/SaveStoreChecks.java");
  if(ToolProvider.getSystemJavaCompiler().run(null,null,null,cmd.toArray(new String[0]))!=0)throw new AssertionError("Compile failed");
  try(var loader=new java.net.URLClassLoader(new java.net.URL[]{src.toUri().toURL()})){loader.loadClass("in.bharatempire.game.SaveStoreChecks").getMethod("main",String[].class).invoke(null,(Object)new String[0]);}
 }
}
