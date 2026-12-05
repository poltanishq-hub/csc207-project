
package com.example.mapillary_API;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

public class MapillaryServiceImplementation {

    private static final URI GRAPH_ENDPOINT = URI.create("https://graph.mapillary.com/");
    private final URI graphEndpoint;

    // Bbox area: 0.09 x 0.09 = 0.0081 square degrees.
    private static final double BBOX_HALF_SIZE = 0.045;

    private static final int MAX_METADATA_RESULTS = 5;

    // If metadata lookup takes more than 8 seconds,
    // abandon this coordinate and try the next one.
    private static final Duration METADATA_TIMEOUT =
            Duration.ofSeconds(8);

    // Once thumbnail download begins, allow up to 60 seconds.
    // This is deliberately much longer than metadata lookup.
    private static final Duration THUMBNAIL_TIMEOUT =
            Duration.ofSeconds(60);

    private final String accessToken;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private volatile double[] imageLocation;

    public MapillaryServiceImplementation() {

        this(GRAPH_ENDPOINT, loadAccessToken());
    }

    MapillaryServiceImplementation(URI graphEndpoint, String accessToken) {
        this.graphEndpoint = graphEndpoint;
        this.accessToken = accessToken;

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException(
                    "MAPILLARY_ACCESS_TOKEN is missing. "
                            + "Configure it in your .env file "
                            + "or environment variables."
            );
        }

        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        objectMapper = new ObjectMapper();
    }

    // --------------------------------------------------
    // LOAD ACCESS TOKEN
    // --------------------------------------------------

    private static String loadAccessToken() {

        String token = System.getenv(
                "MAPILLARY_ACCESS_TOKEN"
        );

        if (token != null && !token.isBlank()) {
            return token.trim();
        }

        try {

            Dotenv dotenv = Dotenv.load();

            token = dotenv.get(
                    "MAPILLARY_ACCESS_TOKEN"
            );

        } catch (RuntimeException exception) {

            return null;
        }

        return token == null ? null : token.trim();
    }

    // --------------------------------------------------
    // GET IMAGE
    // --------------------------------------------------

    /**
     * Searches around one coordinate.
     *
     * Metadata request timeout: 8 seconds.
     * Thumbnail download timeout: 60 seconds.
     *
     * Returns null if no usable image is found.
     */
    public BufferedImage getImage(
            double latitude,
            double longitude) throws Exception {

        validateCoordinates(latitude, longitude);

        // Do not accidentally reuse coordinates from
        // a previous successful image request.
        imageLocation = null;

        String bbox = createBoundingBox(
                latitude,
                longitude
        );

        String requestUrl =
                graphEndpoint.resolve("images")
                        + "?fields=id,thumb_2048_url,thumb_1024_url,geometry,computed_geometry"
                        + "&bbox=" + bbox
                        + "&limit=" + MAX_METADATA_RESULTS;

        return loadImage(requestUrl, null);
    }

    public BufferedImage getImage(String imageId) throws Exception {
        String url = graphEndpoint.toString() + imageId
                + "?fields=id,thumb_2048_url,thumb_1024_url,geometry,computed_geometry";
        return loadImage(url, imageId);
    }

    private BufferedImage loadImage(String requestUrl, String imageId) throws Exception {
        imageLocation = null;
        HttpRequest metadataRequest =
                HttpRequest.newBuilder()
                        .uri(URI.create(requestUrl))
                        .timeout(METADATA_TIMEOUT)
                        .header(
                                "Authorization",
                                "OAuth " + accessToken
                        )
                        .header(
                                "Accept",
                                "application/json"
                        )
                        .GET()
                        .build();

        HttpResponse<String> metadataResponse =
                httpClient.send(
                        metadataRequest,
                        HttpResponse.BodyHandlers.ofString()
                );

        if (metadataResponse.statusCode() != 200) {

            throw new IOException(
                    "Mapillary metadata request returned HTTP "
                            + metadataResponse.statusCode()
                            + ": "
                            + shorten(metadataResponse.body())
            );
        }

        JsonNode root =
                objectMapper.readTree(
                        metadataResponse.body()
                );

        if (imageId != null && !imageId.equals(root.path("id").asText())) {
            throw new IOException("Mapillary did not return the requested daily target.");
        }
        JsonNode data = imageId == null ? root.path("data") : objectMapper.createArrayNode().add(root);

        if (!data.isArray() || data.size() == 0) {
            return null;
        }

        Exception lastImageError = null;

        // Inspect all returned records.
        // Prefer 2048, then fall back to 1024.
        for (JsonNode imageData : data) {

            String highQualityUrl =
                    imageData.path("thumb_2048_url")
                            .asText("");

            String fallbackUrl =
                    imageData.path("thumb_1024_url")
                            .asText("");

            double[] actualLocation =
                    extractImageLocation(imageData);

            if (actualLocation == null) {
                continue;
            }

            BufferedImage image = null;

            // Try 2048 first.
            // It gets its own 60-second download timeout.
            if (!highQualityUrl.isBlank()) {

                try {

                    image = downloadThumbnail(highQualityUrl);

                } catch (InterruptedException exception) {

                    Thread.currentThread().interrupt();

                    throw exception;

                } catch (Exception exception) {

                    lastImageError = exception;
                }
            }

            // If 2048 is unavailable or fails after its
            // longer timeout, try 1024.
            if (image == null
                    && !fallbackUrl.isBlank()
                    && !fallbackUrl.equals(highQualityUrl)) {

                try {

                    image = downloadThumbnail(fallbackUrl);

                } catch (InterruptedException exception) {

                    Thread.currentThread().interrupt();

                    throw exception;

                } catch (Exception exception) {

                    lastImageError = exception;
                }
            }

            // Try the next image record if neither rendition works.
            if (image == null) {
                continue;
            }

            // Coordinates are stored only after a successful download.
            imageLocation = actualLocation;

            return image;
        }

        if (lastImageError != null) {

            throw new IOException(
                    "Mapillary returned image records, but their "
                            + "thumbnails could not be downloaded.",
                    lastImageError
            );
        }

        return null;
    }

    // --------------------------------------------------
    // DOWNLOAD THUMBNAIL
    // --------------------------------------------------

    private BufferedImage downloadThumbnail(
            String thumbnailUrl) throws Exception {

        HttpRequest imageRequest =
                HttpRequest.newBuilder()
                        .uri(URI.create(thumbnailUrl))
                        .timeout(THUMBNAIL_TIMEOUT)
                        .header("Accept", "image/*")
                        .GET()
                        .build();

        HttpResponse<byte[]> imageResponse =
                httpClient.send(
                        imageRequest,
                        HttpResponse.BodyHandlers.ofByteArray()
                );

        if (imageResponse.statusCode() != 200) {

            throw new IOException(
                    "Thumbnail download returned HTTP "
                            + imageResponse.statusCode()
            );
        }

        try (
                ByteArrayInputStream input =
                        new ByteArrayInputStream(
                                imageResponse.body()
                        )
        ) {

            BufferedImage image = ImageIO.read(input);

            if (image == null) {

                throw new IOException(
                        "Mapillary returned data that could not "
                                + "be decoded as an image."
                );
            }

            return image;
        }
    }

    // --------------------------------------------------
    // EXTRACT ACTUAL IMAGE LOCATION
    // --------------------------------------------------

    private double[] extractImageLocation(
            JsonNode imageData) {

        JsonNode coordinates =
                imageData.path("computed_geometry")
                        .path("coordinates");

        if (!validGeoJsonCoordinates(coordinates)) {

            coordinates =
                    imageData.path("geometry")
                            .path("coordinates");
        }

        if (!validGeoJsonCoordinates(coordinates)) {
            return null;
        }

        // GeoJSON order:
        // [longitude, latitude]
        //
        // Game order:
        // [latitude, longitude]

        double longitude =
                coordinates.get(0).asDouble();

        double latitude =
                coordinates.get(1).asDouble();

        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90.0
                || latitude > 90.0
                || longitude < -180.0
                || longitude > 180.0) {

            return null;
        }

        return new double[]{
                latitude,
                longitude
        };
    }

    private boolean validGeoJsonCoordinates(
            JsonNode coordinates) {

        return coordinates != null
                && coordinates.isArray()
                && coordinates.size() >= 2
                && coordinates.get(0).isNumber()
                && coordinates.get(1).isNumber();
    }

    // --------------------------------------------------
    // BOUNDING BOX
    // --------------------------------------------------

    private String createBoundingBox(
            double latitude,
            double longitude) {

        double west = Math.max(
                -180.0,
                longitude - BBOX_HALF_SIZE
        );

        double south = Math.max(
                -90.0,
                latitude - BBOX_HALF_SIZE
        );

        double east = Math.min(
                180.0,
                longitude + BBOX_HALF_SIZE
        );

        double north = Math.min(
                90.0,
                latitude + BBOX_HALF_SIZE
        );

        // Mapillary expects:
        // west, south, east, north
        return String.format(
                Locale.US,
                "%.6f,%.6f,%.6f,%.6f",
                west,
                south,
                east,
                north
        );
    }

    // --------------------------------------------------
    // VALIDATE COORDINATES
    // --------------------------------------------------

    private void validateCoordinates(
            double latitude,
            double longitude) {

        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90.0
                || latitude > 90.0
                || longitude < -180.0
                || longitude > 180.0) {

            throw new IllegalArgumentException(
                    "Invalid coordinates: latitude="
                            + latitude
                            + ", longitude="
                            + longitude
            );
        }
    }

    // --------------------------------------------------
    // SHORTEN ERROR RESPONSE
    // --------------------------------------------------

    private String shorten(String body) {

        if (body == null) {
            return "<empty response>";
        }

        String trimmed = body.trim();

        if (trimmed.length() <= 300) {
            return trimmed;
        }

        return trimmed.substring(0, 300) + "...";
    }

    // --------------------------------------------------
    // GET IMAGE LOCATION
    // --------------------------------------------------

    /**
     * Returns [latitude, longitude] for the last
     * successfully downloaded image.
     */
    public double[] getImageLocation() {

        double[] currentLocation = imageLocation;

        if (currentLocation == null) {
            return null;
        }

        return new double[]{
                currentLocation[0],
                currentLocation[1]
        };
    }
}
