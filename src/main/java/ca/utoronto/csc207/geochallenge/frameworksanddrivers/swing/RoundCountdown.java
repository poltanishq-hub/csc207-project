package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import com.example.swing.SwingCountdownTimer;

/** Owns the countdown for the active photo. Only a new round resets the time budget. */
final class RoundCountdown {
  private final SwingCountdownTimer timer;
  private boolean active;
  private boolean mapAvailable = true;

  RoundCountdown(SwingCountdownTimer timer, Runnable onExpiry) {
    this.timer = timer;
    timer.setTimeUpAction(
        () -> {
          if (canFinish()) {
            onExpiry.run();
          }
        });
  }

  void startRound(int seconds) {
    active = true;
    timer.reset(seconds);
    if (mapAvailable) {
      timer.start();
    }
  }

  void setMapAvailable(boolean available) {
    mapAvailable = available;
    if (active && available) {
      timer.start();
    } else {
      timer.stop();
    }
  }

  boolean isActive() {
    return active;
  }

  boolean canFinish() {
    return active && mapAvailable;
  }

  void endRound() {
    active = false;
    timer.stop();
  }
}
