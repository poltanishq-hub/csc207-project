package ca.utoronto.csc207.geochallenge.entities;

import java.util.Objects;

/**
 * The outcome of a single round within a daily challenge.
 *
 * <p>Immutable and independent of UI and persistence frameworks.
 */
public final class RoundResult {
  private final int roundNumber;
  private final String locationId;
  private final GeoPoint guess;
  private final double distanceKm;
  private final int score;

  /**
   * Records the target, guess, distance, and points awarded for one round.
   *
   * @param roundNumber one-based round number
   * @param locationId stable identifier of the target location
   * @param guess selected point, or {@code null} for a missed guess
   * @param distanceKm distance to the image in kilometres, or zero for a missed guess
   * @param score points awarded for the round, from 0 to 5000
   */
  public RoundResult(
      int roundNumber, String locationId, GeoPoint guess, double distanceKm, int score) {
    if (roundNumber < 1 || roundNumber > 5) {
      throw new IllegalArgumentException("Round number must be between 1 and 5.");
    }
    if (locationId == null || locationId.trim().isEmpty()) {
      throw new IllegalArgumentException("Location ID is required.");
    }
    if (guess == null && (distanceKm != 0 || score != 0)) {
      throw new IllegalArgumentException(
          "An unanswered round must have zero score and no distance.");
    }
    if (!Double.isFinite(distanceKm) || distanceKm < 0.0) {
      throw new IllegalArgumentException("Distance must be a finite non-negative number.");
    }
    if (score < 0 || score > 5000) {
      throw new IllegalArgumentException("Score must be between 0 and 5000.");
    }
    this.roundNumber = roundNumber;
    this.locationId = locationId.trim();
    this.guess = guess;
    this.distanceKm = distanceKm;
    this.score = score;
  }

  /**
   * Creates a zero-point round for a player who did not guess.
   *
   * @param roundNumber one-based round number
   * @param locationId stable identifier of the target location
   * @return a round with no guess, zero distance and zero points
   */
  public static RoundResult missed(int roundNumber, String locationId) {
    return new RoundResult(roundNumber, locationId, null, 0, 0);
  }

  /**
   * Returns the round number.
   *
   * @return one-based round number
   */
  public int getRoundNumber() {
    return roundNumber;
  }

  /**
   * Returns the location ID.
   *
   * @return identifier of the target location
   */
  public String getLocationId() {
    return locationId;
  }

  /**
   * Returns the guess.
   *
   * @return player's selected coordinates, or {@code null} for a missed round
   */
  public GeoPoint getGuess() {
    return guess;
  }

  /**
   * Returns the distance from the guess to the target.
   *
   * @return distance from the guess to the capture location in kilometres, or zero for a missed
   *     round
   */
  public double getDistanceKm() {
    return distanceKm;
  }

  /**
   * Returns the score.
   *
   * @return points awarded for the round
   */
  public int getScore() {
    return score;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof RoundResult)) {
      return false;
    }
    RoundResult that = (RoundResult) o;
    return roundNumber == that.roundNumber
        && Double.compare(that.distanceKm, distanceKm) == 0
        && score == that.score
        && locationId.equals(that.locationId)
        && (guess == null || that.guess == null
            ? guess == that.guess
            : Double.compare(guess.getLatitude(), that.guess.getLatitude()) == 0
                && Double.compare(guess.getLongitude(), that.guess.getLongitude()) == 0);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        roundNumber,
        locationId,
        guess == null ? null : guess.getLatitude(),
        guess == null ? null : guess.getLongitude(),
        distanceKm,
        score);
  }
}
