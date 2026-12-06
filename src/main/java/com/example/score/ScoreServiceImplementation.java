package com.example.score;

import ca.utoronto.csc207.geochallenge.entities.RoundScoring;
import com.example.maps.DistanceCalculator;

/** Scores a location guess using its distance from the round image. */
public class ScoreServiceImplementation implements ScoreService {

  /** Creates a service that scores guesses by distance. */
  public ScoreServiceImplementation() {}

  @Override
  public double getScore(double[] userMarkerLocation, double[] imageLocation) {

    double distance = DistanceCalculator.calculateDistanceKm(userMarkerLocation, imageLocation);

    return RoundScoring.scoreForDistance(distance);
  }

  @Override
  public double getHighestScore() {

    return 0;

    // Safid - Get the highest score from the database
  }
}
