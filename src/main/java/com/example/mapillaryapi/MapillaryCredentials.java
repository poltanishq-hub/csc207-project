package com.example.mapillaryapi;

/** Holds the access token configured for Mapillary. */
public class MapillaryCredentials {

  private final String accessToken = System.getenv("MAPILLARY_ACCESS_TOKEN");

  private String getAccessToken() {
    return accessToken;
  }
}
