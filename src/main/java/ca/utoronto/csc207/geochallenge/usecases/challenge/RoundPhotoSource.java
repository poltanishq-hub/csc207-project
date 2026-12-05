package ca.utoronto.csc207.geochallenge.usecases.challenge;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;

/** A photo and its actual capture position are returned together for one challenge target. */
@FunctionalInterface
public interface RoundPhotoSource {
  /** Loads a photo and its actual capture location for the requested target. */
  Photo load(ChallengeTarget target) throws Exception;

  /** Image bytes and the capture coordinates used to score the guess. */
  final class Photo {
    public final byte[] image;
    public final GeoPoint position;

    public Photo(byte[] image, GeoPoint position) {
      this.image = image;
      this.position = position;
    }
  }
}
