
package com.example.gameround;

import com.example.swing.Game_Screen;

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

        SwingUtilities.invokeLater(
                () -> new Game_Screen().initialize()
        );
    }

    public static void startIndividualRound() {
        runRounds(SUPPORTED_ROUNDS);
    }
}
