package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;

/** Supply-preview rescue order. It never pays cash, XP, reputation, skips or a seed bonus. */
final class ChaiRecovery {
    static final String DUE_KEY="chaiRescueDue";
    static final long DURATION_MS=30_000L;
    static final double STOCK_CREDITS=120; // Two minutes for one stall, not multiplied by units.
    enum State { HIDDEN, AVAILABLE, IN_PROGRESS, READY }
    interface Writer { boolean save(Map<String,Object> snapshot); }
    private ChaiRecovery(){}

    static State state(boolean eligible,double cash,double stock,boolean taxes,boolean activeHustle,long due,long now){
        if(!eligible||taxes||activeHustle||!Economy.finite(cash)||cash<0||cash>=Hustle.MIN_START_COST||stock!=0)
            return State.HIDDEN;
        if(due==0)return State.AVAILABLE;
        return now>=due?State.READY:State.IN_PROGRESS;
    }
    static long newDeadline(long now){
        return Math.max(1L,Math.min(Long.MAX_VALUE-DURATION_MS,now))+DURATION_MS;
    }
    static long normalizedDeadline(long due,long now){
        return due<=0?0:Math.min(due,newDeadline(now));
    }
    /** Stage an independent snapshot; caller changes memory only after a successful write. */
    static boolean persist(Map<String,Object> before,State action,long now,Writer writer){
        if(action!=State.AVAILABLE&&action!=State.READY)return false;
        Map<String,Object> next=new HashMap<>(before);
        if(action==State.AVAILABLE)next.put(DUE_KEY,newDeadline(now));
        else{
            next.remove(DUE_KEY);
            next.put("suInit0",1);
            next.put("su0",Double.doubleToRawLongBits(STOCK_CREDITS));
        }
        return writer.save(next);
    }
}
