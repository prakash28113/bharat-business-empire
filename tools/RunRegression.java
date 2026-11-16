import javax.tools.ToolProvider;
import java.nio.file.*;
public class RunRegression {
 public static void main(String[] args) throws Exception {
  Path out=Files.createTempDirectory("empire-tests");
  int result=ToolProvider.getSystemJavaCompiler().run(null,null,null,"-d",out.toString(),"app/src/main/java/in/bharatempire/game/Economy.java","tools/EconomyChecks.java","app/src/main/java/in/bharatempire/game/SaveCodec.java","tools/SaveChecks.java","app/src/main/java/in/bharatempire/game/Simulation.java","tools/SimulationChecks.java");
  if(result!=0)throw new AssertionError("Compilation failed");
  try(var loader=new java.net.URLClassLoader(new java.net.URL[]{out.toUri().toURL()})){
   for(String name:new String[]{"EconomyChecks","SaveChecks","SimulationChecks"})loader.loadClass("in.bharatempire.game."+name).getMethod("main",String[].class).invoke(null,(Object)new String[0]);
  }
 }
}
import javax.tools.ToolProvider;
import java.nio.file.*;
public class RunRegression {
 public static void main(String[] args) throws Exception {
  Path out=Files.createTempDirectory("empire-tests");
  int result=ToolProvider.getSystemJavaCompiler().run(null,null,null,"-d",out.toString(),"app/src/main/java/in/bharatempire/game/Economy.java","tools/EconomyChecks.java","app/src/main/java/in/bharatempire/game/SaveCodec.java","tools/SaveChecks.java");
  if(result!=0)throw new AssertionError("Compilation failed");
  try(var loader=new java.net.URLClassLoader(new java.net.URL[]{out.toUri().toURL()})){
   for(String name:new String[]{"EconomyChecks","SaveChecks"})loader.loadClass("in.bharatempire.game."+name).getMethod("main",String[].class).invoke(null,(Object)new String[0]);
  }
 }
}
