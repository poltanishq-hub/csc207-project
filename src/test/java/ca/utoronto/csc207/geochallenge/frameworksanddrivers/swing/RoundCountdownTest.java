package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.example.swing.SwingCountdownTimer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class RoundCountdownTest {
  @Test
  void mapFailureWithOneSecondLeftPausesExpiryUntilRetrySucceeds() throws Exception {
    SwingCountdownTimer timer = new SwingCountdownTimer(2);
    CountDownLatch paused = new CountDownLatch(1);
    CountDownLatch expired = new CountDownLatch(1);
    RoundCountdown countdown = new RoundCountdown(timer, expired::countDown);
    try {
      SwingUtilities.invokeAndWait(
          () -> {
            timer
                .getTimerLabel()
                .addPropertyChangeListener(
                    "text",
                    event -> {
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
      SwingUtilities.invokeAndWait(
          () -> {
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
    SwingUtilities.invokeAndWait(
        () -> {
          SwingCountdownTimer timer = new SwingCountdownTimer(120);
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
