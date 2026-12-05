package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing;

import com.example.swing.Timer_in_Swing;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RoundCountdownTest {
    @Test
    void mapFailureWithOneSecondLeftPausesExpiryUntilRetrySucceeds() throws Exception {
        Timer_in_Swing timer = new Timer_in_Swing(2);
        CountDownLatch paused = new CountDownLatch(1);
        CountDownLatch expired = new CountDownLatch(1);
        RoundCountdown countdown = new RoundCountdown(timer, expired::countDown);
        try {
            SwingUtilities.invokeAndWait(() -> {
                timer.getTimerLabel().addPropertyChangeListener("text", event -> {
                    if ("0:01".equals(event.getNewValue())) {
                        countdown.setMapAvailable(false);
                        paused.countDown();
                    }
                });
                countdown.startRound(2);
            });
            assertTrue(paused.await(5, TimeUnit.SECONDS));
            // Stay offline beyond the original deadline, including an unsuccessful retry.
            SwingUtilities.invokeAndWait(() -> countdown.setMapAvailable(false));
            assertFalse(expired.await(1500, TimeUnit.MILLISECONDS));
            SwingUtilities.invokeAndWait(() -> {
                assertTrue(countdown.isActive());
                assertFalse(countdown.canFinish());
                assertFalse(timer.isRunning());
                countdown.setMapAvailable(true);
                assertEquals("0:01", timer.getTimerLabel().getText());
                assertTrue(countdown.canFinish());
            });
            assertTrue(expired.await(5, TimeUnit.SECONDS));
        } finally {
            SwingUtilities.invokeAndWait(countdown::endRound);
        }
    }

    @Test
    void lateMapRecoveryAfterScoringCannotRestartTheRound() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Timer_in_Swing timer = new Timer_in_Swing(120);
            RoundCountdown countdown = new RoundCountdown(timer, () -> fail("Unexpected timeout"));
            countdown.startRound(120);
            countdown.endRound();
            countdown.setMapAvailable(false);
            countdown.setMapAvailable(true);
            assertFalse(timer.isRunning());
            assertFalse(countdown.canFinish());
        });
    }
}
