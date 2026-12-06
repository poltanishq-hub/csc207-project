package ca.utoronto.csc207.geochallenge.entities;

/** Distance-based scoring shared by daily games and the standalone score service. */
public final class RoundScoring {
  private RoundScoring() {}

  /**
   * Converts the distance in kilometres to round points using exponential decay.
   *
   * @param distanceKm great-circle distance in kilometres
   * @return points for a submitted guess, from 0 to 5000 inclusive
   */
  public static int scoreForDistance(double distanceKm) {
    double tuningConstant = 5000.0;
    return (int) Math.round(5000 * Math.exp(-Math.pow(distanceKm / tuningConstant, 2)));
  }
}
