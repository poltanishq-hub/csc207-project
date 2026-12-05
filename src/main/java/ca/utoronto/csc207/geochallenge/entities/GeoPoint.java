package ca.utoronto.csc207.geochallenge.entities;

/** A latitude/longitude coordinate, independent of UI and external services. */
public final class GeoPoint {
  private final double latitude;
  private final double longitude;

  /**
   * Creates a geographic point from latitude and longitude in degrees.
   *
   * @param latitude latitude in degrees, from -90 to 90
   * @param longitude longitude in degrees, from -180 to 180
   */
  public GeoPoint(double latitude, double longitude) {
    if (!Double.isFinite(latitude) || latitude < -90.0 || latitude > 90.0) {
      throw new IllegalArgumentException("Latitude must be finite and between -90 and 90.");
    }
    if (!Double.isFinite(longitude) || longitude < -180.0 || longitude > 180.0) {
      throw new IllegalArgumentException("Longitude must be finite and between -180 and 180.");
    }
    this.latitude = latitude;
    this.longitude = longitude;
  }

  /**
   * Returns the latitude.
   *
   * @return latitude in degrees
   */
  public double getLatitude() {
    return latitude;
  }

  /**
   * Returns the longitude.
   *
   * @return longitude in degrees
   */
  public double getLongitude() {
    return longitude;
  }

  /**
   * Great-circle distance in kilometres using the Haversine formula.
   *
   * @param other endpoint of the great-circle distance calculation
   * @return great-circle distance to the other point in kilometres
   */
  public double distanceTo(GeoPoint other) {
    double halfLat = Math.toRadians(other.latitude - latitude) / 2;
    double halfLon = Math.toRadians(other.longitude - longitude) / 2;
    double a =
        Math.pow(Math.sin(halfLat), 2)
            + Math.cos(Math.toRadians(latitude))
                * Math.cos(Math.toRadians(other.latitude))
                * Math.pow(Math.sin(halfLon), 2);
    return 6371.0 * 2 * Math.asin(Math.sqrt(Math.min(1.0, a)));
  }
}
