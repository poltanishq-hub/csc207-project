package com.example.swing;

import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.Timer;

/** A Swing countdown timer with a display label and an expiration callback. */
public class SwingCountdownTimer {

  private int secondsRemaining;

  private JLabel timerLabel;

  private Timer timer;

  private Runnable timeUpAction;

  /**
   * Creates a countdown with the supplied number of seconds.
   *
   * @param seconds nonnegative countdown duration in seconds
   */
  public SwingCountdownTimer(int seconds) {

    if (seconds < 0) {
      throw new IllegalArgumentException("Timer duration cannot be negative.");
    }

    secondsRemaining = seconds;
  }

  /** Creates the label that displays the remaining time. */
  public void createTimerLabel() {

    timerLabel = new JLabel(formatTime());

    timerLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
  }

  /**
   * Returns the label showing the remaining time.
   *
   * @return the label displaying the remaining minutes and seconds
   */
  public JLabel getTimerLabel() {

    if (timerLabel == null) {
      createTimerLabel();
    }

    return timerLabel;
  }

  /**
   * Sets the callback invoked when the countdown expires.
   *
   * @param action callback to run when time expires, or {@code null} to clear it
   */
  public void setTimeUpAction(Runnable action) {
    timeUpAction = action;
  }

  /** Starts or resumes the countdown. */
  public void start() {

    if (timerLabel == null) {
      createTimerLabel();
    }

    if (timer == null) {

      timer = new Timer(1000, event -> updateTimer());

      timer.setRepeats(true);
    }

    if (secondsRemaining == 0) {
      timerLabel.setText("0:00");
      return;
    }

    if (!timer.isRunning()) {
      timer.start();
    }
  }

  /** Stops the countdown at its current remaining time. */
  public void stop() {

    if (timer != null) {
      timer.stop();
    }
  }

  /**
   * Indicates whether the countdown is running.
   *
   * @return whether the Swing countdown is active
   */
  public boolean isRunning() {

    return timer != null && timer.isRunning();
  }

  /**
   * Resets the countdown to the supplied number of seconds.
   *
   * @param seconds nonnegative countdown duration in seconds
   */
  public void reset(int seconds) {

    if (seconds < 0) {
      throw new IllegalArgumentException("Timer duration cannot be negative.");
    }

    stop();

    secondsRemaining = seconds;

    if (timerLabel != null) {
      timerLabel.setText(formatTime());
    }
  }

  private void updateTimer() {

    if (secondsRemaining > 0) {
      secondsRemaining--;
    }

    if (secondsRemaining > 0) {

      timerLabel.setText(formatTime());

      return;
    }

    secondsRemaining = 0;

    timerLabel.setText("0:00");

    timer.stop();

    if (timeUpAction != null) {
      timeUpAction.run();
    }
  }

  private String formatTime() {

    int minutes = secondsRemaining / 60;
    int seconds = secondsRemaining % 60;

    return String.format("%d:%02d", minutes, seconds);
  }
}
