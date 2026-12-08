package in.bharatempire.game;

/** Only an existing, matching save day can seed a legacy streak. */
final class DailyLoginClaim {
    private DailyLoginClaim(){}
    static int legacyStreak(int savedDay,long preferenceDay,int preferenceStreak){
        return savedDay>=0&&savedDay==preferenceDay&&preferenceStreak>=1&&preferenceStreak<=7?preferenceStreak:0;
    }
    static int streakFor(int today,int savedDay,int previousStreak){
        if(savedDay<0||previousStreak<1||previousStreak>7)return 1;
        if(savedDay==today)return previousStreak;
        return savedDay==today-1?previousStreak%7+1:1;
    }
}
