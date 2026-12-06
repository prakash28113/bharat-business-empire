package in.bharatempire.game;
import java.util.*;
public class SimulationChecks {
 static int passed;
 static void check(boolean condition){if(!condition)throw new AssertionError("Simulation assertion "+(passed+1));passed++;}
 static void near(double a,double b){check(Math.abs(a-b)<Math.max(1e-7,Math.abs(b)*1e-10));}
 static byte[] legacyEnvelope(Map<String,Object> state,int version)throws Exception {
  Properties props=new Properties();for(Map.Entry<String,Object> entry:state.entrySet())props.setProperty(entry.getKey(),entry.getValue().toString());props.setProperty("version",Integer.toString(version));java.io.ByteArrayOutputStream body=new java.io.ByteArrayOutputStream();props.store(body,"legacy fixture");byte[] bytes=body.toByteArray();java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(bytes);java.io.ByteArrayOutputStream result=new java.io.ByteArrayOutputStream();result.write(("BBE2 "+Long.toHexString(crc.getValue())+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));result.write(bytes);return result.toByteArray();
 }
 public static void main(String[] args)throws Exception {
  check(GameContent.BUSINESS_NAMES[0].equals("Chai Stall"));
  check(GameContent.BUSINESS_NAMES[9].equals("Business Conglomerate"));
  check(Simulation.BUSINESSES==12);
  for(int i=0;i<Simulation.BUSINESSES;i++) {
   check(GameContent.BUSINESS_COST[i]>0 && Double.isFinite(GameContent.BUSINESS_COST[i]));
   check(GameContent.BUSINESS_RATE[i]>0 && GameContent.BUSINESS_LEVEL[i]>=1);
   check(GameContent.BUSINESS_INDUSTRY[i]>=0 && GameContent.BUSINESS_INDUSTRY[i]<GameContent.INDUSTRIES.length);
  }
  Map<String,Object> expanded=new HashMap<>();expanded.put("b10",3);expanded.put("b11",2);expanded.put("bu11",4);
  Map<String,String> catalogReload=SaveCodec.decode(SaveCodec.encode(expanded,1000),1000);
  check(catalogReload.get("b10").equals("3") && catalogReload.get("b11").equals("2"));
  Simulation expandedReload=new Simulation();expandedReload.load(catalogReload);check(expandedReload.upgrades[11]==4);
  near(Simulation.Business.revenue(.5,10,0,0,0,0,0),5);
  near(Simulation.Business.expense(100),12);
  check(Simulation.Business.upgradeCost(500,2)>Simulation.Business.upgradeCost(500,1));
  check(Simulation.Business.saleValue(500,1,0)<500);
  check(Simulation.Business.revenue(.5,10,1,2,1,1,1)>5);
  check(Simulation.Workforce.payroll(.5,2,1,1)==0);
  for(int[] c:new int[][]{{4,3,2,1,2},{0,20,0,0,0},{20,20,10,1,5},{7,0,0,0,0},{0,1,0,1,0}}){int lv=Simulation.Business.migrateLevel(c[0],c[1],c[2],c[3],c[4]);check(lv>=c[0]&&lv<=Simulation.Business.MAX_LEVEL);check(Simulation.Business.revenue(1,1,lv,0,0,c[3],0)+1e-9>=Math.min(Simulation.Business.legacyMultiplier(c[0],c[1],c[2],c[3],c[4]),(1+.25*Simulation.Business.MAX_LEVEL)*(1+.15*c[3])));}
  check(Simulation.Business.migrateLevel(4,3,2,1,2)==9);check(Simulation.Business.revenue(1,1,Simulation.Business.migrateLevel(20,20,10,1,5),0,0,1,0)>=Simulation.Business.legacyMultiplier(20,20,10,1,5));
  check(Simulation.Property.migrateLevel(10)==3&&Simulation.Property.migrateLevel(1)==1&&Simulation.Property.migrateLevel(0)==0&&Simulation.Property.migrateLevel(4)==2);
  near(Simulation.Bank.credit(20000,1),10000);near(Simulation.Bank.credit(20000,99),10000);check(Simulation.Bank.credit(1e12,1)==Simulation.Bank.CREDIT_CAP);
  near(Simulation.Property.rent(10,2,3),60);near(Simulation.Property.rent(10,2,9),60);
  near(Simulation.Property.maintenance(100),8);
  near(Simulation.Bank.savingsInterest(10000,86400),10000*.01/3);
  near(Simulation.Bank.loanInterest(10000,86400),10000*.03/3);
  near(Simulation.Bank.loanInterest(10000,-1),0);
  Simulation bank=new Simulation();double cash=500000;
  Random random=new Random(13);
  for(int n=0;n<1000;n++){
   double amount=random.nextInt(10000)+1,total=cash+bank.savings;
   if(random.nextBoolean()){if(bank.deposit(amount,cash))cash-=amount;}else if(bank.withdraw(amount))cash+=amount;
   near(cash+bank.savings,total);check(cash>=0&&bank.savings>=0);
  }
  check(!bank.deposit(-1,cash));check(!bank.deposit(Double.NaN,cash));check(!bank.withdraw(Double.POSITIVE_INFINITY));
  check(!bank.borrow(5000,0,1));check(bank.borrow(5000,20000,3));check(bank.borrow(5000,20000,3));check(!bank.borrow(5000,20000,3));near(bank.loanCount(),2);
  cash+=10000;near(bank.debt,10000);bank.accrue(100);check(bank.debt>5000);check(bank.loanSeconds<86400);double due=bank.debt;double paid=bank.repay(1000,200);near(paid,200);near(bank.debt,due-200);paid=bank.repay(bank.debt,1e6);near(bank.debt,0);near(bank.loanSeconds,0);
  bank.savings=10000;bank.staff[0]=3;bank.training[0]=2;bank.upgrades[0]=4;bank.managers[0]=1;bank.automation[0]=2;bank.propertyUpgrades[0]=3;bank.watch[7]=1;bank.basis[7]=1500;bank.city=2;bank.prestige=1;
  Map<String,Object> state=new HashMap<>();bank.save(state);state.put("cash",Double.doubleToRawLongBits(cash));state.put("b0",2);state.put("s7",4);
  Map<String,String> restored=SaveCodec.decode(SaveCodec.encode(state,1000),1000);Simulation next=new Simulation();next.load(restored);
  near(next.savings,10000);check(next.staff[0]==0&&next.training[0]==0&&next.upgrades[0]==4&&next.managers[0]==1&&next.automation[0]==0&&next.propertyUpgrades[0]==3);check(next.watch[7]==1);near(next.basis[7],1500);check(next.city==2&&next.prestige==1);check(restored.get("s7").equals("4"));
  Map<String,Object> legacy=new HashMap<>();legacy.put("b0",7);legacy.put("s0",2);legacy.put("p0",Double.doubleToRawLongBits(130));Simulation old=new Simulation();Map<String,String> migrated=SaveCodec.decode(legacyEnvelope(legacy,2),1000);old.load(migrated);check(migrated.get("b0").equals("7"));near(old.savings,0);near(old.debt,0);near(old.basis[0],260);
  for(String key:new String[]{"savings","debt","basis0"})legacy.put(key,Double.doubleToRawLongBits(Double.NaN));legacy.put("w0",Integer.MAX_VALUE);legacy.put("bu0",-100);Map<String,String> repaired=SaveCodec.normalize(legacy,1000);Simulation safe=new Simulation();safe.load(repaired);near(safe.savings,0);near(safe.debt,0);check(safe.staff[0]==0&&safe.upgrades[0]==7);
  check(Simulation.Progression.cityFor(1e12)==7);check(Simulation.Progression.cityFor(1e10)==5);check(Simulation.Progression.cityFor(1e8)==3);check(Simulation.Progression.cityFor(1e7)==2);check(Simulation.Progression.cityFor(1e6)==1);check(Simulation.Progression.cityFor(999999)==0);check(Simulation.Market.nextPrice(100,100,0,0)>=25);
  try{SaveCodec.decode(legacyEnvelope(legacy,99),1000);throw new AssertionError("Future save version accepted");}catch(java.io.IOException expected){check(expected instanceof SaveCodec.UnsupportedVersionException);}
  byte[] fixtureV071=java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("app/src/androidTest/assets/v071-migration.save"));int fixtureHeader=0;while(fixtureV071[fixtureHeader]!='\n')fixtureHeader++;Properties fixtureProperties=new Properties();fixtureProperties.load(new java.io.ByteArrayInputStream(fixtureV071,fixtureHeader+1,fixtureV071.length-fixtureHeader-1));check("2".equals(fixtureProperties.getProperty("version")));
  Map<String,String> actualV071=SaveCodec.decode(fixtureV071,1700000010000L);
  for(int i=0;i<10;i++)check(actualV071.get("b"+i).equals(Integer.toString(i+1)));
  check(actualV071.get("b10").equals("0"));check(actualV071.get("b11").equals("0"));
  for(int i=0;i<5;i++)check(actualV071.get("r"+i).equals(Integer.toString(i+1)));
  for(int i=0;i<4;i++){check(actualV071.get("s"+i).equals(Integer.toString(i+2)));near(Simulation.bits(actualV071,"p"+i),GameContent.STOCK_BASE[i]+10);near(Simulation.bits(actualV071,"basis"+i),(GameContent.STOCK_BASE[i]+10)*(i+2));}
  for(int i=4;i<8;i++){check(actualV071.get("s"+i).equals("0"));near(Simulation.bits(actualV071,"p"+i),GameContent.STOCK_BASE[i]);near(Simulation.bits(actualV071,"basis"+i),0);}
  Simulation migratedV071=new Simulation();migratedV071.load(actualV071);
  for(int i=0;i<Simulation.BUSINESSES;i++){check(migratedV071.staff[i]==0);check(migratedV071.training[i]==0);check(migratedV071.managers[i]==0);check(migratedV071.automation[i]==0);check(migratedV071.upgrades[i]==0);}
  near(migratedV071.savings,0);near(migratedV071.debt,0);check(actualV071.equals(SaveCodec.decode(SaveCodec.encode(actualV071,1700000010000L),1700000010000L)));
  System.out.println("PASS: "+passed+" business, payroll, bank, loan, property and v0.8 migration assertions");
 }
}