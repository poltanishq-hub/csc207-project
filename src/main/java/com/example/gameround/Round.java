
package com.example.gameround;

import ca.utoronto.csc207.geochallenge.GameComposition;
import javax.swing.JFrame;

import javax.swing.SwingUtilities;

public final class Round {

    private static final int SUPPORTED_ROUNDS = 5;

    private Round() {
    }

    public static void runRounds(int numRounds) {

        if (numRounds != SUPPORTED_ROUNDS) {
            throw new IllegalArgumentException(
                    "GeoChallenge currently supports exactly five rounds."
            );
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("GeoChallenge");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(GameComposition.practice(frame::dispose, frame::dispose));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    public static void startIndividualRound() {
        runRounds(SUPPORTED_ROUNDS);
    }
}
