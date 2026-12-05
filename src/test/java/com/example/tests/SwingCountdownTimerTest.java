package com.example.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.swing.SwingCountdownTimer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SwingCountdownTimerTest {

  private SwingCountdownTimer timer;

  @AfterEach
  void tearDown() throws Exception {

    if (timer != null) {

      SwingUtilities.invokeAndWait(timer::stop);
    }
  }

  @Test
  void timerLabelShouldDisplayCorrectInitialTime() throws Exception {

    timer = new SwingCountdownTimer(125);

    SwingUtilities.invokeAndWait(timer::createTimerLabel);

    assertEquals("2:05", timer.getTimerLabel().getText());
  }

  @Test
  void timerShouldStartSuccessfully() throws Exception {

    timer = new SwingCountdownTimer(60);

    SwingUtilities.invokeAndWait(
        () -> {
          timer.createTimerLabel();
          timer.start();
        });

    assertTrue(timer.isRunning());
  }

  @Test
  void resettingTimerShouldStopItAndUpdateLabel() throws Exception {

    timer = new SwingCountdownTimer(60);

    SwingUtilities.invokeAndWait(
        () -> {
          timer.createTimerLabel();
          timer.start();

          assertTrue(timer.isRunning());

          timer.reset(30);
        });

    assertFalse(timer.isRunning());

    assertEquals("0:30", timer.getTimerLabel().getText());
  }

  @Test
  void stoppingTimerShouldStopCountdown() throws Exception {

    timer = new SwingCountdownTimer(60);

    SwingUtilities.invokeAndWait(
        () -> {
          timer.createTimerLabel();
          timer.start();
          timer.stop();
        });

    assertFalse(timer.isRunning());
  }

  @Test
  void timeUpActionShouldExecuteWhenCountdownEnds() throws Exception {

    timer = new SwingCountdownTimer(1);

    CountDownLatch timeUpLatch = new CountDownLatch(1);

    SwingUtilities.invokeAndWait(
        () -> {
          timer.createTimerLabel();

          timer.setTimeUpAction(timeUpLatch::countDown);

          timer.start();
        });

    assertTrue(timeUpLatch.await(4, TimeUnit.SECONDS), "Time-up action was not executed.");

    SwingUtilities.invokeAndWait(
        () -> {
          assertFalse(timer.isRunning());

          assertEquals("0:00", timer.getTimerLabel().getText());
        });
  }

  @Test
  void zeroSecondsShouldNotStartTimer() throws Exception {

    timer = new SwingCountdownTimer(0);

    SwingUtilities.invokeAndWait(
        () -> {
          timer.createTimerLabel();
          timer.start();
        });

    assertFalse(timer.isRunning());

    assertEquals("0:00", timer.getTimerLabel().getText());
  }
}
