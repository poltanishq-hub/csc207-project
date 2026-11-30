
package com.example.maps;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.input.ZoomMouseWheelListenerCenter;

import java.awt.event.MouseWheelEvent;

public class BoundedZoomWheelListener
        extends ZoomMouseWheelListenerCenter {

    private final JXMapViewer mapViewer;

    private final int maximumZoomLevel;
    private final int minimumZoomLevel;

    public BoundedZoomWheelListener(
            JXMapViewer mapViewer,
            int maximumZoomLevel) {

        this(
                mapViewer,
                mapViewer.getTileFactory()
                        .getInfo()
                        .getMinimumZoomLevel(),
                maximumZoomLevel
        );
    }

    public BoundedZoomWheelListener(
            JXMapViewer mapViewer,
            int minimumZoomLevel,
            int maximumZoomLevel) {

        super(mapViewer);

        if (minimumZoomLevel > maximumZoomLevel) {
            throw new IllegalArgumentException(
                    "Minimum zoom cannot exceed maximum zoom."
            );
        }

        this.mapViewer = mapViewer;

        this.minimumZoomLevel = minimumZoomLevel;

        this.maximumZoomLevel = maximumZoomLevel;
    }

    @Override
    public void mouseWheelMoved(
            MouseWheelEvent event) {

        int proposedZoom =
                mapViewer.getZoom()
                        + event.getWheelRotation();

        if (proposedZoom < minimumZoomLevel
                || proposedZoom > maximumZoomLevel) {

            return;
        }

        super.mouseWheelMoved(event);
    }
}
