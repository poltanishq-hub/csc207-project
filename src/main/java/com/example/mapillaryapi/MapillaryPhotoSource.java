package com.example.mapillaryapi;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import javax.imageio.ImageIO;

/** Adapts Mapillary image retrieval to the daily game’s photo source. */
public final class MapillaryPhotoSource implements RoundPhotoSource {
  // Bind each existing daily target to one photo so all players and retries see the same clue.
  private static final Map<String, String> IMAGES =
      Map.ofEntries(
          Map.entry("toronto-university", "287086069813893"),
          Map.entry("london-whitehall", "521964592302217"),
          Map.entry("paris-rivoli", "951130782317303"),
          Map.entry("nyc-broadway", "113867570787321"),
          Map.entry("tokyo-shibuya", "1243618173191333"),
          Map.entry("sydney-george", "1276826442731935"),
          Map.entry("berlin-linden", "1000207604809922"),
          Map.entry("sf-lombard", "1001196880592335"),
          Map.entry("madrid-alcala", "498239711465517"),
          Map.entry("dublin-oconnell", "213207590308957"),
          Map.entry("chicago-michigan", "4621547657861789"),
          Map.entry("vancouver-burrard", "1183286118785791"));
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
    String imageId = IMAGES.get(target.id);
    if (imageId == null) {
      throw new IOException("No Mapillary photo configured for target " + target.id);
    }
    BufferedImage image = service.getImage(imageId);
    double[] location = service.getImageLocation();
    if (image == null || location == null) {
      throw new IOException("Mapillary image unavailable.");
    }
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ImageIO.write(image, "png", bytes);
    String photographer = service.photographer();
    String credit = (photographer.isBlank() ? "" : photographer + " · ") + "Mapillary · CC BY-SA";
    return new Photo(bytes.toByteArray(), new GeoPoint(location[0], location[1]), credit);
  }
}
