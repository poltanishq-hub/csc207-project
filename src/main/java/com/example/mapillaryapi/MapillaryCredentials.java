package com.example.mapillaryapi;

/** Holds the access token configured for Mapillary. */
public class MapillaryCredentials {

  /** Reads the Mapillary access token from the environment. */
  public MapillaryCredentials() {}

  private final String accessToken = System.getenv("MAPILLARY_ACCESS_TOKEN");

  private String getAccessToken() {
    return accessToken;
  }
}
