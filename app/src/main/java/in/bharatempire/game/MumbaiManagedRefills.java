package in.bharatempire.game;

/** Pure salaried-refill plan in paise for one eligible Mumbai shop and a known selling interval. */
final class MumbaiManagedRefills {
    static final long DAY_MS=86_400_000L;
    private MumbaiManagedRefills(){}
    static final class Plan {
        final long sellingMs,remainingStock,paidUntil,salary,refills;
        Plan(long sellingMs,long remainingStock,long paidUntil,long salary,long refills){
            this.sellingMs=sellingMs;this.remainingStock=remainingStock;this.paidUntil=paidUntil;
            this.salary=salary;this.refills=refills;
        }
        long expenses(){return salary+refills;}
    }
    /** Equivalent to the legacy daily rule: ceil(20% of one refill), minimum INR 10. */
    static long dailySalary(long refillPaise){
        if(refillPaise<=0||refillPaise>90_000_000_000_000L)throw new IllegalArgumentException("Invalid refill price");
        return 100L*Math.max(10L,(refillPaise+499L)/500L);
    }
    /**
     * Stock is measured in paid-for milliseconds. The wallet passed here is the
     * available balance, excluding sales not yet recorded. Eligibility (open,
     * licensed, not suspended, and active city) is checked by the caller.
     */
    static Plan plan(long from,long duration,long stock,long fullStock,long wallet,
                     long refillPrice,boolean hired,long paidUntil){
        if(from<0||from>Long.MAX_VALUE-DAY_MS-MumbaiDistrict.WINDOW||duration<0||duration>MumbaiDistrict.WINDOW
                ||fullStock!=MumbaiDistrict.STOCK||stock<0||stock>fullStock||wallet<0||paidUntil<0
                ||refillPrice<=0||refillPrice>MumbaiDistrict.LIMIT)
            throw new IllegalArgumentException("Invalid Mumbai refill interval");
        long worked=0,salaryPaid=0,stockPaid=0;
        long salary=dailySalary(refillPrice);
        while(worked<duration){
            long now=from+worked;
            boolean onShift=hired&&paidUntil>now&&paidUntil<=now+DAY_MS;
            if(!onShift&&hired&&paidUntil<=now&&wallet>=salary&&(stock>0||wallet-salary>=refillPrice)){
                wallet-=salary;salaryPaid+=salary;paidUntil=now+DAY_MS;onShift=true;
            }
            if(stock==0){
                if(!onShift||wallet<refillPrice)break;
                wallet-=refillPrice;stockPaid+=refillPrice;stock=fullStock;
            }
            long sell=Math.min(stock,duration-worked);
            if(onShift)sell=Math.min(sell,paidUntil-now);
            if(sell<=0)break;
            worked+=sell;stock-=sell;
        }
        return new Plan(worked,stock,paidUntil,salaryPaid,stockPaid);
    }
}
