package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class ShellLanguageTest {
    @Test public void unsupportedPreferenceFallsBackToExistingEnglish() {
        assertEquals(ShellLanguage.Language.EN,ShellLanguage.Language.parse(null));
        assertEquals(ShellLanguage.Language.EN,ShellLanguage.Language.parse("de"));
        assertEquals("My Empire",ShellLanguage.Key.MY_EMPIRE.in(null));
        for(ShellLanguage.Language language:ShellLanguage.Language.values())
            assertSame(language,ShellLanguage.Language.parse(language.id));
    }
    @Test public void eachBackupDateFormatKeepsTheReviewedDate(){
        for(ShellLanguage.Language language:ShellLanguage.Language.values()){
            String reviewed="2026-12-07";
            String shown=String.format(java.util.Locale.ROOT,ShellLanguage.Key.BACKUP_DATE.in(language),reviewed);
            assertTrue(shown.contains(reviewed));
            assertTrue(ShellLanguage.Key.BACKUP_DELETE_DETAILS.in(language).contains("Android"));
        }
    }
    @Test public void localizedRestoreSummariesPreserveAllThreeStateFields(){
        for(ShellLanguage.Language language:ShellLanguage.Language.values()){
            String value=String.format(java.util.Locale.ROOT,ShellLanguage.Key.CLOUD_SUMMARY.in(language),17,6,"2026-12-07");
            assertTrue(value.contains("17"));assertTrue(value.contains("6"));assertTrue(value.contains("2026-12-07"));
            assertTrue(String.format(java.util.Locale.ROOT,ShellLanguage.Key.CLOUD_BRANCH.in(language),2).contains("2"));
        }
    }
    @Test public void allKeysHaveRealValuesIncludingTeluguAndHindiGlyphs() {
        for(ShellLanguage.Key key:ShellLanguage.Key.values()) {
            for(ShellLanguage.Language language:ShellLanguage.Language.values()) {
                assertFalse(key.in(language).trim().isEmpty());
                assertFalse(key.in(language).contains("\ufffd"));
            }
        }
        assertTrue(ShellLanguage.Key.NET_WORTH.in(ShellLanguage.Language.TE).matches(".*[\u0C00-\u0C7F].*"));
        assertTrue(ShellLanguage.Key.NET_WORTH.in(ShellLanguage.Language.HI).matches(".*[\u0900-\u097F].*"));
        assertEquals("Meri Empire",ShellLanguage.Key.MY_EMPIRE.in(ShellLanguage.Language.HINGLISH));
    }
    @Test public void allNewManagerCopyIsAvailableInTheFourLanguages() {
        int keys=0;
        for(ShellLanguage.Key key:ShellLanguage.Key.values()){
            if(!key.name().startsWith("MGR_"))continue;
            keys++;
            assertTrue(key.in(ShellLanguage.Language.TE).matches(".*[\\u0C00-\\u0C7F].*"));
            assertTrue(key.in(ShellLanguage.Language.HI).matches(".*[\\u0900-\\u097F].*"));
            assertFalse(key.in(ShellLanguage.Language.HINGLISH).trim().isEmpty());
        }
        assertEquals(25,keys);
    }

    @Test public void managerPriceAndSalaryKeepExactlyWhatTheGameSupplies() {
        for(ShellLanguage.Language language:ShellLanguage.Language.values()){
            String price="₹199.00";
            String salary="₹27";
            String offer=ShellLanguage.Key.MGR_BUY.format(language,price);
            String wage=ShellLanguage.Key.MGR_SALARY.format(language,salary);
            assertTrue(offer.contains(price));
            assertTrue(wage.contains(salary));
            assertFalse(offer.contains(salary));
            assertFalse(wage.contains(price));
            assertFalse(offer.contains("%"));
            assertFalse(wage.contains("%"));
            assertTrue(offer.length()<35);
        }
    }

    @Test public void titlesAndUnlockMessagesKeepTheCorrectBusiness() {
        for(ShellLanguage.Language language:ShellLanguage.Language.values()){
            String name="Kirana Shop";
            assertTrue(ShellLanguage.Key.MGR_TITLE.format(language,name).contains(name));
            assertTrue(ShellLanguage.Key.MGR_UNLOCKED.format(language,name).contains(name));
        }
    }

    @Test public void homeDockHasFourDistinctShortLabelsAndExactBadgeCounts() {
        ShellLanguage.Key[] actions={ShellLanguage.Key.HOME_HUSTLES,ShellLanguage.Key.HOME_EARN,ShellLanguage.Key.MISSIONS,ShellLanguage.Key.HOME_SHOP};
        for(ShellLanguage.Language l:ShellLanguage.Language.values()){
            java.util.Set<String> labels=new java.util.HashSet<>();
            for(ShellLanguage.Key key:actions){
                String label=key.in(l);
                assertTrue(label,labels.add(label)&&label.length()<=12);
            }
            assertTrue(ShellLanguage.Key.HOME_BADGE.format(l,"27").contains("27"));
            assertFalse(ShellLanguage.Key.HOME_BADGE.format(l,"27").contains("%"));
        }
    }
}
