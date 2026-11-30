package My_Tests;

import com.example.gameround.LocationRandomizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class LocationRandomizerTest {

    private LocationRandomizer randomizer;
    private BufferedImage worldMap;

    @BeforeEach
    void setUp() throws Exception {

        randomizer = new LocationRandomizer();

        try (
                InputStream input =
                        getClass().getResourceAsStream(
                                "/World_Map_Black_and_White.jpeg"
                        )
        ) {

            assertNotNull(
                    input,
                    "World map resource is missing."
            );

            worldMap = ImageIO.read(input);
        }

        assertNotNull(worldMap);
    }

    @Test
    void generatedLatitudeShouldBeWithinValidRange() {

        for (int i = 0; i < 500; i++) {

            double[] location =
                    randomizer.generateLocation();

            assertTrue(location[0] >= -90.0);
            assertTrue(location[0] <= 90.0);
        }
    }

    @Test
    void generatedLongitudeShouldBeWithinValidRange() {

        for (int i = 0; i < 500; i++) {

            double[] location =
                    randomizer.generateLocation();

            assertTrue(location[1] >= -180.0);
            assertTrue(location[1] <= 180.0);
        }
    }

    @Test
    void generatedLocationShouldContainTwoCoordinates() {

        double[] location =
                randomizer.generateLocation();

        assertNotNull(location);
        assertEquals(2, location.length);
    }

    @Test
    void generatedLocationShouldCorrespondToLandPixel() {

        int width = worldMap.getWidth();
        int height = worldMap.getHeight();

        for (int i = 0; i < 500; i++) {

            double[] location =
                    randomizer.generateLocation();

            int x = (int) Math.round(
                    (location[1] + 180.0)
                            / 360.0
                            * (width - 1)
            );

            int y = (int) Math.round(
                    (90.0 - location[0])
                            / 180.0
                            * (height - 1)
            );

            x = Math.max(0, Math.min(width - 1, x));
            y = Math.max(0, Math.min(height - 1, y));

            Color color = new Color(
                    worldMap.getRGB(x, y)
            );

            assertTrue(
                    color.getRed() < 100
                            && color.getGreen() < 100
                            && color.getBlue() < 100,
                    "Generated coordinate must map to a black land pixel."
            );
        }
    }
}
