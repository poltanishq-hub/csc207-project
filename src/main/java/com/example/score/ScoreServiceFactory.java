package com.example.score;


public class ScoreServiceFactory {
    public static ScoreService getScoreService() {
        return new ScoreServiceImplementation();
    }
}