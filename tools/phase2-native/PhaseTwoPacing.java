package in.bharatempire.game;

/** Deterministic QA candidate pacing, not a tuning recommendation or device test. */
public final class PhaseTwoPacing{
 static final long START=1_700_000_000_000L, DAY=86_400_000L;
 static void advanceSession(MumbaiDistrict d,long start,int minutes){
   d.advance(start,true);
   for(long t=start;t<start+minutes*60_000L;t+=60_000L){
    d.advance(t,false,true);
    for(int i=0;i<17;i++){
     MumbaiDistrict.Shop s=d.shops[i];
     if(s.level==0&&s.target==0&&d.eligible(i)&&d.wallet()>=d.licence(i)+d.quote(i)){
         if(!s.licence)d.license(i);
         d.buy(i,t);
     }
    }
    for(int i=16;i>=0;i--){
     MumbaiDistrict.Shop s=d.shops[i];
     if(s.level>0&&s.target==0&&s.level<5&&d.wallet()>=d.quote(i)+20_000)d.buy(i,t);
     if(s.level>0&&s.stock<60_000&&d.wallet()>=d.restockQuote(i)+15_000)d.supplies(i);
    }
   }
   d.advance(start+minutes*60_000L,false,true);
 }
 public static void main(String[] a){
  for(int[] sessions:new int[][]{{20,0,0},{20,20,0},{45,45,45}}){
   MumbaiDistrict d=new MumbaiDistrict();int day17=0;
   for(int day=1;day<=90;day++){
    for(int i=0;i<sessions.length;i++)if(sessions[i]!=0)advanceSession(d,START+day*DAY+i*8*3_600_000L,sessions[i]);
    if(day17==0&&d.shops[16].level>0)day17=day;
   }
   int opened=0,five=0;for(MumbaiDistrict.Shop s:d.shops){if(s.level>0)opened++;if(s.level>=5)five++;}
   System.out.printf("sessions=%s day90=%d businesses, %d at level5; portDay=%d; walletPaise=%d; conserved=%s%n",java.util.Arrays.toString(sessions),opened,five,day17,d.wallet(),d.wallet()>=0);
  }
 }
}
