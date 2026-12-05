package My_Tests;

import com.example.maps.MapService;
import com.example.maps.MapServiceFactory;
import com.example.maps.MapServiceImplementation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class MapServiceFactoryTest {

    @Test
    void factoryShouldReturnMapServiceImplementation() {

        MapService service =
                MapServiceFactory.getMapService();

        assertNotNull(service);

        assertInstanceOf(
                MapServiceImplementation.class,
                service
        );
    }
}
