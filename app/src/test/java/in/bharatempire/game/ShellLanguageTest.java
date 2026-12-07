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
}
