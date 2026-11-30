package My_Tests;

import com.example.maps.BoundedZoomWheelListener;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.VirtualEarthTileFactoryInfo;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.junit.jupiter.api.Test;

import java.awt.event.MouseWheelEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoundedZoomWheelListenerTest {

    @Test
    void zoomShouldNotExceedMaximumLevel() {

        JXMapViewer viewer = new JXMapViewer();

        VirtualEarthTileFactoryInfo info =
                new VirtualEarthTileFactoryInfo(
                        VirtualEarthTileFactoryInfo.MAP
                );

        viewer.setTileFactory(
                new DefaultTileFactory(info)
        );

        int maximumZoom = 17;

        viewer.setZoom(maximumZoom);

        BoundedZoomWheelListener listener =
                new BoundedZoomWheelListener(
                        viewer,
                        maximumZoom
                );

        MouseWheelEvent event =
                new MouseWheelEvent(
                        viewer,
                        MouseWheelEvent.MOUSE_WHEEL,
                        System.currentTimeMillis(),
                        0,
                        100,
                        100,
                        0,
                        false,
                        MouseWheelEvent.WHEEL_UNIT_SCROLL,
                        1,
                        1
                );

        listener.mouseWheelMoved(event);

        assertEquals(
                maximumZoom,
                viewer.getZoom()
        );
    }
}
