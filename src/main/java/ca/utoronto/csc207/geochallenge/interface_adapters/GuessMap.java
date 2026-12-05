package ca.utoronto.csc207.geochallenge.interface_adapters;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import java.net.URI;

/** Presentation port for the external map used to select and reveal a round's coordinates. */
public interface GuessMap extends AutoCloseable {
    URI page();
    void startRound(int round);
    GeoPoint guess();
    GeoPoint reveal(GeoPoint target);
    void close();
}
