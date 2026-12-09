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
}
