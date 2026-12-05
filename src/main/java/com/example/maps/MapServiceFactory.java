package com.example.maps;

/** Creates map services for the Swing game. */
public class MapServiceFactory {
  public static MapService getMapService() {
    return new MapServiceImplementation();
  }
}
