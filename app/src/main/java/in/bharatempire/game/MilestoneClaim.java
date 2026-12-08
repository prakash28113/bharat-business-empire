package in.bharatempire.game;

/** Existing five one-time milestones. Prices and eligibility are unchanged. */
final class MilestoneClaim {
    static final int COUNT=5, XP=75, ALL=(1<<COUNT)-1;
    private static final double[] GOALS={1,5,25,1,10_000_000};
    private static final double[] REWARDS={200,1500,3000,10_000,100_000};
    private MilestoneClaim(){}
    static double goal(int index){return GOALS[index];}
    static double reward(int index){return REWARDS[index];}
    static int nextMask(int index,int current,double achieved){
        if(index<0||index>=COUNT||!Double.isFinite(achieved)||achieved<goal(index))return -1;
        int currentBits=current&ALL,bit=1<<index;
        return (currentBits&bit)==0?currentBits|bit:-1;
    }
}
