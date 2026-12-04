package com.example.maps;


import org.jxmapviewer.viewer.GeoPosition;

public class DistanceCalculator {

    private static final double EARTH_RADIUS_KM = 6371.0;

    /**
     * Calculates the straight-line distance in kilometers between two GeoPositions.
     */
    public static double calculateDistanceKm(double[] pos1, double[] pos2) {
        double lat1Rad = Math.toRadians(pos1[0]);
        double lon1Rad = Math.toRadians(pos1[1]);
        double lat2Rad = Math.toRadians(pos2[0]);
        double lon2Rad = Math.toRadians(pos2[1]);

        double deltaLat = lat2Rad - lat1Rad;
        double deltaLon = lon2Rad - lon1Rad;

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);

        a = Math.min(1.0, Math.max(0.0, a));
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }
}
