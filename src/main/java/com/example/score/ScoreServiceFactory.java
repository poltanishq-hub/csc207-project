package com.example.score;

/** Creates scoring services for location guesses. */
public class ScoreServiceFactory {

  /** Creates a factory for location-guess scoring services. */
  public ScoreServiceFactory() {}

  /**
   * Creates a service for scoring location guesses.
   *
   * @return a new distance-based scoring service
   */
  public static ScoreService getScoreService() {
    return new ScoreServiceImplementation();
  }
}
