package ca.utoronto.csc207.geochallenge.usecases.challenge;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;

/** The locked marker (null on a missed round) and the displayed photo's capture position. */
public final class FinishRoundInputData {
  public final int round;
  public final GeoPoint guess;
  public final GeoPoint photoLocation;

  /** Captures all inputs to a single confirmation or timeout. */
  public FinishRoundInputData(int round, GeoPoint guess, GeoPoint photoLocation) {
    this.round = round;
    this.guess = guess;
    this.photoLocation = photoLocation;
  }
}
