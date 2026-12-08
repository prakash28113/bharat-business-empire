package in.bharatempire.game;

/** Pure salaried-refill plan in paise for one eligible Mumbai shop and a known selling interval. */
final class MumbaiManagedRefills {
    private MumbaiManagedRefills(){}
    static final class Plan {
        final long sellingMs,remainingStock,refills;
        Plan(long sold,long remaining,long refills){
            sellingMs=sold;remainingStock=remaining;this.refills=refills;
        }
    }
    /** Spends only the opening budget, never uncommitted sales or salary. */
    static Plan plan(long duration,long stock,long fullStock,long wallet,long refillPrice,boolean hired){
        if(duration<0||duration>MumbaiDistrict.WINDOW||fullStock!=MumbaiDistrict.STOCK||stock<0
                ||stock>fullStock||wallet<0||refillPrice<=0||refillPrice>MumbaiDistrict.LIMIT)
            throw new IllegalArgumentException("Invalid Mumbai refill interval");
        long worked=0, spent=0;
        while(worked<duration){
            if(stock==0){
                if(!hired||wallet<refillPrice)break;
                wallet-=refillPrice; spent+=refillPrice; stock=fullStock;
            }
            long sell=Math.min(stock,duration-worked);
            stock-=sell;worked+=sell;
        }
        return new Plan(worked,stock,spent);
    }
}
