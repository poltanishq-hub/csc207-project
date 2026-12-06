package ca.utoronto.csc207.geochallenge.interfaceadapters.controllers;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameInputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.challenge.FinishRoundInputData;

/** Converts gameplay actions into requests to the current player's daily game. */
public final class DailyGameController {
  private final DailyGameInputBoundary game;

  /** Connects player actions to the input port for this game. */
  public DailyGameController(DailyGameInputBoundary game) {
    this.game = game;
  }

  /** Checks whether to open a saved summary or start play. */
  public void checkSavedGame() {
    game.checkSavedGame();
  }

  /** Requests the photo for the specified one-based round. */
  public void loadPhoto(int round) {
    game.loadPhoto(round);
  }

  /** Submits the locked marker, or a null marker on timeout, with the photo coordinates. */
  public void finishRound(int round, GeoPoint guess, GeoPoint actual) {
    game.finishRound(new FinishRoundInputData(round, guess, actual));
  }

  /** Requests persistence of the completed challenge. */
  public void saveGame() {
    game.saveGame();
  }
}
