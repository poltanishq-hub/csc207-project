package com.example.score;

/** Provides scores for map guesses and access to the high score. */
public interface ScoreService {
  /**
   * Calculates the points for a guess at the specified image location.
   *
   * @param userMarkerLocation player's guess as latitude and longitude in degrees
   * @param imageLocation capture latitude and longitude in degrees
   * @return points awarded for the distance from the guess to the image
   */
  double getScore(double[] userMarkerLocation, double[] imageLocation);

  /**
   * Returns the highest score reported by this service.
   *
   * @return highest score reported by this scoring service
   */
  double getHighestScore();
}
