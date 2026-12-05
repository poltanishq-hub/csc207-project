package ca.utoronto.csc207.geochallenge.usecases.challenge;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;

/** A photo and its actual capture position are returned together for one challenge target. */
@FunctionalInterface
public interface RoundPhotoSource {
  /**
   * Loads a photo and its actual capture location for the requested target.
   *
   * @param target challenge target around which to search for imagery
   * @return encoded image bytes paired with their actual capture coordinates
   * @throws Exception if the source cannot resolve the target or load the photo
   */
  Photo load(ChallengeTarget target) throws Exception;

  /** Image bytes and the capture coordinates used to score the guess. */
  final class Photo {
    /** Encoded image bytes to display for the round. */
    public final byte[] image;

    /** Actual capture coordinates used to score the guess. */
    public final GeoPoint position;

    /** Photo credit to display alongside the image. */
    public final String credit;

    /**
     * Pairs the displayed image with the coordinates used to score it.
     *
     * @param image encoded bytes for the displayed photo
     * @param position coordinates where the image was captured
     */
    public Photo(byte[] image, GeoPoint position) {
      this(image, position, "");
    }

    /**
     * Associates the source attribution with its photo.
     *
     * @param image encoded photo
     * @param position capture coordinates
     * @param credit photographer and provider credit for display
     */
    public Photo(byte[] image, GeoPoint position, String credit) {
      this.credit = credit;
      this.image = image;
      this.position = position;
    }
  }
}
