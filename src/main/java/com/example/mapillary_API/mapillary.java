package com.example.mapillary_API;

public class mapillary {

    private final String accessToken = System.getenv("MAPILLARY_ACCESS_TOKEN");; // Replace with your actual Mapillary access token

    private String getAccessToken(){
        return accessToken;
    }
}
