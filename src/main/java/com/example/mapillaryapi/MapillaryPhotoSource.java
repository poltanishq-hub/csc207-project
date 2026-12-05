package com.example.mapillaryapi;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Optional adapter for the original Mapillary pipeline. Construct only when selecting Mapillary.
 */
public final class MapillaryPhotoSource implements RoundPhotoSource {
  private final MapillaryServiceImplementation service;

  /** Creates a photo source backed by the configured Mapillary service. */
  public MapillaryPhotoSource() {
    this(new MapillaryServiceImplementation());
  }

  MapillaryPhotoSource(MapillaryServiceImplementation service) {
    this.service = service;
  }

  @Override
  public synchronized Photo load(ChallengeTarget target) throws Exception {
    BufferedImage image =
        service.getImage(target.searchPoint.getLatitude(), target.searchPoint.getLongitude());
    double[] location = service.getImageLocation();
    if (image == null || location == null) {
      throw new IOException("Mapillary image unavailable.");
    }
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ImageIO.write(image, "png", bytes);
    return new Photo(bytes.toByteArray(), new GeoPoint(location[0], location[1]));
  }
}
