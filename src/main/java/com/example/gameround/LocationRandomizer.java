
package com.example.gameround;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Random;

public class LocationRandomizer {

    private static final String MAP_RESOURCE =
            "/World_Map_Black_and_White.jpeg";

    private static final int MAX_SAMPLE_ATTEMPTS = 100_000;

    private final Random random = new Random();

    private final BufferedImage landMap;

    public LocationRandomizer() {

        try (
                InputStream input =
                        LocationRandomizer.class.getResourceAsStream(
                                MAP_RESOURCE
                        )
        ) {

            if (input == null) {
                throw new IllegalStateException(
                        "Could not find " + MAP_RESOURCE
                                + ". Place it in src/main/resources."
                );
            }

            landMap = ImageIO.read(input);

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Could not read the world map resource.",
                    exception
            );
        }

        if (landMap == null) {
            throw new IllegalStateException(
                    "The world map resource is not a supported image."
            );
        }

        if (landMap.getWidth() < 2
                || landMap.getHeight() < 2) {

            throw new IllegalStateException(
                    "The world map must be at least 2 by 2 pixels."
            );
        }

        if (!containsLandPixel()) {
            throw new IllegalStateException(
                    "The world map contains no pixels classified as land."
            );
        }
    }

    /**
     * Returns coordinates in [latitude, longitude] order.
     */
    public double[] generateLocation() {

        int width = landMap.getWidth();
        int height = landMap.getHeight();

        for (
                int attempt = 0;
                attempt < MAX_SAMPLE_ATTEMPTS;
                attempt++
        ) {

            int x = random.nextInt(width);
            int y = random.nextInt(height);

            if (isLandPixel(x, y)) {

                double longitude =
                        (x / (double) (width - 1)) * 360.0 - 180.0;

                double latitude =
                        90.0 - (y / (double) (height - 1)) * 180.0;

                return new double[]{
                        latitude,
                        longitude
                };
            }
        }

        throw new IllegalStateException(
                "Could not sample a land pixel after "
                        + MAX_SAMPLE_ATTEMPTS
                        + " attempts. Check the map colors."
        );
    }

    private boolean containsLandPixel() {

        for (int y = 0; y < landMap.getHeight(); y++) {

            for (int x = 0; x < landMap.getWidth(); x++) {

                if (isLandPixel(x, y)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean isLandPixel(int x, int y) {

        Color color = new Color(
                landMap.getRGB(x, y)
        );

        return color.getRed() < 100
                && color.getGreen() < 100
                && color.getBlue() < 100;
    }
}
