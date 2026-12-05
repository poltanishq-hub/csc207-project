package com.example.score;

/** Provides scores for map guesses and access to the high score. */
public interface ScoreService {
  /** Calculates the points for a guess at the specified image location. */
  double getScore(double[] userMarkerLocation, double[] imageLocation);

  /** Returns the highest score reported by this service. */
  double getHighestScore();
}
