package com.example.maps;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;

public class DistanceCalculator {
    public static double calculateDistanceKm(double[] first, double[] second) {
        return new GeoPoint(first[0], first[1]).distanceTo(new GeoPoint(second[0], second[1]));
    }
}
