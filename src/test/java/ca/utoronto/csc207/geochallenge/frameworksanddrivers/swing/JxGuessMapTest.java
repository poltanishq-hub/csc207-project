package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.await;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.components;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import com.example.maps.JxMapService;
import com.example.maps.MapServiceFactory;
import java.awt.Dimension;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.VirtualEarthTileFactoryInfo;
import org.jxmapviewer.viewer.DefaultTileFactory;

class JxGuessMapTest {
  @TempDir Path tiles;

  @Test
  void tileRetryPreservesMarkerAndRevealLocksTheScoredPoint() throws Exception {
    Path tile = tiles.resolve("tile.png");
    AtomicInteger changes = new AtomicInteger();
    AtomicReference<SwingGuessMap.Status> status = new AtomicReference<>();
    JxMapService service = MapServiceFactory.getMapService();
    JxGuessMap map = onEdt(() -> new JxGuessMap(service, changes::incrementAndGet));
    try {
      final JXMapViewer viewer =
          onEdt(
              () -> {
                map.startRound(1);
                JXMapViewer widget =
                    components(map.openPanel(status::set), JXMapViewer.class).get(0);
                assertSame(service.getViewer(), widget);
                widget.setTileFactory(
                    new DefaultTileFactory(
                        new VirtualEarthTileFactoryInfo(VirtualEarthTileFactoryInfo.MAP) {
                          @Override
                          public String getTileUrl(int x, int y, int zoom) {
                            return tile.toUri().toString();
                          }
                        }));
                widget.setSize(new Dimension(480, 320));
                map.startRound(1);
                click(widget, 245);
                return widget;
              });
      GeoPoint selected = onEdt(map::guess);
      assertNotNull(selected);
      await("missing tile failure", () -> status.get() == SwingGuessMap.Status.FAILED);
      ImageIO.write(new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB), "png", tile.toFile());
      onEdt(
          () -> {
            map.retry();
            return null;
          });
      await("same viewport ready", () -> status.get() == SwingGuessMap.Status.READY);
      onEdt(
          () -> {
            GeoPoint locked = map.reveal(new GeoPoint(43, -79));
            assertEquals(selected.getLatitude(), locked.getLatitude());
            assertEquals(selected.getLongitude(), locked.getLongitude());
            click(viewer, 260);
            assertEquals(1, changes.get());
            map.startRound(2);
            assertNull(map.guess());
            click(viewer, 250);
            assertEquals(2, changes.get());
            return null;
          });
    } finally {
      onEdt(
          () -> {
            map.close();
            return null;
          });
    }
  }

  private static void click(JXMapViewer viewer, int x) {
    viewer.dispatchEvent(
        new MouseEvent(
            viewer, MouseEvent.MOUSE_CLICKED, 0, 0, x, 160, 1, false, MouseEvent.BUTTON1));
  }
}
