package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.List;

public class OwnerTelemetryGateTest {
    private static final class Trace implements OwnerTelemetryGate.Sink {
        int opens;
        final List<Long> times = new ArrayList<>();
        public void session(){ opens++; }
        public void foregroundMillis(long amount){ times.add(amount); }
    }
    @Test public void defaultDisabledAndNoBackfill() {
        var x=new OwnerTelemetryGate(); var trace=new Trace();
        x.setForeground(true,0,trace);
        x.tick(72_000,trace);
        assertEquals(0,trace.opens); assertTrue(trace.times.isEmpty());
        x.setOptIn(true,75_000,trace);
        x.tick(134_999,trace); assertTrue(trace.times.isEmpty());
        x.tick(135_000,trace);
        assertEquals(1,trace.opens); assertEquals(List.of(60_000L),trace.times);
    }
    @Test public void onlyTimeActuallyInForegroundAndNoDoubleCallbacks() {
        var x=new OwnerTelemetryGate(); var trace=new Trace();
        x.setOptIn(true,0,trace); assertEquals(0,trace.opens);
        x.setForeground(true,20,trace); x.setForeground(true,25,trace);
        x.setForeground(false,120,trace); x.setForeground(false,150,trace);
        x.tick(100_000,trace); x.setForeground(true,100_100,trace); x.setForeground(false,100_120,trace);
        assertEquals(2,trace.opens); assertEquals(List.of(100L,20L),trace.times);
    }
    @Test public void withdrawingDropsPendingTimeAndStopsFutureEvents() {
        var x=new OwnerTelemetryGate(); var trace=new Trace();
        x.setForeground(true,100,trace); x.setOptIn(true,110,trace); x.setOptIn(false,200,trace);
        x.tick(90_000,trace);x.setForeground(false,95_000,trace); assertTrue(trace.times.isEmpty());
        x.setForeground(true,96_000,trace); x.setOptIn(true,96_100,trace); x.setForeground(false,96_200,trace);
        assertEquals(2,trace.opens); assertEquals(List.of(100L),trace.times);
    }
    @Test public void monotonicClockRegressionDoesNotOvercount() {
        var x=new OwnerTelemetryGate(); var trace=new Trace();
        x.setOptIn(true,0,trace); x.setForeground(true,500,trace); x.tick(499,trace);
        x.setForeground(false,450,trace);
        assertTrue(trace.times.isEmpty());
    }
}
