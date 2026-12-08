package in.bharatempire.game;

import static org.junit.Assert.*;
import org.junit.Test;

public class ManagerShiftAffordabilityTest {
    private static final long START = 1_796_696_000_000L;
    private static final double TOL = 0.00000001;
    private final BusinessSupplies supplies = new BusinessSupplies();

    private SupplyManager.Plan plan(double stock, double cash, boolean permanent,
            long paidUntil, double seconds) {
        return SupplyManager.plan(supplies, 0, 1, stock, cash, true, permanent,
                paidUntil, 5, START, seconds);
    }

    @Test public void emptyShopCannotChargeSalaryWithoutAffordableRefill() {
        for (double wallet : new double[]{5, 179, 180, 184.99}) {
            SupplyManager.Plan p = plan(0, wallet, false, 0, 60);
            assertEquals(wallet, p.cash, TOL);
            assertEquals(0, p.salarySpent, TOL);
            assertEquals(0, p.activeSeconds, TOL);
            assertEquals(0, p.paidUntilMs);
            assertFalse(p.needsAtomicSave());
        }
    }

    @Test public void exactlyAffordableShiftStartsSalaryAndRefillTogether() {
        SupplyManager.Plan p = plan(0, 185, false, 0, 60);
        assertEquals(5, p.salarySpent, TOL);
        assertEquals(180, p.suppliesSpent, TOL);
        assertEquals(60, p.activeSeconds, TOL);
        assertEquals(0, p.cash, TOL);
        assertEquals(1740, p.stockCredits, TOL);
        assertEquals(START + SupplyManager.DAY_MS, p.paidUntilMs);
        assertTrue(p.needsAtomicSave());
    }

    @Test public void runningStockAndAlreadyPaidOrPermanentShiftsRemainUsable() {
        SupplyManager.Plan stocked = plan(10, 5, false, 0, 60);
        assertEquals(10, stocked.activeSeconds, TOL);
        assertEquals(5, stocked.salarySpent, TOL);
        assertEquals(0, stocked.suppliesSpent, TOL);
        SupplyManager.Plan paidToday = plan(0, 180, false, START + 100_000, 60);
        SupplyManager.Plan permanent = plan(0, 180, true, 0, 60);
        for (SupplyManager.Plan p : new SupplyManager.Plan[]{paidToday, permanent}) {
            assertEquals(60, p.activeSeconds, TOL);
            assertEquals(0, p.salarySpent, TOL);
            assertEquals(180, p.suppliesSpent, TOL);
        }
    }

    @Test public void expiringShiftDoesNotBillAgainOnceLastSupplyRunsOut() {
        SupplyManager.Plan p = plan(1, 5, false, START + 1_000, 60);
        assertEquals(1, p.activeSeconds, TOL);
        assertEquals(0, p.salarySpent, TOL);
        assertEquals(0, p.stockCredits, TOL);
        assertEquals(5, p.cash, TOL);
        assertEquals(START + 1_000, p.paidUntilMs);
    }
}
