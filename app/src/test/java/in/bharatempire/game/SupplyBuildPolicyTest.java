package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class SupplyBuildPolicyTest {
    @Test public void storeBuildFollowsItsPackagedSettingOnly() {
        assertFalse(BusinessSupplies.enabled(false, false, false));
        assertFalse(BusinessSupplies.enabled(false, false, true));
        assertTrue(BusinessSupplies.enabled(true, false, false));
        assertTrue(BusinessSupplies.enabled(true, false, true));
    }

    @Test public void qaBuildCanUsePackagedOrLauncherOptIn() {
        assertFalse(BusinessSupplies.enabled(false, true, false));
        assertTrue(BusinessSupplies.enabled(false, true, true));
        assertTrue(BusinessSupplies.enabled(true, true, false));
    }

    @Test public void actualStoreVariantDoesNotEnableQaFlags() {
        if (BuildConfig.APPLICATION_ID.equals("in.gullytycoon.game")) {
            assertFalse(BuildConfig.OWNER_HYDERABAD_REVIEW_BUILD);
            assertFalse(BuildConfig.GATE_TEST_BUILD);
            assertFalse(BuildConfig.MUMBAI_PHASE2_BUILD);
            assertFalse(BuildConfig.MUMBAI_PHASE3_BUILD);
            assertEquals(BuildConfig.SUPPLY_TRIAL_BUILD, BusinessSupplies.enabled(
                BuildConfig.SUPPLY_TRIAL_BUILD, BuildConfig.GATE_TEST_BUILD, true));
        }
    }
    @Test public void explicitOwnerHyderabadBuildNeverUsesThePlayPackage() {
        if (BuildConfig.OWNER_HYDERABAD_REVIEW_BUILD) {
            assertTrue(BuildConfig.VERSION_CODE==23||BuildConfig.VERSION_CODE==24);
            assertEquals("in.gullytycoon.game.qa.ownerreview"+BuildConfig.VERSION_CODE,BuildConfig.APPLICATION_ID);
            assertTrue(BuildConfig.MUMBAI_PHASE2_BUILD&&BuildConfig.MUMBAI_PHASE3_BUILD);
            assertFalse(BuildConfig.GATE_TEST_BUILD);
        }
    }
}
