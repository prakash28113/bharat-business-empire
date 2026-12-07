package in.bharatempire.game;

import java.util.Locale;

/** Presentation state only; never opens a business or settles cash. */
final class BusinessStatus {
    enum State { SELLING, EMPTY, TAX_CLOSED, BUILDING, AVAILABLE, LOCKED }
    private BusinessStatus() {}
    static State of(boolean owned,boolean construction,boolean closed,double stock,boolean eligible){
        if(construction)return State.BUILDING;
        if(!owned)return eligible?State.AVAILABLE:State.LOCKED;
        if(closed)return State.TAX_CLOSED;
        return stock>0?State.SELLING:State.EMPTY;
    }
    static int priority(State state){
        return state==State.TAX_CLOSED?0:state==State.EMPTY?1:state==State.BUILDING?2:3;
    }
    static String countdown(long millis){
        if(millis<=0)return "Finishing construction";
        return remainingTime(millis)+" left";
    }
    static String remainingTime(long millis){
        if(millis<=0)return "0s";
        long seconds=1+(millis-1)/1000;
        if(seconds<60)return seconds+"s";
        if(seconds<3600)return String.format(Locale.ROOT,"%dm %02ds",seconds/60,seconds%60);
        return (seconds/3600)+"h "+((seconds%3600)/60)+"m";
    }
    static String stockTime(double seconds){
        if(seconds<=0)return "No stock";
        if(seconds<60)return "Under 1 min stock";
        return (long)Math.ceil(seconds/60)+" min stock";
    }
}
