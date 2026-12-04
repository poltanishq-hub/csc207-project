package My_Tests;

import com.example.score.ScoreServiceImplementation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoreServiceImplementationTest {

    private ScoreServiceImplementation scoreService;

    @BeforeEach
    void setUp() {
        scoreService = new ScoreServiceImplementation();
    }

    @Test
    void twoThousandKilometresEarns1839Points() {
        double longitude = Math.toDegrees(2000.0 / 6371.0);
        assertEquals(1839, scoreService.getScore(new double[]{0, 0}, new double[]{0, longitude}));
    }

    @Test
    void exactGuessShouldReceive5000Points() {

        double[] userLocation = {43.6532, -79.3832};
        double[] imageLocation = {43.6532, -79.3832};

        double score = scoreService.getScore(
                userLocation,
                imageLocation
        );

        assertEquals(5000.0, score);
    }

    @Test
    void scoreShouldBeLowerForIncorrectGuess() {

        double[] userLocation = {0.0, 0.0};
        double[] imageLocation = {0.0, 1.0};

        double score = scoreService.getScore(
                userLocation,
                imageLocation
        );

        assertTrue(score < 5000);
        assertTrue(score > 0);
    }

    @Test
    void scoreShouldDecreaseAsDistanceIncreases() {

        double[] userLocation = {0.0, 0.0};

        double[] nearbyLocation = {0.0, 10.0};
        double[] distantLocation = {0.0, 60.0};

        double nearbyScore = scoreService.getScore(
                userLocation,
                nearbyLocation
        );

        double distantScore = scoreService.getScore(
                userLocation,
                distantLocation
        );

        assertTrue(
                nearbyScore > distantScore,
                "A closer guess should receive a higher score."
        );
    }

    @Test
    void extremelyLargeDistanceShouldReceiveZeroPoints() {

        double[] userLocation = {0.0, 0.0};
        double[] imageLocation = {0.0, 180.0};

        double score = scoreService.getScore(
                userLocation,
                imageLocation
        );

        assertEquals(0.0, score);
    }

    @Test
    void scoreShouldNeverExceed5000() {

        double[] userLocation = {43.6532, -79.3832};
        double[] imageLocation = {40.7128, -74.0060};

        double score = scoreService.getScore(
                userLocation,
                imageLocation
        );

        assertTrue(score >= 0);
        assertTrue(score <= 5000);
    }

    @Test
    void currentHighestScorePlaceholderReturnsZero() {

        // Your current getHighestScore() implementation
        // is still a database placeholder.
        assertEquals(0.0, scoreService.getHighestScore());
    }
}
