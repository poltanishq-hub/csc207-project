package com.example.maps;

/** Creates map services for the Swing game. */
public class MapServiceFactory {

  /** Creates a factory for Swing map services. */
  public MapServiceFactory() {}

  /**
   * Creates a new map service for a game.
   *
   * @return a fresh Swing map service
   */
  public static JxMapService getMapService() {
    return new MapServiceImplementation();
  }
}
