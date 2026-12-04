package com.example.score;

import com.example.maps.DistanceCalculator;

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

        return Math.round(5000 * Math.exp(-distance / 2000.0));
    }

    @Override
    public double getHighestScore() {

        return 0;

        // Safid - Get the highest score from the database
    }
}
