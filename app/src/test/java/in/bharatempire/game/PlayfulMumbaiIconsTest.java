package in.bharatempire.game;

import org.junit.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class PlayfulMumbaiIconsTest {
    @Test public void everyPlayProductHasItsOwnIllustration(){
        Set<Integer> art=new HashSet<>();
        for(String id:Shop.IDS){
            int resource=PlayfulMumbaiIcons.product(id);
            assertNotEquals(id,0,resource);
            assertTrue(id,art.add(resource));
        }
        assertEquals(9,art.size());
        assertEquals(R.drawable.ic_starter,PlayfulMumbaiIcons.product(Shop.STARTER));
        assertEquals(R.drawable.ic_pass,PlayfulMumbaiIcons.product(Shop.PASS));
        assertEquals(R.drawable.ic_festival,PlayfulMumbaiIcons.product(Shop.FESTIVAL));
        assertEquals(0,PlayfulMumbaiIcons.product("unknown"));
    }
    @Test public void gameplayAndMenuRolesNeverFallBackToFlatArt(){
        String[] roles={"home","business","empire","menu","hustles","briefcase","mission","shop","store","bank",
          "chart","trend","tax","license","doc","gem","crypto","lock","gear","gift","pin","bolt","users","crane","clock",
          "trophy","star","coin","wallet","chip","factory","truck","car","pill","fork","sun","ic_gift","ic_skips","ic_luxury"};
        for(String role:roles)assertNotEquals(role,0,PlayfulMumbaiIcons.resource(role));
        assertNotEquals(PlayfulMumbaiIcons.resource("tax"),PlayfulMumbaiIcons.resource("license"));
        assertNotEquals(PlayfulMumbaiIcons.resource("chart"),PlayfulMumbaiIcons.resource("crypto"));
        for(String role:new String[]{"arrowup","arrowdown","back","check","chevron","map_expand","map_collapse","play","search"})
            assertEquals(role,0,PlayfulMumbaiIcons.resource(role));
    }
}
