package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;

/** All expansion records and transactions are QA-only, independent of legacy money and plots. */
final class MumbaiDistrict {
    static final int SIZE=17;
    static final long STOCK=600_000, WINDOW=28_800_000, DEN=300_000;
    static final long START=2_000_000L, TEST_TOP_UP=2_000_000_000_000L, LIMIT=90_000_000_000_000L;
    static final String RECORD="mumbai:district:v1";
    static final class Shop {
        int level,target;
        long due, stock, remainder;
        boolean licence,closed;
        final int[] staff=new int[4];
        int count(){int n=0;for(int l:staff)if(l>0)n++;return n;}
        boolean selling(){return level>0&&licence&&!closed&&stock>0;}
        int art(){return level==0?0:MumbaiCatalogue.artLevel(level);}
    }
    final Shop[] shops=new Shop[SIZE];
    long funds=START, earned, spent, clock;
    MumbaiDistrict(){for(int i=0;i<SIZE;i++)shops[i]=new Shop();}
    long wallet(){return funds+earned-spent;}
    static long paise(long rupees){return rupees*100L;}
    boolean eligible(int i){
        return i==0||shops[i-1].level>=MumbaiDistrictData.ROWS[i].gate;
    }
    long licence(int i){return i==0?0:paise(MumbaiDistrictData.ROWS[i].licence);}
    long quote(int i){return shops[i].level<10?paise(MumbaiDistrictData.ROWS[i].cost[shops[i].level]):0;}
    long restockQuote(int i){Shop s=shops[i];return s.level>0?paise(i==0?10:Math.max(10,MumbaiDistrictData.ROWS[i].rate[s.level-1])):0;}
    long rate(int i){Shop s=shops[i];if(s.level==0)return 0;long base=paise(MumbaiDistrictData.ROWS[i].rate[s.level-1]);int bonus=0;for(int level:s.staff)bonus+=level;return base*(100L+bonus*2)/100;}
    int capacity(int i){Shop s=shops[i];return s.level==0?0:MumbaiDistrictData.ROWS[i].capacity[s.level-1];}
    long staffQuote(int i,int k){return Math.max(100L,rate(i))*(shops[i].staff[k]+1);}
    boolean expense(long p){if(p<0||p>wallet())return false;spent+=p;return true;}
    boolean topUp(){if(funds>LIMIT-TEST_TOP_UP)return false;funds+=TEST_TOP_UP;return true;}
    boolean license(int i){Shop s=shops[i];if(s.licence||!eligible(i)||!expense(licence(i)))return false;s.licence=true;return true;}
    boolean buy(int i,long now){
        Shop s=shops[i];if(now<=0||now<clock||s.level==10||s.target!=0||!eligible(i)||!s.licence||!expense(quote(i)))return false;
        int level=s.level+1, minutes=MumbaiDistrictData.ROWS[i].minutes[level-1];
        if(minutes>0){s.target=level;s.due=now+minutes*60_000L;}
        else s.level=level;
        if(clock==0)clock=now;
        return true;
    }
    boolean supplies(int i){Shop s=shops[i];if(s.level==0||s.stock>=STOCK||!expense(restockQuote(i)))return false;s.stock=STOCK;return true;}
    boolean close(int i){Shop s=shops[i];if(s.level==0)return false;s.closed=!s.closed;return true;}
    boolean staff(int i,int k){
        Shop s=shops[i];if(k<0||k>=capacity(i)||s.staff[k]>=10||!expense(staffQuote(i,k)))return false;
        s.staff[k]++;return true;
    }
    boolean completeQaTimer(int i,long now){
        if(shops[i].target==0||now<clock||now<=0)return false;
        shops[i].due=now;advance(now,false);return true;
    }
    void advance(long now,boolean offline){
        if(now<=0||now<clock)return;
        long start=clock==0?now:Math.max(clock,now-WINDOW);
        for(int i=0;i<SIZE;i++){
            Shop s=shops[i];long salesFrom=start;
            if(s.target!=0&&s.due<=now){
                long ended=Math.max(start,s.due);credit(i,ended-start,offline);
                boolean opening=s.level==0;
                s.level=s.target;s.target=0;s.due=0;
                if(opening)s.stock=STOCK;
                salesFrom=ended;
            }
            credit(i,now-salesFrom,offline);
        }
        clock=now;
    }
    private void credit(int i,long elapsed,boolean offline){
        Shop s=shops[i];if(elapsed<=0||!s.selling())return;
        long used=Math.min(s.stock,elapsed);s.stock-=used;
        long value=used*rate(i)*(offline?3:5)+s.remainder;
        earned+=Math.min(LIMIT-earned,value/DEN);
        s.remainder=value%DEN;
    }
    static MumbaiDistrict fromPilot(MumbaiVadaPav v){
        MumbaiDistrict out=new MumbaiDistrict();
        if(v!=null&&v.active()){
            Shop s=out.shops[0];s.level=v.level;s.target=v.target;s.due=v.due;s.licence=true;s.closed=v.closed;
            s.stock=Math.round(v.stock*1000);out.clock=v.last;out.funds=Math.round(v.wallet*100);
        }
        return out;
    }
    String serialize(){
        StringBuilder b=new StringBuilder("1|").append(clock).append('|').append(funds).append('|').append(earned).append('|').append(spent);
        for(int i=0;i<SIZE;i++){
            Shop s=shops[i];b.append('\n').append(MumbaiDistrictData.ROWS[i].id).append('|').append(s.level).append('|').append(s.target).append('|').append(s.due)
             .append('|').append(s.stock).append('|').append(s.remainder).append('|').append(s.licence?1:0).append('|').append(s.closed?1:0);
            for(int staff:s.staff)b.append('|').append(staff);
        }return b.toString();
    }
    static MumbaiDistrict read(String raw){
        if(raw==null||raw.length()>10_000)return null;
        try{
            String[] lines=raw.split("\\n",-1);if(lines.length!=SIZE+1)return null;
            String[] t=lines[0].split("\\|",-1);if(t.length!=5||!"1".equals(t[0]))return null;
            MumbaiDistrict out=new MumbaiDistrict();out.clock=number(t[1],Long.MAX_VALUE);
            out.funds=number(t[2],LIMIT);out.earned=number(t[3],LIMIT);out.spent=number(t[4],out.funds+out.earned);
            Map<String,Integer> ids=new HashMap<>();for(int i=0;i<SIZE;i++)ids.put(MumbaiDistrictData.ROWS[i].id,i);
            for(int k=1;k<lines.length;k++){
                String[] p=lines[k].split("\\|",-1);if(p.length!=12)return null;
                Integer idx=ids.remove(p[0]);if(idx==null)return null;
                Shop s=out.shops[idx];s.level=(int)number(p[1],10);s.target=(int)number(p[2],10);s.due=number(p[3],Long.MAX_VALUE);
                s.stock=number(p[4],STOCK);s.remainder=number(p[5],DEN-1);s.licence=number(p[6],1)==1;s.closed=number(p[7],1)==1;
                for(int j=0;j<4;j++)s.staff[j]=(int)number(p[8+j],j<out.capacity(idx)?10:0);
                if((s.level!=0||s.target!=0)&&!s.licence)return null;
                if(s.level==0&&(s.closed||s.stock!=0||s.remainder!=0))return null;
                if(s.target==0?s.due!=0:(s.level!=0&&s.level!=4&&s.level!=9)||s.target!=s.level+1||s.due<=out.clock)return null;
            }
            return out;
        }catch(RuntimeException e){return null;}
    }
    private static long number(String s,long max){long n=Long.parseLong(s);if(n<0||n>max)throw new IllegalArgumentException();return n;}
}
