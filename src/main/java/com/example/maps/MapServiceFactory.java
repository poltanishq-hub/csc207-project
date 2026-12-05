package com.example.maps;

public class MapServiceFactory {
    public static MapService getMapService() {
        return new MapServiceImplementation();
    }
}
