package in.bharatempire.game;

/**
 * Construction timers and business licences (v0.9 long game).
 * A new business takes real time to build: one minute for a chai stall up to a day for an EV plant.
 * Businesses from the Restaurant up also need a licence, earned with reputation: one point per finished
 * hustle and two per tax bill paid before its due date.
 */
final class Construction {
    static final long[] SECONDS = {10, 120, 900, 1800, 3600, 7200, 14400, 21600, 28800, 43200, 64800, 86400};
    static final int[] LICENCE_REP = {0, 0, 0, 3, 8, 15, 25, 40, 60, 85, 115, 150};
    /** Device tests set these so older tests keep their instant purchases; the game never changes them. */
    static volatile double timeScale = 1;
    static volatile boolean licencesOn = true;
    private Construction() {}

    static long seconds(int business) { return SECONDS[Math.max(0, Math.min(SECONDS.length - 1, business))]; }
    static int reputation(int hustlesDone, int taxOnTime) { return Math.max(0, hustlesDone) + 2 * Math.max(0, taxOnTime); }
    static int licenceNeed(int business) { return LICENCE_REP[Math.max(0, Math.min(LICENCE_REP.length - 1, business))]; }
    /** Owning or building the business means its licence was already granted. */
    static boolean licensed(int business, int owned, int building, int reputation) { return !licencesOn || owned > 0 || building > 0 || reputation >= licenceNeed(business); }
    static boolean underConstruction(int building, long until, long now) { return building > 0 && now < until; }
    static long remainingMs(int building, long until, long now) { return building > 0 ? Math.max(0, until - now) : 0; }
    /** One watched video takes a quarter of the full build time off (at least one minute). */
    static long buildMs(int business) { return (long) (seconds(business) * 1000 * Math.max(0, timeScale)); }
    static long speedUpMs(int business) { return Math.max(60_000L, seconds(business) * 1000 / 4); }
    static long afterVideo(long until, int business, long now) { return Math.max(now, until - speedUpMs(business)); }
}
