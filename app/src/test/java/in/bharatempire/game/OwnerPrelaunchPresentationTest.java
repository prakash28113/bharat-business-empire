package in.bharatempire.game;

import static org.junit.Assert.*;
import org.junit.Test;

public class OwnerPrelaunchPresentationTest {
    @Test public void walletHeadlineUsesSpendableValueAndNeverRoundsUp() {
        assertEquals("₹30 crore", FinanceDisplay.walletHeadline(300_000_000));
        assertEquals("₹29.99 crore", FinanceDisplay.walletHeadline(299_999_999.99));
        assertEquals("₹99.99 lakh", FinanceDisplay.walletHeadline(9_999_999.99));
        assertEquals("₹99,999.99", FinanceDisplay.walletHeadline(99_999.999));
        assertEquals("₹1 lakh", FinanceDisplay.walletHeadline(100_000));
        assertEquals("₹0", FinanceDisplay.walletHeadline(0));
        assertEquals("₹0", FinanceDisplay.walletHeadline(-50));
        assertEquals("₹0", FinanceDisplay.walletHeadline(Double.NaN));
        assertEquals("₹1.99×10^16", FinanceDisplay.walletHeadline(19_999_999_999_999_996d));
        assertEquals("₹300,000,000.12",FinanceDisplay.wallet(300_000_000.129));
    }

    @Test public void allSupportedLanguagesKeepTheActualWalletAmountAndStatus() {
        for (ShellLanguage.Language language : ShellLanguage.Language.values()) {
            String label=ShellLanguage.Key.AVAILABLE_TO_USE.format(language,"₹42.15");
            assertTrue(language.name(),label.endsWith("₹42.15"));
            assertFalse(language.name(),ShellLanguage.Key.CURRENT_CITY.in(language)
                    .equals(ShellLanguage.Key.COMING_SOON.in(language)));
        }
        assertEquals("Available to use: ₹30 crore",
                ShellLanguage.Key.AVAILABLE_TO_USE.format(ShellLanguage.Language.EN,FinanceDisplay.walletHeadline(300_000_000)));
    }
    @Test public void headquartersOwnsExistingEastFountainPad() {
        assertEquals(19,CityView.PLOTS);
        assertFalse(CityView.isBusinessPlot(CityView.HQ_PLOT));
        assertTrue(CityView.onHeadquartersPad(CityView.HQ_MAP_X,CityView.HQ_MAP_Y));
        for (int p=0;p<CityView.PLOTS;p++) {
            if(p==CityView.HQ_PLOT)continue;
            assertTrue(CityView.isBusinessPlot(p));
            assertFalse(CityView.onHeadquartersPad(CityView.MAP_PLOTS[p][0],CityView.MAP_PLOTS[p][1]));
        }
    }

    @Test public void savedHqOccupantRelocatesWithoutMovingOtherBusinesses() {
        int[] positions={0,1,5,-1};
        boolean[] active={true,true,true,false};
        assertEquals(-1,CityView.assignBusinessPlots(positions,active,0));
        assertArrayEquals(new int[]{2,1,5,-1},positions);
        assertEquals(-1,CityView.assignBusinessPlots(positions,active,-1));
        assertArrayEquals(new int[]{2,1,5,-1},positions);
    }

    @Test public void firstBuildAndEveryRequestedPlotRespectTheReservation() {
        for (int requested=-1;requested<=CityView.PLOTS;requested++) {
            int[] plots=new int[CityView.LOTS];
            java.util.Arrays.fill(plots,-1);
            boolean[] active=new boolean[plots.length];
            java.util.Arrays.fill(active,true);
            assertEquals(-1,CityView.assignBusinessPlots(plots,active,requested));
            assertEquals(CityView.isBusinessPlot(requested)?requested:1,plots[0]);
            java.util.Set<Integer> occupied=new java.util.HashSet<>();
            for(int p:plots){ assertTrue(CityView.isBusinessPlot(p)); assertTrue(occupied.add(p)); }
        }
    }

    @Test public void introCoversMobileViewportWithoutStretching() {
        assertArrayEquals(new int[]{720,1280},FirstRunIntro.coverSize(720,1280,720,1280));
        assertArrayEquals(new int[]{1152,2048},FirstRunIntro.coverSize(912,2048,720,1280));
        assertArrayEquals(new int[]{567,1008},FirstRunIntro.coverSize(432,1008,720,1280));
        assertArrayEquals(new int[]{1024,1821},FirstRunIntro.coverSize(1024,1366,720,1280));
        for(int[] d:new int[][]{{320,568},{360,800},{432,936},{480,1067},{1080,2400},{1080,2520},{800,820}}){
            int[] c=FirstRunIntro.coverSize(d[0],d[1],720,1280);
            assertTrue(c[0]>=d[0]&&c[1]>=d[1]);
            assertTrue(c[0]==d[0]||c[1]==d[1]);
            assertEquals(720f/1280,c[0]/(float)c[1],.002);
        }
    }
}
