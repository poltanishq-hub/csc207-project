package com.example.score;

public interface ScoreService {
    double getScore(double[] userMarkerLocation, double[] imageLocation);

    double getHighestScore();
}
