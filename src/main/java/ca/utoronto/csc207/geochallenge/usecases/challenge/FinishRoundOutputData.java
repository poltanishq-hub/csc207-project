package ca.utoronto.csc207.geochallenge.usecases.challenge;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;

/** A recorded round and the daily challenge information needed for its reveal. */
public final class FinishRoundOutputData {
  /** One-based round just recorded. */
  public final int round;

  /** Locked marker, or null for a missed guess. */
  public final GeoPoint guess;

  /** Great-circle distance to the photo in kilometres. */
  public final double distanceKm;

  /** Awarded points before display formatting. */
  public final int score;

  public final String targetName;
  public final int totalRounds;

  /** Copies the recorded outcome for presentation with its catalogue name and game length. */
  public FinishRoundOutputData(RoundResult result, String targetName, int totalRounds) {
    this.round = result.getRoundNumber();
    this.guess = result.getGuess();
    this.distanceKm = result.getDistanceKm();
    this.score = result.getScore();
    this.targetName = targetName;
    this.totalRounds = totalRounds;
  }
}
