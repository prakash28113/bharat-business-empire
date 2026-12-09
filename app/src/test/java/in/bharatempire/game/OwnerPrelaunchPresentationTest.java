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
    @Test public void headquartersAnchorIsNotAnyOfTheBuildablePlotFootprints() {
        for (float[] polygon : CityView.PAD_QUADS) {
            boolean positive=false, negative=false;
            for (int i=0;i<4;i++) {
                int a=2*i,b=2*((i+1)%4);
                float cross=(polygon[b]-polygon[a])*(CityView.HQ_MAP_Y-polygon[a+1])
                        -(polygon[b+1]-polygon[a+1])*(CityView.HQ_MAP_X-polygon[a]);
                positive |= cross>0; negative |= cross<0;
            }
            assertTrue("The HQ must not occupy a shop pad",positive && negative);
        }
    }
}
