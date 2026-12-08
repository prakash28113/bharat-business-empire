package in.bharatempire.game;
import static org.junit.Assert.*;
import org.junit.Test;
public class MilestoneClaimTest {
    @Test public void allGoalsAndPayoutsStayTheSame(){
        double[] amounts={200,1500,3000,10000,100000},goals={1,5,25,1,10000000};
        for(int i=0;i<amounts.length;i++){
            assertEquals(amounts[i],MilestoneClaim.reward(i),0);
            assertEquals(goals[i],MilestoneClaim.goal(i),0);
            assertEquals(-1,MilestoneClaim.nextMask(i,0,goals[i]-.01));
            assertEquals(1<<i,MilestoneClaim.nextMask(i,0,goals[i]));
        }
        assertEquals(75,MilestoneClaim.XP);
    }
    @Test public void claimsAreOneTimeAndOtherBitsRemain(){
        assertEquals(21,MilestoneClaim.nextMask(0,20,1));
        assertEquals(13,MilestoneClaim.nextMask(3,5,1));
        assertEquals(-1,MilestoneClaim.nextMask(4,21,10000000));
        assertEquals(-1,MilestoneClaim.nextMask(2,0,Double.NaN));
        assertEquals(-1,MilestoneClaim.nextMask(5,0,10000000));
    }
}
