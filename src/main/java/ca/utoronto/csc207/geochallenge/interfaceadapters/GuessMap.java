package ca.utoronto.csc207.geochallenge.interfaceadapters;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import java.net.URI;

/** Presentation port for the external map used to select and reveal a round's coordinates. */
public interface GuessMap extends AutoCloseable {
  /** Returns the URI of the game's guess map. */
  URI page();

  /** Clears the previous guess and prepares the map for the numbered round. */
  void startRound(int round);

  /** Returns the selected point, or null if the player has not placed a marker. */
  GeoPoint guess();

  /** Locks the guess, reveals the target, and returns the player's final selection. */
  GeoPoint reveal(GeoPoint target);

  /** Releases the map's resources when the game ends. */
  void close();
}
