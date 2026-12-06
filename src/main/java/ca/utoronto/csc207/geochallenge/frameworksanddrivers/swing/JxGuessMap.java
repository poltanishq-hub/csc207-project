package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import com.example.maps.JxMapService;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.viewer.GeoPosition;
import org.jxmapviewer.viewer.Tile;
import org.jxmapviewer.viewer.TileFactory;

/** Connects the original Swing map's markers and tile availability to the round screen. */
public final class JxGuessMap implements SwingGuessMap {
  private final JxMapService service;
  private final JXMapViewer viewer;
  private final Timer tileCheck = new Timer(250, event -> checkTiles());
  private Consumer<Status> listener;
  private Status status;
  private long loadingSince;

  /**
   * Opens the JXMapViewer service and connects its click handler.
   *
   * @param service map service owned by this game
   * @param changed action to enable confirmation after a marker is placed
   */
  public JxGuessMap(JxMapService service, Runnable changed) {
    this.service = service;
    service.loadMap();
    viewer = service.getViewer();
    JLabel credit = new JLabel(viewer.getTileFactory().getInfo().getAttribution());
    credit.setFont(credit.getFont().deriveFont(12f));
    credit.setForeground(AtlasTheme.MUTED);
    credit.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 8, 4, 8));
    service.getMapPanel().add(credit, BorderLayout.SOUTH);
    service.onSelectionChanged(changed);
    service.enableUserMarker();
  }

  @Override
  public JPanel openPanel(Consumer<Status> listener) {
    this.listener = listener;
    retry();
    return service.getMapPanel();
  }

  @Override
  public void startRound(int round) {
    service.resetMarkers();
    if (listener != null) {
      retry();
    }
  }

  @Override
  public GeoPoint guess() {
    double[] marker = service.getUserMarker();
    return marker == null ? null : new GeoPoint(marker[0], marker[1]);
  }

  @Override
  public GeoPoint reveal(GeoPoint target) {
    service.setUserMarkerEnabled(false);
    GeoPoint selected = guess();
    service.showCorrectLocation(target.getLatitude(), target.getLongitude());
    Set<GeoPosition> bounds = new HashSet<>();
    bounds.add(new GeoPosition(target.getLatitude(), target.getLongitude()));
    if (selected != null) {
      bounds.add(new GeoPosition(selected.getLatitude(), selected.getLongitude()));
    }
    viewer.zoomToBestFit(bounds, 0.8);
    return selected;
  }

  @Override
  public void retry() {
    loadingSince = System.nanoTime();
    publish(Status.LOADING);
    viewer.repaint();
    tileCheck.restart();
  }

  private void checkTiles() {
    TileFactory factory = viewer.getTileFactory();
    int zoom = viewer.getZoom();
    Dimension world = factory.getMapSize(zoom);
    Rectangle area = viewer.getViewportBounds();
    int size = factory.getTileSize(zoom);
    if (area.isEmpty()) {
      return;
    }
    boolean ready = true;
    int firstX = Math.max(0, Math.floorDiv(area.x, size));
    int lastX = Math.min(world.width - 1, Math.floorDiv(area.x + area.width - 1, size));
    int firstY = Math.max(0, Math.floorDiv(area.y, size));
    int lastY = Math.min(world.height - 1, Math.floorDiv(area.y + area.height - 1, size));
    for (int x = firstX; x <= lastX; x++) {
      for (int y = firstY; y <= lastY; y++) {
        Tile tile = factory.getTile(x, y, zoom);
        if (tile.loadingFailed()) {
          fail();
          return;
        }
        ready &= tile.isLoaded();
      }
    }
    if (ready) {
      publish(Status.READY);
    } else if (status != Status.LOADING) {
      loadingSince = System.nanoTime();
      publish(Status.LOADING);
    } else if (System.nanoTime() - loadingSince >= TimeUnit.SECONDS.toNanos(15)) {
      fail();
    }
  }

  private void fail() {
    tileCheck.stop();
    publish(Status.FAILED);
  }

  private void publish(Status next) {
    if (next != status) {
      status = next;
      listener.accept(next);
    }
  }

  @Override
  public void close() {
    tileCheck.stop();
    viewer.getTileFactory().dispose();
  }
}
