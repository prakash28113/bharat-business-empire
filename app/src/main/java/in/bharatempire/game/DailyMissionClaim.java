package in.bharatempire.game;

/** Claim eligibility for the three existing UTC daily missions; pure and save-neutral. */
final class DailyMissionClaim {
    private DailyMissionClaim() {}

    static int nextMask(int index,int shownDay,int today,int savedDay,int savedMask,boolean met){
        if(index<0||index>=3||!met||shownDay!=today||savedDay>today)return -1;
        int mask=savedDay==today?savedMask&7:0;
        int bit=1<<index;
        return (mask&bit)==0?mask|bit:-1;
    }
}
