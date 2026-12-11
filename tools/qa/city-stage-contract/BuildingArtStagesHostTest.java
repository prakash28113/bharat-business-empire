package in.bharatempire.game;

final class BuildingArtStagesHostTest {
    private static int checks=0;

    private static void same(int actual,int expected,String label){
        checks++;
        if(actual!=expected)throw new AssertionError(label+" expected="+expected+" actual="+actual);
    }

    public static void main(String[] args){
        final int cities=Integer.parseInt(args[0]);
        final int businesses=Integer.parseInt(args[1]);
        final int[] stages={1,3,5,7,9};
        final int[] expected={0,1,1,3,3,5,5,7,7,9,9};
        for(int level=0;level<=10;level++)
            same(BuildingArtStages.requested(level),expected[level],"nominal visual");
        for(int i:new int[]{Integer.MIN_VALUE,-1,11,Integer.MAX_VALUE}){
            same(BuildingArtStages.requested(i),0,"reject invalid committed level");
            same(BuildingArtStages.select(i,-1),0,"reject invalid with loaded assets");
            same(BuildingArtStages.legacyThreeTier(i,-1),0,"reject invalid legacy level");
        }
        for(int city=0;city<cities;city++){
            for(int business=0;business<businesses;business++){
                for(int missing=0;missing<32;missing++){
                    int ready=0;
                    for(int i=0;i<stages.length;i++)
                        if((missing&(1<<i))==0)ready|=BuildingArtStages.readyBit(stages[i]);
                    // Even-numbered or out-of-range assets may never qualify as a modern stage.
                    int noisyMask=ready|1|(1<<2)|(1<<4)|(1<<6)|(1<<8)|(1<<10)|(1<<11)|(1<<30);
                    for(int committed=0;committed<=10;committed++){
                        int fallback=0;
                        for(int a:stages)
                            if(a<=expected[committed]&&(ready&(1<<a))!=0)fallback=a;
                        same(BuildingArtStages.select(committed,noisyMask),fallback,
                                "city="+city+", business="+business+", unavailable="+missing+", level="+committed);
                        if(committed>=2&&(committed&1)==0)
                            same(BuildingArtStages.select(committed,noisyMask),
                                    BuildingArtStages.select(committed-1,noisyMask),"even stage repeats previous");
                    }
                }
            }
        }

        int onlyFuture=BuildingArtStages.readyBit(9);
        same(BuildingArtStages.select(8,onlyFuture),0,"no forward fallback");
        same(BuildingArtStages.select(0,-1),0,"licensed/under construction remains empty before first commit");
        same(BuildingArtStages.select(4,-1),3,"4->5 timed upgrade still reads committed level 4");
        same(BuildingArtStages.select(5,-1),5,"only the committed fifth level can display stage 5");
        same(BuildingArtStages.select(9,-1),9,"9->10 construction keeps stage 9");
        same(BuildingArtStages.select(10,-1),9,"career cap ten, art cap nine");
        same(BuildingArtStages.readyBit(-1),0,"unknown readiness bit");
        same(BuildingArtStages.readyBit(11),0,"unknown readiness bit");
        final int[] legacy={1,5,10};
        for(int bitSet=0;bitSet<8;bitSet++){
            int mask=0;
            for(int index=0;index<3;index++)
                if((bitSet&(1<<index))!=0)mask|=BuildingArtStages.readyBit(legacy[index]);
            for(int committed=0;committed<=10;committed++){
                int fallback=0;
                for(int a:legacy)
                    if(a<=committed&&(mask&(1<<a))!=0)fallback=a;
                same(BuildingArtStages.legacyThreeTier(committed,mask),fallback,"legacy no forward fallback");
            }
        }
        System.out.println("PASS checks="+checks+" rosterCities="+cities+" businessesEach="+businesses
                +" availabilityMasks=32 modernStages=1/3/5/7/9 gameplayLevelCap=10");
    }
}
