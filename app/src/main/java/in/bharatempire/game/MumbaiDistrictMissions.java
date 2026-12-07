package in.bharatempire.game;

/** Exact-once sample goals and construction credits. All rewards stay in the isolated QA wallet. */
final class MumbaiDistrictMissions {
    static final String[] NAMES={"Open your first business","Open three businesses","Reach level 5","Earn your first Prestige"};
    private static final long[] REWARD={5000,12000,20000,50000};
    private static final int[] SKIPS={1,1,2,3};
    int claimed,credits;
    long rewards,lastAdDay=-1;
    boolean ready(MumbaiDistrict d,int goal){
        if(goal<0||goal>=NAMES.length||(claimed&(1<<goal))!=0)return false;
        int opened=0,max=0;
        for(MumbaiDistrict.Shop s:d.shops){if(s.level>0)opened++;max=Math.max(max,s.level);}
        return goal==0?opened>=1:goal==1?opened>=3:goal==2?max>=5:max>=10;
    }
    boolean claim(MumbaiDistrict d,int goal){
        if(!ready(d,goal)||credits+SKIPS[goal]>1000||rewards>MumbaiDistrict.LIMIT-REWARD[goal])return false;
        claimed|=1<<goal;credits+=SKIPS[goal];rewards+=REWARD[goal];return true;
    }
    boolean optionalTestReward(long day){
        if(day<0||day<=lastAdDay||credits>=1000)return false;
        lastAdDay=day;credits++;return true;
    }
    boolean useCredit(MumbaiDistrict d,int i,long now){
        if(i<0||i>=MumbaiDistrict.SIZE||credits<=0||!d.completeQaTimer(i,now))return false;
        credits--;return true;
    }
    String encode(){return "missions|"+claimed+'|'+credits+'|'+rewards+'|'+lastAdDay;}
    void decode(String s){
        String[] p=s.split("\\|",-1);
        if(p.length!=5||!"missions".equals(p[0]))throw new IllegalArgumentException();
        claimed=(int)MumbaiDistrict.number(p[1],15);credits=(int)MumbaiDistrict.number(p[2],1000);
        rewards=MumbaiDistrict.number(p[3],MumbaiDistrict.LIMIT);
        lastAdDay=Long.parseLong(p[4]);if(lastAdDay< -1)throw new IllegalArgumentException();
    }
}
