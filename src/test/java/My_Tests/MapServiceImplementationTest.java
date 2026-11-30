package My_Tests;

import com.example.maps.MapServiceImplementation;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.viewer.GeoPosition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.lang.reflect.Field;
import java.util.Set;

import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.*;

class MapServiceImplementationTest {

    private MapServiceImplementation mapService;

    private JXMapViewer mapViewer;

    @BeforeEach
    void setUp() throws Exception {

        mapService = new MapServiceImplementation();

        SwingUtilities.invokeAndWait(() -> {

            mapService.loadMap();

            mapService.enableUserMarker();
        });

        Field field =
                MapServiceImplementation.class.getDeclaredField(
                        "mapViewer"
                );

        field.setAccessible(true);

        mapViewer = (JXMapViewer) field.get(mapService);

        SwingUtilities.invokeAndWait(() -> {

            mapViewer.setSize(
                    new Dimension(800, 600)
            );

            mapViewer.doLayout();
        });
    }

    @Test
    void mapShouldLoadSuccessfully() {

        assertNotNull(mapService.getMapPanel());
        assertNotNull(mapViewer);
    }

    @Test
    void markerShouldInitiallyBeNull() {

        assertNull(mapService.getUserMarker());
    }

    @Test
    void clickingMapShouldPlaceUserMarker()
            throws Exception {

        Point point = new Point(400, 300);

        GeoPosition expected =
                clickAndGetExpectedPosition(point);

        double[] actual =
                mapService.getUserMarker();

        assertNotNull(actual);

        assertEquals(
                expected.getLatitude(),
                actual[0],
                0.000001
        );

        assertEquals(
                expected.getLongitude(),
                actual[1],
                0.000001
        );
    }

    @Test
    void secondClickShouldReplacePreviousMarker()
            throws Exception {

        clickAndGetExpectedPosition(
                new Point(350, 250)
        );

        GeoPosition expectedSecond =
                clickAndGetExpectedPosition(
                        new Point(450, 350)
                );

        double[] latestMarker =
                mapService.getUserMarker();

        assertNotNull(latestMarker);

        assertEquals(
                expectedSecond.getLatitude(),
                latestMarker[0],
                0.000001
        );

        assertEquals(
                expectedSecond.getLongitude(),
                latestMarker[1],
                0.000001
        );

        // There should be one user waypoint, not two.
        assertEquals(
                1,
                getWaypointCount()
        );
    }

    @Test
    void disabledMarkerInputShouldIgnoreClicks()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            mapService.setUserMarkerEnabled(false);

            dispatchClick(new Point(400, 300));
        });

        assertNull(mapService.getUserMarker());
    }

    @Test
    void resetMarkersShouldRemoveUserMarker()
            throws Exception {

        clickAndGetExpectedPosition(
                new Point(400, 300)
        );

        assertNotNull(mapService.getUserMarker());

        SwingUtilities.invokeAndWait(
                mapService::resetMarkers
        );

        assertNull(mapService.getUserMarker());

        assertEquals(
                0,
                getWaypointCount()
        );
    }

    @Test
    void mapTypeCanBeChangedWithoutException()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            mapService.setMapType("Hybrid");

            mapService.setMapType("Satellite");

            mapService.setMapType("Virtual Earth");
        });

        assertNotNull(mapService.getMapPanel());
    }

    @Test
    void getLatitudeShouldFailWithoutMarker() {

        assertThrows(
                IllegalStateException.class,
                () -> mapService.getLatitude()
        );
    }

    @Test
    void getLongitudeShouldFailWithoutMarker() {

        assertThrows(
                IllegalStateException.class,
                () -> mapService.getLongitude()
        );
    }

    private GeoPosition clickAndGetExpectedPosition(
            Point point) throws Exception {

        final GeoPosition[] expected =
                new GeoPosition[1];

        SwingUtilities.invokeAndWait(() -> {

            expected[0] =
                    mapViewer.convertPointToGeoPosition(point);

            dispatchClick(point);
        });

        return expected[0];
    }

    private void dispatchClick(Point point) {

        MouseEvent event = new MouseEvent(
                mapViewer,
                MouseEvent.MOUSE_CLICKED,
                System.currentTimeMillis(),
                0,
                point.x,
                point.y,
                1,
                false,
                MouseEvent.BUTTON1
        );

        mapViewer.dispatchEvent(event);
    }

    private int getWaypointCount() throws Exception {

        Field field =
                MapServiceImplementation.class.getDeclaredField(
                        "waypoints"
                );

        field.setAccessible(true);

        Set<?> waypoints =
                (Set<?>) field.get(mapService);

        return waypoints.size();
    }
}
