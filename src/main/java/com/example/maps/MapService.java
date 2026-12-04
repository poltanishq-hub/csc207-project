
package com.example.maps;

import javax.swing.JPanel;

public interface MapService {

    void loadMap();

    JPanel getMapPanel();

    void addMarker(
            double latitude,
            double longitude
    );

    double[] getUserMarker();

    void enableUserMarker();

    void setUserMarkerEnabled(boolean enabled);

    double getLongitude();

    double getLatitude();

    void showCorrectLocation(
            double latitude,
            double longitude
    );

    void resetMarkers();

    void setMapType(String mapType);
}
