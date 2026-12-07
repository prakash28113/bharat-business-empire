package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;
import static in.bharatempire.game.CityTravelState.City.*;

public final class VirtualMumbaiClockTest {
    static final long T=1_800_000_000_000L;
    static final class Disk implements CityTravelState.Store {
        String payload;
        Disk(String payload){this.payload=payload;}
        public String read(){return payload;}
        public boolean replaceIfUnchanged(String expected,String value){
            if(!java.util.Objects.equals(expected,payload))return false;
            payload=value;
            return true;
        }
    }
    @Test public void elapsedTimesAreIsolatedAndCompatible(){
        CityTravelState base=CityTravelState.start(T).withActiveAccount(1_000_000,0,0,17,17,0);
        Disk disk=new Disk(base.encode());
        long depart=T+100;
        long arrival=T+12_000;
        assertEquals(depart,base.virtualWall(MUMBAI,depart));
        CityTravelState.Action left=CityTravelState.travel(disk,HYDERABAD,depart);
        assertEquals(CityTravelState.Result.APPLIED,left.result);
        CityTravelState afterRestart=CityTravelState.decode(disk.read());
        assertEquals(depart,afterRestart.virtualWall(MUMBAI,arrival));
        assertEquals(T+11_900,afterRestart.virtualWall(HYDERABAD,arrival));
        CityTravelState.Action back=CityTravelState.travel(disk,MUMBAI,arrival);
        assertEquals(CityTravelState.Result.APPLIED,back.result);
        assertEquals(depart,back.state.virtualWall(MUMBAI,arrival));
        assertEquals(depart+950,back.state.virtualWall(MUMBAI,arrival+950));
        assertEquals(T+11_900,back.state.virtualWall(HYDERABAD,arrival+950));
        assertEquals(depart,back.state.virtualWall(MUMBAI,arrival-10));
    }

    @Test public void impossibleAccumulatedTimeFailsClosed(){
        String normal=CityTravelState.start(30).withActiveAccount(1,0,0,17,17,0).encode();
        String malformed=normal.replace("HYDERABAD|0|0|0|0|0|0|0|0","HYDERABAD|0|0|0|0|0|0|31|0");
        CityTravelState saved=CityTravelState.decode(malformed);
        assertNotNull(saved);
        assertEquals(-1,saved.virtualWall(MUMBAI,30));
    }
}
