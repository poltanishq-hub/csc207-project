package My_Tests;


import com.example.maps.DistanceCalculator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DistanceCalculatorTest {

    @Test
    void sameLocationShouldHaveZeroDistance() {

        double[] location = {43.6532, -79.3832};

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        location,
                        location
                );

        assertEquals(0.0, distance, 0.000001);
    }

    @Test
    void oneDegreeLongitudeAtEquatorShouldBeApproximately111Km() {

        double[] first = {0.0, 0.0};
        double[] second = {0.0, 1.0};

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        first,
                        second
                );

        assertEquals(111.195, distance, 0.01);
    }

    @Test
    void antipodalPointsShouldBeApproximately20015Km() {

        double[] first = {0.0, 0.0};
        double[] second = {0.0, 180.0};

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        first,
                        second
                );

        assertEquals(20015.087, distance, 0.01);
    }

    @Test
    void distanceShouldBeSymmetric() {

        double[] first = {43.6532, -79.3832};
        double[] second = {40.7128, -74.0060};

        double firstToSecond =
                DistanceCalculator.calculateDistanceKm(
                        first,
                        second
                );

        double secondToFirst =
                DistanceCalculator.calculateDistanceKm(
                        second,
                        first
                );

        assertEquals(
                firstToSecond,
                secondToFirst,
                0.000001
        );
    }

    @Test
    void distanceShouldBePositiveForDifferentLocations() {

        double[] first = {43.6532, -79.3832};
        double[] second = {40.7128, -74.0060};

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        first,
                        second
                );

        assertEquals(true, distance > 0);
    }
}

