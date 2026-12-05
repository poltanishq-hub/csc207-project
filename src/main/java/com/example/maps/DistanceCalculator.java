package com.example.maps;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;

/** Calculates distances between pairs of geographic coordinates. */
public class DistanceCalculator {
  /** Returns the great-circle distance in kilometres between two latitude-longitude pairs. */
  public static double calculateDistanceKm(double[] first, double[] second) {
    return new GeoPoint(first[0], first[1]).distanceTo(new GeoPoint(second[0], second[1]));
  }
}
