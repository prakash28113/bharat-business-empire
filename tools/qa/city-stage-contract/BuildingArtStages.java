package in.bharatempire.game;

/** Render-only stage policy. No saves, migration, progression or Android resource lookup. */
final class BuildingArtStages {
    static final int NO_ART=0;
    static final int GAMEPLAY_CAP=10;
    static final int ODD_STAGES=(1<<1)|(1<<3)|(1<<5)|(1<<7)|(1<<9);
    private static final int LEGACY_THREE_STAGES=(1<<1)|(1<<5)|(1<<10);

    private BuildingArtStages() {}

    /**
     * Pure requested stage from the committed gameplay level.
     * Passing a construction target is incorrect: the screen owns which state has been committed.
     */
    static int requested(int committedLevel){
        return valid(committedLevel)?((committedLevel-1)|1):NO_ART;
    }

    /** Returns bit for a successfully decoded and placement-validated asset. Invalid levels never set a bit. */
    static int readyBit(int assetLevel){return valid(assetLevel)?1<<assetLevel:0;}

    /** Best ready new-pack asset at or below the requested visual level; NO_ART lets caller keep its prior view. */
    static int select(int committedLevel,int readyMask){
        int requestedLevel=requested(committedLevel);
        return requestedLevel==NO_ART?NO_ART:floor(requestedLevel,readyMask&ODD_STAGES);
    }

    /**
     * Legacy renderer adapter, only when no ready new stage can be shown.
     * Old level-10 artwork is NOT a new level-9 asset; opt-in conversion requires separate visual-fit review.
     * This adapter is for existing regional/Mumbai expansion 1/5/10 art, NOT legacy CityView unit counts.
     */
    static int legacyThreeTier(int committedLevel,int validatedLegacyMask){
        return valid(committedLevel)?floor(committedLevel,validatedLegacyMask&LEGACY_THREE_STAGES):NO_ART;
    }

    private static boolean valid(int n){return n>=1&&n<=GAMEPLAY_CAP;}

    private static int floor(int max,int allowed){
        int eligible=allowed&((1<<(max+1))-1);
        return eligible==0?NO_ART:31-Integer.numberOfLeadingZeros(eligible);
    }
}
