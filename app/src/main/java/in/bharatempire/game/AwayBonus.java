package in.bharatempire.game;

import java.util.Map;
import java.util.function.Predicate;

/** Ties an optional ad callback to an immutable offer and credits it only after a durable save. */
final class AwayBonus {
    static final class Claim {
        final double amount;
        private final long offer;
        private Claim(double amount,long offer){this.amount=amount;this.offer=offer;}
    }

    private long offer;
    private double amount;
    private Claim pending;
    private boolean earned;

    void present(double amount){
        this.amount=Double.isFinite(amount)&&amount>=1?amount:0;
        offer++;
    }
    double unclaimed(){return amount;}
    boolean available(){return amount>=1&&pending==null;}
    boolean isCurrent(Claim claim){return claim!=null&&claim.offer==offer;}
    Claim begin(){
        if(!available())return null;
        pending=new Claim(amount,offer);
        return pending;
    }
    boolean cancel(Claim claim){
        if(claim==null||pending!=claim||earned)return false;
        pending=null;
        return true;
    }
    boolean earn(Claim claim){
        if(claim==null||pending!=claim||earned)return false;
        earned=true;
        return true;
    }
    Claim earnedClaim(){return earned?pending:null;}

    /** Updated balances are save-owned. If the write fails, the same earned claim can retry. */
    boolean persist(Claim claim,Map<String,Object> snapshot,double cash,double runEarned,
                    Predicate<Map<String,Object>> writer){
        if(claim==null||earnedClaim()!=claim)return false;
        Map<String,Object> next=new java.util.HashMap<>(snapshot);
        next.put("cash",Double.doubleToRawLongBits(cash));
        next.put("runEarned",Double.doubleToRawLongBits(runEarned));
        if(!writer.test(next))return false;
        if(isCurrent(claim))amount=0;
        pending=null;
        earned=false;
        return true;
    }
    void clear(){present(0);pending=null;earned=false;}
}
