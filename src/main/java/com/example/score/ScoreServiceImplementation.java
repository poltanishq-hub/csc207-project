package com.example.score;

import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import com.example.maps.DistanceCalculator;

/** Scores a location guess using its distance from the round image. */
public class ScoreServiceImplementation implements ScoreService {

  @Override
  public double getScore(double[] userMarkerLocation, double[] imageLocation) {

    double distance = DistanceCalculator.calculateDistanceKm(userMarkerLocation, imageLocation);

    return DailyGameSession.scoreForDistance(distance);
  }

  @Override
  public double getHighestScore() {

    return 0;

    // Safid - Get the highest score from the database
  }
}
