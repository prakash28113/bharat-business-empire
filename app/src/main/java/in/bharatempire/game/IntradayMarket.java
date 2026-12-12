package in.bharatempire.game;

/** Separate earned-only game cash and positions. No broker, payment or external prices. */
final class IntradayMarket {
    static final long MINUTE=60_000L, DAY=1440*MINUTE, OFFSET_IST=330*MINUTE, DURATION=15*MINUTE;
    static final long[] START={660*MINUTE,840*MINUTE,1140*MINUTE};
    static final int MAX_SHARES=1000000;
    static final double MAX_CASH=1e15;
    interface Quotes { double quote(int stock,long millis); }

    static long startAt(long time) {
        long day=Math.floorDiv(time+OFFSET_IST,DAY)*DAY-OFFSET_IST;
        for(long s:START) if(time>=day+s&&time<day+s+DURATION) return day+s;
        return -1;
    }
    static long nextAt(long time) {
        long day=Math.floorDiv(time+OFFSET_IST,DAY)*DAY-OFFSET_IST;
        for(long s:START) if(time<day+s) return day+s;
        return day+DAY+START[0];
    }
    // Fixed 20-second ticks. Same for every player and independent of orders.
    // Keep a small ordinary movement underneath larger temporary session shocks.
    static final long QUOTE_TICK=20_000L;
    static int moveBasisPoints(int stock,long start,long time) {
        long tick=Math.max(0,Math.min(DURATION,(time-start)))/QUOTE_TICK;
        if(tick==0)return 0;
        long bits=(start/QUOTE_TICK)*0x9E3779B97F4A7C15L
            ^ (stock+1)*0xD1B54A32D192ED03L ^ tick*0x94D049BB133111EBL;
        bits=(bits^(bits>>>30))*0xBF58476D1CE4E5B9L;
        bits=(bits^(bits>>>27))*0x94D049BB133111EBL;
        bits^=bits>>>31;
        long bucket=Math.floorMod(bits,10_000L);
        if(bucket<3500)return (int)Math.floorMod(bits>>>13,401)-200;
        return (bucket%2==0?1:-1)*(350+(int)Math.floorMod(bits>>>13,851));
    }
    static double sessionQuote(int stock,long start,long time,Quotes base) {
        if(start<0)return base.quote(stock,time);
        long at=start+Math.max(0,Math.min(DURATION,time-start))/QUOTE_TICK*QUOTE_TICK;
        double quote=base.quote(stock,at);
        if(!Double.isFinite(quote)||quote<=0)return Double.NaN;
        return Math.max(.01,Math.round(quote*(1.0+moveBasisPoints(stock,start,at)/10000.0)*100)/100.0);
    }

    static long practiceTime(long wall, long startedWall, long slot) {
        return startedWall>0&&slot>=0 ? slot+Math.min(DURATION,Math.max(0,wall-startedWall)):wall;
    }
    static double validCash(double cash) { return Double.isFinite(cash)&&cash>0?Math.min(cash,MAX_CASH):0.0; }

    static final class Ledger {
        final double available;
        final long openSession;
        final long lastClosed;
        final int[] held;
        final double[] basis;
        final boolean funding;
        Ledger(int stocks) { this(0,-1,-1,new int[stocks],new double[stocks],false); }
        Ledger(double balance,long open,long closed,int[] quantities,double[] cost,boolean fund) {
            available=validCash(balance); openSession=open; lastClosed=closed;
            held=quantities.clone();basis=cost.clone();funding=fund;
        }
        Ledger funding(boolean enabled) { return new Ledger(available,openSession,lastClosed,held,basis,enabled); }
        Ledger earn(double amount) { return new Ledger(available+validCash(amount),openSession,lastClosed,held,basis,funding); }
        Ledger resetAfterPractice(long previousClose) {
            if(openSession>=0)return this;
            return new Ledger(available,-1,previousClose,held,basis,false);
        }
        Ledger sweep() { return new Ledger(0,openSession,lastClosed,held,basis,funding); }
        // Internal provenance only. The player has one game cash balance.
        Ledger limit(double wallet) {
            double allowed=Math.min(available,validCash(wallet));
            return allowed==available?this:new Ledger(allowed,openSession,lastClosed,held,basis,funding);
        }
        boolean canTrade(long now) { long session=startAt(now);return session>=0&&session>lastClosed&&(openSession<0||openSession==session); }
        Ledger trade(int stock,int qty,boolean buy,long now,Quotes quotes) {
            if(stock<0||stock>=held.length||qty<1||qty>MAX_SHARES||!canTrade(now))return this;
            int[] positions=held.clone();
            if(buy?qty>MAX_SHARES-positions[stock]:qty>positions[stock])return this;
            double quoted=quotes.quote(stock,now), total=quoted*qty;
            if(!Double.isFinite(total)||total<=0||buy&&total>available)return this;
            double[] nextBasis=basis.clone();
            nextBasis[stock]=buy?Math.min(MAX_CASH,basis[stock]+total)
                :qty==held[stock]?0:basis[stock]*(held[stock]-qty)/held[stock];
            positions[stock]+=buy?qty:-qty;
            return new Ledger(available+(buy?-total:total),startAt(now),lastClosed,positions,nextBasis,funding);
        }
        Ledger settle(long now,Quotes quotes) {
            if(openSession<0||now<openSession+DURATION) return this;
            double total=0;
            for(int i=0;i<held.length;i++)if(held[i]>0) {
                double quote=quotes.quote(i,openSession+DURATION);
                if(!Double.isFinite(quote)||quote<=0)return this;
                total+=quote*held[i];
            }
            return new Ledger(available+total,-1,openSession,new int[held.length],new double[held.length],funding);
        }
        String encode() {
            StringBuilder b=new StringBuilder().append(Double.doubleToLongBits(available))
                .append(':').append(openSession).append(':').append(lastClosed).append(':').append(funding?1:0);
            for(int i=0;i<held.length;i++)b.append(':').append(held[i]).append(':').append(Double.doubleToLongBits(basis[i]));
            return b.toString();
        }
        static Ledger decode(String raw,int count) {
            if(raw==null||raw.length()>102+count*30)return new Ledger(count);
            try {
                String[] a=raw.split(":",-1);
                if(a.length!=2*count+4||!a[3].matches("[01]"))return new Ledger(count);
                double cash=Double.longBitsToDouble(Long.parseLong(a[0]));
                long open=Long.parseLong(a[1]),closed=Long.parseLong(a[2]);
                if(cash!=validCash(cash)||open< -1||closed< -1||
                   open>=0&&(startAt(open)!=open||open<=closed)||
                   closed>=0&&startAt(closed)!=closed)return new Ledger(count);
                int[] position=new int[count];
            double[] positionCost=new double[count];
                for(int i=0;i<count;i++) {
                    position[i]=Integer.parseInt(a[2*i+4]);
                    positionCost[i]=Double.longBitsToDouble(Long.parseLong(a[2*i+5]));
                    if(positionCost[i]!=validCash(positionCost[i])||(position[i]>0)!=(positionCost[i]>0))return new Ledger(count);
                    if(position[i]<0||position[i]>MAX_SHARES||open<0&&position[i]!=0)return new Ledger(count);
                }
                return new Ledger(cash,open,closed,position,positionCost,"1".equals(a[3]));
            }catch(RuntimeException ex){return new Ledger(count);}
        }
    }
}
