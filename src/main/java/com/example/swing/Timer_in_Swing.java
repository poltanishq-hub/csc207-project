
package com.example.swing;

import javax.swing.JLabel;
import javax.swing.Timer;
import java.awt.Font;

public class Timer_in_Swing {

    private int secondsRemaining;

    private JLabel timerLabel;

    private Timer timer;

    private Runnable timeUpAction;

    public Timer_in_Swing(int seconds) {

        if (seconds < 0) {
            throw new IllegalArgumentException(
                    "Timer duration cannot be negative."
            );
        }

        secondsRemaining = seconds;
    }

    public void createTimerLabel() {

        timerLabel = new JLabel(formatTime());

        timerLabel.setFont(
                new Font(
                        "SansSerif",
                        Font.BOLD,
                        22
                )
        );
    }

    public JLabel getTimerLabel() {

        if (timerLabel == null) {
            createTimerLabel();
        }

        return timerLabel;
    }

    public void setTimeUpAction(Runnable action) {
        timeUpAction = action;
    }

    public void start() {

        if (timerLabel == null) {
            createTimerLabel();
        }

        if (timer == null) {

            timer = new Timer(
                    1000,
                    event -> updateTimer()
            );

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

    public void stop() {

        if (timer != null) {
            timer.stop();
        }
    }

    public boolean isRunning() {

        return timer != null && timer.isRunning();
    }

    public void reset(int seconds) {

        if (seconds < 0) {
            throw new IllegalArgumentException(
                    "Timer duration cannot be negative."
            );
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

        return String.format(
                "%d:%02d",
                minutes,
                seconds
        );
    }
}
