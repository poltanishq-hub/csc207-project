package com.example.maps;

import java.awt.event.MouseWheelEvent;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.input.ZoomMouseWheelListenerCenter;

/** Restricts wheel zoom to the configured map zoom levels. */
public class BoundedZoomWheelListener extends ZoomMouseWheelListenerCenter {

  private final JXMapViewer mapViewer;

  private final int maximumZoomLevel;
  private final int minimumZoomLevel;

  /**
   * Creates a wheel listener with the given maximum zoom level.
   *
   * @param mapViewer map whose wheel zoom is constrained
   * @param maximumZoomLevel largest permitted map zoom level
   */
  public BoundedZoomWheelListener(JXMapViewer mapViewer, int maximumZoomLevel) {

    this(mapViewer, mapViewer.getTileFactory().getInfo().getMinimumZoomLevel(), maximumZoomLevel);
  }

  /**
   * Creates a wheel listener with explicit zoom bounds.
   *
   * @param mapViewer map whose wheel zoom is constrained
   * @param minimumZoomLevel smallest permitted map zoom level
   * @param maximumZoomLevel largest permitted map zoom level
   */
  public BoundedZoomWheelListener(
      JXMapViewer mapViewer, int minimumZoomLevel, int maximumZoomLevel) {

    super(mapViewer);

    if (minimumZoomLevel > maximumZoomLevel) {
      throw new IllegalArgumentException("Minimum zoom cannot exceed maximum zoom.");
    }

    this.mapViewer = mapViewer;

    this.minimumZoomLevel = minimumZoomLevel;

    this.maximumZoomLevel = maximumZoomLevel;
  }

  @Override
  public void mouseWheelMoved(MouseWheelEvent event) {

    int proposedZoom = mapViewer.getZoom() + event.getWheelRotation();

    if (proposedZoom < minimumZoomLevel || proposedZoom > maximumZoomLevel) {

      return;
    }

    super.mouseWheelMoved(event);
  }
}
