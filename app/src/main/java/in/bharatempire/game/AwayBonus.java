package in.bharatempire.game;

/** Hands a rewarded callback one immutable offer, even if a new return settles while it plays. */
final class AwayBonus {
    static final class Claim {
        final double amount;
        private final long offer;
        private Claim(double amount,long offer){this.amount=amount;this.offer=offer;}
    }

    private long offer;
    private double amount;
    private Claim pending;

    void present(double amount){
        this.amount=Double.isFinite(amount)&&amount>=1?amount:0;
        offer++;
    }
    double unclaimed(){return amount;}
    boolean available(){return unclaimed()>=1&&pending==null;}
    boolean isCurrent(Claim claim){return claim!=null&&claim.offer==offer;}
    Claim begin(){
        if(!available())return null;
        pending=new Claim(amount,offer);
        return pending;
    }
    boolean cancel(Claim claim){
        if(claim==null||pending!=claim)return false;
        pending=null;
        return true;
    }
    double grant(Claim claim){
        if(!cancel(claim))return 0;
        if(isCurrent(claim))amount=0;
        return claim.amount;
    }
    void clear(){present(0);pending=null;}
}
