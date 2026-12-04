package com.example.score;

import com.example.maps.DistanceCalculator;

public class ScoreServiceImplementation
        implements ScoreService {

    private double score = 0d;

    @Override
    public double getScore(
            double[] userMarkerLocation,
            double[] imageLocation) {

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        userMarkerLocation,
                        imageLocation
                );

        final int tuningConstant = 3000;

        double ratioDistanceTuningConstant =
                -Math.pow(
                        distance / tuningConstant,
                        2
                );

        score =
                Math.max(
                        Math.round(
                                5000
                                        * Math.pow(
                                        Math.E,
                                        ratioDistanceTuningConstant
                                )
                        ),
                        0
                );

        return score;
    }

    @Override
    public double getHighestScore() {

        return 0;

        // Safid - Get the highest score from the database
    }
}