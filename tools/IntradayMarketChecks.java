package in.bharatempire.game;
class IntradayMarketChecks {
    static int n;
    static void ok(boolean yes){n++;if(!yes)throw new AssertionError(n);}
    public static void main(String[] args) {
        long day=20100*IntradayMarket.DAY-IntradayMarket.OFFSET_IST;
        long[] starts={660,840,1140};
        for(int d=0;d<9;d++)for(long min:starts) {
            long ts=day+d*IntradayMarket.DAY+min*60000;
            ok(IntradayMarket.startAt(ts-1)==-1);
            ok(IntradayMarket.startAt(ts)==ts);
            ok(IntradayMarket.startAt(ts+899999)==ts);
            ok(IntradayMarket.startAt(ts+900000)==-1);
            ok(IntradayMarket.nextAt(ts-1)==ts);
        }
        long s=day+660*60000;
        IntradayMarket.Quotes losing=(i,t)->t>=s+900000?35:100;
        var initial=new IntradayMarket.Ledger(2);
        ok(initial.trade(0,1,true,s,losing)==initial);
        var earned=initial.funding(true).earn(1000);
        ok(earned.trade(0,1,true,s-1,losing)==earned);
        ok(earned.trade(0,1,true,s+900000,losing)==earned);
        ok(earned.trade(0,11,true,s,losing)==earned);
        ok(earned.trade(0,1,false,s,losing)==earned);
        var bought=earned.trade(0,2,true,s,losing);
        ok(bought.available==800&&bought.held[0]==2&&bought.basis[0]==200);
        var sold=bought.trade(0,1,false,s+1000,losing);
        ok(sold.available==900&&sold.held[0]==1&&sold.basis[0]==100);
        ok(sold.trade(0,2,false,s+1000,losing)==sold);
        ok(sold.settle(s+899999,losing)==sold);
        var loaded=IntradayMarket.Ledger.decode(sold.encode(),2);
        ok(sold.encode().equals(loaded.encode()));
        var settled=loaded.settle(s+100*IntradayMarket.DAY,losing);
        ok(settled.available==935&&settled.held[0]==0&&settled.basis[0]==0);
        ok(settled.settle(s+101*IntradayMarket.DAY,losing)==settled);
        ok(settled.trade(0,1,true,s+1000,losing)==settled);
        ok(settled.trade(1,1,true,day+840*60000,losing).held[1]==1);
        ok(settled.sweep().available==0);
        ok(new IntradayMarket.Ledger(2).earn(-1).available==0);
        ok(IntradayMarket.Ledger.decode("bad",2).available==0);
        ok(IntradayMarket.Ledger.decode(settled.encode().replaceFirst("^[^:]+","9221120237041090560"),2).available==0);
        long actual=IntradayMarket.nextAt(1797064321000L);
        Market24 market=new Market24(GameContent.STOCK_BASE);
        var round=new IntradayMarket.Ledger(GameContent.STOCK_BASE.length).earn(100000);
        for(int i=0;i<GameContent.STOCK_BASE.length;i++)round=round.trade(i,1,true,actual,market::livePrice);
        long expiry=actual+IntradayMarket.DURATION;
        double expected=round.available;
        for(int i=0;i<GameContent.STOCK_BASE.length;i++){ok(round.held[i]==1);expected+=market.livePrice(i,expiry);}
        var reconstructed=new Market24(GameContent.STOCK_BASE);
        var closed=round.settle(expiry+IntradayMarket.DAY,reconstructed::livePrice);
        ok(Math.abs(closed.available-expected)<.0001);
        IntradayMarket.Quotes flat=(i,t)->100;
        ok(new IntradayMarket.Ledger(1).limit(1000).available==0);
        ok(new IntradayMarket.Ledger(1).earn(80).limit(20).limit(1000).available==20);
        var blended=earned.trade(0,1,true,s,(i,t)->90).trade(0,1,true,s+20000,(i,t)->110);
        ok(blended.basis[0]==200);
        var reduced=blended.trade(0,1,false,s+40000,(i,t)->75);
        ok(reduced.available==875&&reduced.basis[0]==100);
        ok(IntradayMarket.Ledger.decode(reduced.encode(),2).basis[0]==100);
        int jumps=0,worstDown=0,bestUp=0;
        for(int i=0;i<64;i++) {
            double previous=100;
            long start=day+840*60000;
            for(int step=0;step<=45;step++) {
                long t=start+20_000L*step;
                int move=IntradayMarket.moveBasisPoints(i,start,t);
                double quote=IntradayMarket.sessionQuote(i,start,t,flat);
                ok(move>=-1200&&move<=1200);
                ok(quote>=88&&quote<=112);
                ok(quote==IntradayMarket.sessionQuote(i,start,t,flat));
                if(step>0&&Math.abs(quote-previous)>=8)jumps++;
                worstDown=Math.min(worstDown,move);bestUp=Math.max(bestUp,move);
                previous=quote;
            }
        }
        ok(worstDown<=-1000&&bestUp>=1000&&jumps>=100);
        var open=new IntradayMarket.Ledger(1).earn(1000).trade(0,1,true,s,(i,t)->IntradayMarket.sessionQuote(i,s,t,flat));
        var later=open.settle(s+IntradayMarket.DAY,(i,t)->IntradayMarket.sessionQuote(i,s,t,flat));
        ok(later.available==900+IntradayMarket.sessionQuote(0,s,s+IntradayMarket.DURATION,flat));
        System.out.println("Intraday shocks: "+jumps+" tick moves at least 8 units on opening quote 100.");
        System.out.println("Intraday core: "+n+" assertions passed");
    }
}
