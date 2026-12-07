package in.bharatempire.game;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiCatalogueTest {
    @Test public void agreesWithPlanAndCannotBeChangedThroughTheReturnedList(){
        String[] titles={"Vada Pav Stall","Pav Bhaji Shop","Fish Market","Laundry Service","Tailoring Shop",
            "Street Fashion Outlet","Jewellery Shop","Seafood Restaurant","Travel Agency","Event Management Company",
            "Advertising Agency","Film Production Studio","Diamond Processing Centre","Shipping Company",
            "Insurance Company","Stock Brokerage Firm","Container Port"};
        MumbaiCatalogue.Entry[] list=MumbaiCatalogue.entries();
        assertEquals(titles.length,list.length);
        Set<String> ids=new HashSet<>();
        for(int i=0;i<list.length;i++){
            assertEquals(titles[i],list[i].title);
            assertTrue(list[i].id.matches("mumbai:[a-z-]+"));
            assertTrue(ids.add(list[i].id));
        }
        list[0]=null;
        assertEquals("mumbai:vada-pav-stall",MumbaiCatalogue.entries()[0].id);
        assertEquals(12,GameContent.BUSINESS_NAMES.length);
        assertEquals("Chai Stall",GameContent.BUSINESS_NAMES[0]);
        assertEquals("Kirana Shop",GameContent.BUSINESS_NAMES[1]);
    }
    @Test public void milestonePreviewAgreesWithAllTenLevels(){
        for(int i=1;i<=10;i++){
            assertEquals(i<5?1:i<10?5:10,MumbaiCatalogue.artLevel(i));
            assertEquals(i==4||i==9,MumbaiCatalogue.timedUpgrade(i));
            assertEquals(i==10,MumbaiCatalogue.prestigeBadge(i));
        }
        assertFalse(MumbaiCatalogue.timedUpgrade(0));
        assertFalse(MumbaiCatalogue.prestigeBadge(11));
    }
}
