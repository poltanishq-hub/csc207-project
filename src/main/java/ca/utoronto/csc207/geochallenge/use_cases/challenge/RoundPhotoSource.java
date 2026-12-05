package ca.utoronto.csc207.geochallenge.use_cases.challenge;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;

/** A photo and its actual capture position are returned together for one challenge target. */
@FunctionalInterface
public interface RoundPhotoSource {
    Photo load(ChallengeTarget target) throws Exception;

    final class Photo {
        public final byte[] image;
        public final GeoPoint position;

        public Photo(byte[] image, GeoPoint position) {
            this.image = image;
            this.position = position;
        }
    }
}
