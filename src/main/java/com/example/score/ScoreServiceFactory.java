package com.example.score;

/** Creates scoring services for location guesses. */
public class ScoreServiceFactory {
  public static ScoreService getScoreService() {
    return new ScoreServiceImplementation();
  }
}
