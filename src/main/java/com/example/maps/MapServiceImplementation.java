
package com.example.maps;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.VirtualEarthTileFactoryInfo;
import org.jxmapviewer.input.PanMouseInputListener;
import org.jxmapviewer.painter.CompoundPainter;
import org.jxmapviewer.painter.Painter;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.jxmapviewer.viewer.DefaultWaypoint;
import org.jxmapviewer.viewer.GeoPosition;
import org.jxmapviewer.viewer.TileFactoryInfo;
import org.jxmapviewer.viewer.Waypoint;
import org.jxmapviewer.viewer.WaypointPainter;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.HashSet;
import java.util.Set;

public class MapServiceImplementation implements MapService {

    private static final int MAXIMUM_ZOOM_LEVEL = 17;

    // Preserving your original starting map location.
    private static final GeoPosition DEFAULT_POSITION =
            new GeoPosition(-6.305715, 8.924982);

    private JXMapViewer mapViewer;

    private JPanel mapPanel;

    private final Set<Waypoint> waypoints =
            new HashSet<>();

    private WaypointPainter<Waypoint> waypointPainter;

    private DefaultWaypoint userWaypoint;
    private DefaultWaypoint programWaypoint;
    private DefaultWaypoint correctWaypoint;

    private boolean userMarkerEnabled;
    private boolean userMarkerListenerInstalled;

    private double[] userMarker;

    // --------------------------------------------------
    // LOAD MAP
    // --------------------------------------------------

    @Override
    public void loadMap() {

        mapViewer = new JXMapViewer();

        mapViewer.setTileFactory(
                createTileFactory("Virtual Earth")
        );

        mapViewer.setAddressLocation(DEFAULT_POSITION);

        mapViewer.setCenterPosition(DEFAULT_POSITION);

        mapViewer.setZoom(
                getMaximumAllowedZoomLevel()
        );

        mapPanel = new JPanel(
                new BorderLayout()
        );

        mapPanel.add(
                mapViewer,
                BorderLayout.CENTER
        );

        PanMouseInputListener panListener =
                new PanMouseInputListener(mapViewer);

        mapViewer.addMouseListener(panListener);

        mapViewer.addMouseMotionListener(panListener);

        mapViewer.addMouseWheelListener(
                new BoundedZoomWheelListener(
                        mapViewer,
                        getMaximumAllowedZoomLevel()
                )
        );

        waypointPainter = new WaypointPainter<>();

        waypointPainter.setWaypoints(waypoints);

        mapViewer.setOverlayPainter(waypointPainter);
    }

    @Override
    public JPanel getMapPanel() {

        if (mapPanel == null) {
            throw new IllegalStateException(
                    "The map has not been loaded. "
                            + "Call loadMap() first."
            );
        }

        return mapPanel;
    }

    // --------------------------------------------------
    // MAP TYPE
    // --------------------------------------------------

    @Override
    public void setMapType(String mapType) {

        if (mapViewer == null) {
            return;
        }

        GeoPosition currentCenter =
                mapViewer.getCenterPosition();

        int currentZoom =
                mapViewer.getZoom();

        mapViewer.setTileFactory(
                createTileFactory(mapType)
        );

        if (currentCenter != null) {
            mapViewer.setCenterPosition(currentCenter);
        }

        int maximumZoom =
                getMaximumAllowedZoomLevel();

        mapViewer.setZoom(
                Math.min(currentZoom, maximumZoom)
        );

        mapViewer.repaint();
    }

    private DefaultTileFactory createTileFactory(
            String mapType) {

        VirtualEarthTileFactoryInfo.MVEMode mode;

        if ("Hybrid".equalsIgnoreCase(mapType)) {

            mode = VirtualEarthTileFactoryInfo.HYBRID;

        } else if ("Satellite".equalsIgnoreCase(mapType)) {

            mode = VirtualEarthTileFactoryInfo.SATELLITE;

        } else {

            mode = VirtualEarthTileFactoryInfo.MAP;
        }

        TileFactoryInfo info =
                new VirtualEarthTileFactoryInfo(mode);

        return new DefaultTileFactory(info);
    }

    // --------------------------------------------------
    // PROGRAM MARKER
    // --------------------------------------------------

    @Override
    public void addMarker(
            double latitude,
            double longitude) {

        if (mapViewer == null || programWaypoint != null) {
            return;
        }

        programWaypoint = new DefaultWaypoint(
                latitude,
                longitude
        );

        waypoints.add(programWaypoint);

        updateWaypointPainter();
    }

    // --------------------------------------------------
    // USER MARKER
    // --------------------------------------------------

    @Override
    public void enableUserMarker() {

        if (mapViewer == null) {
            throw new IllegalStateException(
                    "Load the map before enabling marker input."
            );
        }

        userMarkerEnabled = true;

        // Install one listener only. Do not add a new listener
        // every time another round starts.
        if (userMarkerListenerInstalled) {
            return;
        }

        userMarkerListenerInstalled = true;

        mapViewer.addMouseListener(
                new MouseAdapter() {

                    @Override
                    public void mouseClicked(MouseEvent event) {

                        if (!SwingUtilities.isLeftMouseButton(event)
                                || !userMarkerEnabled) {

                            return;
                        }

                        GeoPosition clickedPosition =
                                mapViewer.convertPointToGeoPosition(
                                        event.getPoint()
                                );

                        // Remove the previous user marker.
                        if (userWaypoint != null) {

                            waypoints.remove(userWaypoint);
                        }

                        // Save the NEWEST selected coordinates.
                        userMarker = new double[]{
                                clickedPosition.getLatitude(),
                                clickedPosition.getLongitude()
                        };

                        // Create and add the replacement marker.
                        userWaypoint =
                                new DefaultWaypoint(clickedPosition);

                        waypoints.add(userWaypoint);

                        // Repaint using the updated marker set.
                        updateWaypointPainter();
                    }
                }
        );
    }

    @Override
    public void setUserMarkerEnabled(boolean enabled) {

        userMarkerEnabled = enabled;
    }

    @Override
    public double[] getUserMarker() {

        if (userMarker == null) {
            return null;
        }

        // Defensive copy of the latest selected position.
        return new double[]{
                userMarker[0],
                userMarker[1]
        };
    }

    @Override
    public double getLatitude() {

        if (userMarker == null) {
            throw new IllegalStateException(
                    "The user has not placed a marker."
            );
        }

        return userMarker[0];
    }

    @Override
    public double getLongitude() {

        if (userMarker == null) {
            throw new IllegalStateException(
                    "The user has not placed a marker."
            );
        }

        return userMarker[1];
    }

    // --------------------------------------------------
    // SHOW CORRECT LOCATION
    // --------------------------------------------------

    @Override
    public void showCorrectLocation(
            double latitude,
            double longitude) {

        if (mapViewer == null) {
            return;
        }

        GeoPosition correctPosition =
                new GeoPosition(latitude, longitude);

        // Remove any old correct marker before adding a new one.
        if (correctWaypoint != null) {
            waypoints.remove(correctWaypoint);
        }

        correctWaypoint =
                new DefaultWaypoint(correctPosition);

        waypoints.add(correctWaypoint);

        waypointPainter.setWaypoints(waypoints);

        if (userMarker != null) {

            // Use the latest user guess for the result line.
            GeoPosition latestUserPosition =
                    new GeoPosition(
                            userMarker[0],
                            userMarker[1]
                    );

            Painter<JXMapViewer> linePainter =
                    new LinePainter(
                            latestUserPosition,
                            correctPosition
                    );

            mapViewer.setOverlayPainter(
                    new CompoundPainter<JXMapViewer>(
                            waypointPainter,
                            linePainter
                    )
            );

        } else {

            mapViewer.setOverlayPainter(
                    waypointPainter
            );
        }

        mapViewer.repaint();
    }

    // --------------------------------------------------
    // RESET BETWEEN ROUNDS
    // --------------------------------------------------

    @Override
    public void resetMarkers() {

        waypoints.clear();

        userWaypoint = null;
        programWaypoint = null;
        correctWaypoint = null;

        userMarker = null;

        userMarkerEnabled = true;

        if (mapViewer != null) {

            waypointPainter.setWaypoints(waypoints);

            mapViewer.setOverlayPainter(
                    waypointPainter
            );

            mapViewer.setAddressLocation(
                    DEFAULT_POSITION
            );

            mapViewer.setCenterPosition(
                    DEFAULT_POSITION
            );

            mapViewer.setZoom(
                    getMaximumAllowedZoomLevel()
            );

            mapViewer.repaint();
        }
    }

    private int getMaximumAllowedZoomLevel() {

        return Math.min(
                MAXIMUM_ZOOM_LEVEL,
                mapViewer.getTileFactory()
                        .getInfo()
                        .getMaximumZoomLevel()
        );
    }

    private void updateWaypointPainter() {

        waypointPainter.setWaypoints(waypoints);

        mapViewer.setOverlayPainter(
                waypointPainter
        );

        mapViewer.repaint();
    }

    // --------------------------------------------------
    // LINE BETWEEN GUESS AND ACTUAL LOCATION
    // --------------------------------------------------

    private static class LinePainter
            implements Painter<JXMapViewer> {

        private final GeoPosition start;
        private final GeoPosition end;

        private LinePainter(
                GeoPosition start,
                GeoPosition end) {

            this.start = start;
            this.end = end;
        }

        @Override
        public void paint(
                Graphics2D graphics,
                JXMapViewer map,
                int width,
                int height) {

            Point2D startPoint =
                    map.getTileFactory().geoToPixel(
                            start,
                            map.getZoom()
                    );

            Point2D endPoint =
                    map.getTileFactory().geoToPixel(
                            end,
                            map.getZoom()
                    );

            Rectangle viewport =
                    map.getViewportBounds();

            int x1 = (int) Math.round(
                    startPoint.getX() - viewport.x
            );

            int y1 = (int) Math.round(
                    startPoint.getY() - viewport.y
            );

            int x2 = (int) Math.round(
                    endPoint.getX() - viewport.x
            );

            int y2 = (int) Math.round(
                    endPoint.getY() - viewport.y
            );

            Graphics2D copy =
                    (Graphics2D) graphics.create();

            try {

                copy.setColor(Color.RED);

                copy.setStroke(
                        new BasicStroke(
                                3.0f,
                                BasicStroke.CAP_ROUND,
                                BasicStroke.JOIN_ROUND,
                                1.0f,
                                new float[]{8.0f, 8.0f},
                                0.0f
                        )
                );

                copy.drawLine(
                        x1, y1, x2, y2
                );

            } finally {

                copy.dispose();
            }
        }
    }
}
