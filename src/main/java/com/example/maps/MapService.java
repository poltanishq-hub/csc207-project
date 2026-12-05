package com.example.maps;

import javax.swing.JPanel;

/** Controls map display and marker selection for a location guess. */
public interface MapService {

  /** Initializes the map panel and its interaction handlers. */
  void loadMap();

  /**
   * Returns the Swing panel containing the initialized map.
   *
   * @return Swing component containing the initialized map
   */
  JPanel getMapPanel();

  /**
   * Places the program's marker at the given coordinates.
   *
   * @param latitude latitude in degrees, from -90 to 90
   * @param longitude longitude in degrees, from -180 to 180
   */
  void addMarker(double latitude, double longitude);

  /**
   * Returns the player's selected coordinates in latitude-longitude order.
   *
   * @return latitude and longitude of the selected marker, or {@code null} before selection
   */
  double[] getUserMarker();

  /** Enables selecting a guess by clicking on the map. */
  void enableUserMarker();

  /**
   * Enables or disables updates to the player's marker.
   *
   * @param enabled whether clicks may change the player's marker
   */
  void setUserMarkerEnabled(boolean enabled);

  /**
   * Returns the longitude of the selected marker.
   *
   * @return selected marker's longitude in degrees
   */
  double getLongitude();

  /**
   * Returns the latitude of the selected marker.
   *
   * @return selected marker's latitude in degrees
   */
  double getLatitude();

  /**
   * Displays the target location for comparison with the guess.
   *
   * @param latitude latitude in degrees, from -90 to 90
   * @param longitude longitude in degrees, from -180 to 180
   */
  void showCorrectLocation(double latitude, double longitude);

  /** Clears the round's markers from the map. */
  void resetMarkers();

  /**
   * Switches the tile imagery while retaining the current map position.
   *
   * @param mapType tile imagery name, such as {@code Hybrid} or {@code Satellite}
   */
  void setMapType(String mapType);
}
