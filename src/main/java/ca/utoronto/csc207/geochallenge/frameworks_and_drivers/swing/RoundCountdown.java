package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing;

import com.example.swing.Timer_in_Swing;

/** Owns the countdown for the active photo. Only a new round resets the time budget. */
final class RoundCountdown {
    private final Timer_in_Swing timer;
    private boolean active;
    private boolean mapAvailable = true;

    RoundCountdown(Timer_in_Swing timer, Runnable onExpiry) {
        this.timer = timer;
        timer.setTimeUpAction(() -> {
            if (canFinish()) onExpiry.run();
        });
    }

    void startRound(int seconds) {
        active = true;
        timer.reset(seconds);
        if (mapAvailable) timer.start();
    }

    void setMapAvailable(boolean available) {
        mapAvailable = available;
        if (active && available) timer.start();
        else timer.stop();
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
