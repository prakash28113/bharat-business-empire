package in.bharatempire.game;
public final class IntradayReminderChecks {
    static int checks;
    static void ok(boolean x){checks++;if(!x)throw new AssertionError(checks);}
    public static void main(String... args){
        long slot=IntradayMarket.nextAt(1797065730000L);
        for(int i=0;i<6;i++){
            long opening=slot, from=opening-5*60_000L;
            ok(IntradayMarket.reminderSlot(from-1,-1)==-1);
            ok(IntradayMarket.reminderSlot(from,-1)==opening);
            ok(IntradayMarket.reminderSlot(opening-1,-1)==opening);
            ok(IntradayMarket.reminderSlot(opening,-1)==-1);
            ok(IntradayMarket.reminderSlot(opening+1,-1)==-1);
            ok(IntradayMarket.reminderSlot(from,opening)==-1);
            ok(IntradayMarket.reminderSlot(from,opening-IntradayMarket.DAY)==opening);
            ok(IntradayMarket.startAt(from)<0&&IntradayMarket.startAt(opening)==opening);
            slot=IntradayMarket.nextAt(opening);
        }
        System.out.println(checks+" IST reminder window, dismissal, session and daily rollover checks passed.");
    }
}
