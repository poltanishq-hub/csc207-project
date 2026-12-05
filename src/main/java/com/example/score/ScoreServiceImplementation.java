package com.example.score;

import com.example.maps.DistanceCalculator;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.DailyGameSession;

public class ScoreServiceImplementation
        implements ScoreService {

    @Override
    public double getScore(
            double[] userMarkerLocation,
            double[] imageLocation) {

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        userMarkerLocation,
                        imageLocation
                );

        return DailyGameSession.scoreForDistance(distance);
    }

    @Override
    public double getHighestScore() {

        return 0;

        // Safid - Get the highest score from the database
    }
}
