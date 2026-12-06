package com.example.gameround;

import ca.utoronto.csc207.geochallenge.GameComposition;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.AtlasTheme;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Launches the standalone five-round practice game. */
public final class Round {

  private static final int SUPPORTED_ROUNDS = 5;

  private Round() {}

  /**
   * Opens the practice game for the supported round count.
   *
   * @param numRounds number of rounds to play; the daily challenge requires five
   */
  public static void runRounds(int numRounds) {

    if (numRounds != SUPPORTED_ROUNDS) {
      throw new IllegalArgumentException("GeoChallenge currently supports exactly five rounds.");
    }

    SwingUtilities.invokeLater(
        () -> {
          AtlasTheme.install();
          JFrame frame = new JFrame("GeoChallenge");
          frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
          frame.setContentPane(GameComposition.practice(frame::dispose, frame::dispose));
          frame.pack();
          frame.setLocationRelativeTo(null);
          frame.setVisible(true);
        });
  }

  /** Starts the practice game with the default five rounds. */
  public static void startIndividualRound() {
    runRounds(SUPPORTED_ROUNDS);
  }
}
