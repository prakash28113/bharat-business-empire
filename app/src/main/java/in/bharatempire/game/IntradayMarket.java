package in.bharatempire.game;

/** Separate earned-only game cash and positions. No broker, payment or external prices. */
final class IntradayMarket {
    static final long MINUTE=60_000L, DAY=1440*MINUTE, OFFSET_IST=330*MINUTE, DURATION=15*MINUTE;
    static final long[] START={660*MINUTE,840*MINUTE,1140*MINUTE};
    static final int MAX_SHARES=1000000;
    static final double MAX_CASH=1e15, MAX_SIMULATED_UNITS=MAX_CASH/.01;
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
    static final long REMINDER_LEAD=5*MINUTE;
    static long reminderSlot(long now,long dismissedSlot) {
        long next=nextAt(now);
        return now>=next-REMINDER_LEAD&&now<next&&next!=dismissedSlot?next:-1;
    }
    // Honor the old 20s reference quotes (including the closing price) and
    // insert real tradable price moves at the three intervening 5s ticks.
    static final long QUOTE_TICK=5_000L;
    static final long REFERENCE_TICK=20_000L;
    static int moveBasisPoints(int stock,long start,long time) {
        long tick=Math.max(0,Math.min(DURATION,(time-start)))/QUOTE_TICK;
        long reference=tick/4;
        if(tick%4==0)return referenceMove(stock,start,reference);
        long seed=mix((start/QUOTE_TICK)*0x9E3779B97F4A7C15L
            ^ (stock+1)*0xD1B54A32D192ED03L ^ tick*0x94D049BB133111EBL);
        int amplitude=120+Math.floorMod(seed>>>15,281);
        return Math.max(-1400,Math.min(1400,referenceMove(stock,start,reference)+(seed%2==0?amplitude:-amplitude)));
    }
    private static long mix(long bits) {
        bits=(bits^(bits>>>30))*0xBF58476D1CE4E5B9L;
        bits=(bits^(bits>>>27))*0x94D049BB133111EBL;
        return bits^(bits>>>31);
    }
    private static int referenceMove(int stock,long start,long tick) {
        if(tick==0)return 0;
        long bits=mix((start/REFERENCE_TICK)*0x9E3779B97F4A7C15L
            ^ (stock+1)*0xD1B54A32D192ED03L ^ tick*0x94D049BB133111EBL);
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

    static final int PRACTICE_FUNDING_VERSION=2;
    static long practiceTime(long wall, long startedWall, long slot) {
        return startedWall>0&&slot>=0 ? slot+Math.min(DURATION,Math.max(0,wall-startedWall)):wall;
    }
    static double validCash(double cash) { return Double.isFinite(cash)&&cash>0?Math.min(cash,MAX_CASH):0.0; }

    static Ledger alphaLedger(int stocks,double bankCash,boolean uncertainLegacyFunds) {
        return new Ledger(stocks).earn(uncertainLegacyFunds?0:bankCash);
    }

    static final class Ledger {
        final double available;
        final long openSession;
        final long lastClosed;
        final double[] held;
        final double[] basis;
        final boolean funding;
        Ledger(int stocks) { this(0,-1,-1,new double[stocks],new double[stocks],false); }
        Ledger(double balance,long open,long closed,double[] quantities,double[] cost,boolean fund) {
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
            double[] positions=held.clone();
            if(positions[stock]<0||(buy?qty>MAX_SHARES-positions[stock]:qty>positions[stock]))return this;
            double quoted=quotes.quote(stock,now), total=quoted*qty;
            if(!Double.isFinite(total)||total<=0||buy&&total>available)return this;
            double[] nextBasis=basis.clone();
            nextBasis[stock]=buy?Math.min(MAX_CASH,basis[stock]+total)
                :qty==held[stock]?0:basis[stock]*(held[stock]-qty)/held[stock];
            positions[stock]+=buy?qty:-qty;
            return new Ledger(available+(buy?-total:total),startAt(now),lastClosed,positions,nextBasis,funding);
        }
        /** QA simulation uses the actual Bank balance; the application alone enables this path in debug. */
        Order orderFromBank(double bankCash,int stock,double amount,boolean buy,long now,double quote) {
            Ledger bank=new Ledger(bankCash,openSession,lastClosed,held,basis,false);
            return bank.order(stock,amount,buy,now,quote);
        }
        /** Exact stake in game currency. Opposite order closes up to that much original stake. */
        Order order(int stock,double amount,boolean buy,long now,double quote) {
            if(stock<0||stock>=held.length||!canTrade(now)||amount!=validCash(amount)
                ||amount<.01||!Double.isFinite(quote)||quote<=0)return null;
            double current=held[stock], cost=basis[stock];
            boolean closing=buy?current<0:current>0;
            double[] units=held.clone(), basisAfter=basis.clone();
            double delta,pnl=0;
            if(closing){
                if(amount>cost+1e-8)return null;
                double take=Math.min(amount,cost);
                double fraction=take/cost;
                double part=current*fraction;
                double returned=payout(part,take,quote);
                if(!Double.isFinite(returned))return null;
                pnl=returned-take;delta=returned;
                units[stock]=fraction>=1?0:current-part;
                basisAfter[stock]=fraction>=1?0:cost-take;
            }else{
                if(amount>available||cost+amount>MAX_CASH)return null;
                double qty=amount/quote*(buy?1:-1);
                if(Math.abs(current+qty)>MAX_SIMULATED_UNITS)return null;
                delta=-amount;units[stock]+=qty;basisAfter[stock]+=amount;
            }
            Ledger updated=new Ledger(available+delta,startAt(now),lastClosed,units,basisAfter,funding);
            return new Order(updated,delta,pnl,closing,buy?current<0:current<=0,amount);
        }
        Ledger settle(long now,Quotes quotes) {
            if(openSession<0||now<openSession+DURATION) return this;
            double total=0;
            for(int i=0;i<held.length;i++)if(held[i]!=0) {
                double quote=quotes.quote(i,openSession+DURATION);
                double proceeds=payout(held[i],basis[i],quote);
                if(!Double.isFinite(proceeds))return this;
                total+=proceeds;
            }
            return new Ledger(available+total,-1,openSession,new double[held.length],new double[held.length],funding);
        }
        String encode() {
            StringBuilder b=new StringBuilder().append(Double.doubleToLongBits(available))
                .append(':').append(openSession).append(':').append(lastClosed).append(':').append(funding?1:0);
            for(int i=0;i<held.length;i++)b.append(':').append(held[i]).append(':').append(Double.doubleToLongBits(basis[i]));
            return b.toString();
        }
        static Ledger decode(String raw,int count) {
            if(raw==null||raw.length()>102+count*46)return new Ledger(count);
            try {
                String[] a=raw.split(":",-1);
                if(a.length!=2*count+4||!a[3].matches("[01]"))return new Ledger(count);
                double cash=Double.longBitsToDouble(Long.parseLong(a[0]));
                long open=Long.parseLong(a[1]),closed=Long.parseLong(a[2]);
                if(cash!=validCash(cash)||open< -1||closed< -1||
                   open>=0&&(startAt(open)!=open||open<=closed)||
                   closed>=0&&startAt(closed)!=closed)return new Ledger(count);
                double[] position=new double[count];
            double[] positionCost=new double[count];
                for(int i=0;i<count;i++) {
                    position[i]=Double.parseDouble(a[2*i+4]);
                    positionCost[i]=Double.longBitsToDouble(Long.parseLong(a[2*i+5]));
                    if(positionCost[i]!=validCash(positionCost[i])||(position[i]!=0)!=(positionCost[i]>0))return new Ledger(count);
                    if(!Double.isFinite(position[i])||Math.abs(position[i])>MAX_SIMULATED_UNITS||open<0&&position[i]!=0)return new Ledger(count);
                }
                return new Ledger(cash,open,closed,position,positionCost,"1".equals(a[3]));
            }catch(RuntimeException ex){return new Ledger(count);}
        }
    }
    static final class Order {
        final Ledger ledger;
        final double cashDelta, pnl, stake;
        final boolean closed, shortSide;
        Order(Ledger l,double d,double p,boolean c,boolean shortSide,double stake){
            ledger=l;cashDelta=d;pnl=p;closed=c;this.shortSide=shortSide;this.stake=stake;
        }
    }
    static double payout(double signedUnits,double stake,double quote) {
        if(!Double.isFinite(quote)||quote<=0)return Double.NaN;
        double result=signedUnits<0?Math.max(0,2*stake+signedUnits*quote):signedUnits*quote;
        return Math.round(Math.min(MAX_CASH,result)*100.0)/100.0;
    }
}
