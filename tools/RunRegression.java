import javax.tools.ToolProvider;
import java.nio.file.*;
public class RunRegression {
 public static void main(String[] args) throws Exception {
  Path out=Files.createTempDirectory("empire-tests");
  int result=ToolProvider.getSystemJavaCompiler().run(null,null,null,"-d",out.toString(),"app/src/main/java/in/bharatempire/game/Economy.java","tools/EconomyChecks.java","app/src/main/java/in/bharatempire/game/MunimBrain.java","tools/MunimChecks.java","app/src/main/java/in/bharatempire/game/Boost.java","app/src/main/java/in/bharatempire/game/Tax.java","tools/TaxChecks.java","app/src/main/java/in/bharatempire/game/Hustle.java","tools/HustleChecks.java","app/src/main/java/in/bharatempire/game/Construction.java","app/src/main/java/in/bharatempire/game/Shop.java","tools/LongGameChecks.java","app/src/main/java/in/bharatempire/game/SfxData.java","app/src/main/java/in/bharatempire/game/MusicData.java","tools/MusicChecks.java","tools/SfxChecks.java","tools/BoostChecks.java","app/src/main/java/in/bharatempire/game/Market24.java","tools/Market24Checks.java","app/src/main/java/in/bharatempire/game/Luxury.java","tools/LuxuryChecks.java","app/src/main/java/in/bharatempire/game/Prestige.java","tools/PrestigeChecks.java","app/src/main/java/in/bharatempire/game/SaveCodec.java","tools/SaveChecks.java","app/src/main/java/in/bharatempire/game/GameContent.java","app/src/main/java/in/bharatempire/game/Simulation.java","tools/SimulationChecks.java","app/src/main/java/in/bharatempire/game/FinanceDisplay.java","tools/FinanceDisplayChecks.java","app/src/main/java/in/bharatempire/game/Progress.java","tools/ProgressChecks.java","tools/PropertyTierChecks.java","app/src/main/java/in/bharatempire/game/ReminderPlan.java","tools/ReminderChecks.java");
  if(result!=0)throw new AssertionError("Compilation failed");
  try(var loader=new java.net.URLClassLoader(new java.net.URL[]{out.toUri().toURL()})){
   for(String name:new String[]{"EconomyChecks","SaveChecks","SimulationChecks","FinanceDisplayChecks","Market24Checks","LuxuryChecks","PrestigeChecks","BoostChecks","SfxChecks","TaxChecks","MusicChecks","HustleChecks","LongGameChecks","MunimChecks","ProgressChecks","PropertyTierChecks","ReminderChecks"})loader.loadClass("in.bharatempire.game."+name).getMethod("main",String[].class).invoke(null,(Object)new String[0]);
  }
 }
}
