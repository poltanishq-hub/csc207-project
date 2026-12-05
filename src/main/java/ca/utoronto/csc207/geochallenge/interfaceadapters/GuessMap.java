package ca.utoronto.csc207.geochallenge.interfaceadapters;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import java.net.URI;

/** Presentation port for the external map used to select and reveal a round's coordinates. */
public interface GuessMap extends AutoCloseable {
  /**
   * Returns the URI of the game's guess map.
   *
   * @return the URI to load in the map browser
   */
  URI page();

  /**
   * Clears the previous guess and prepares the map for the numbered round.
   *
   * @param round one-based round number
   */
  void startRound(int round);

  /**
   * Returns the selected point, or null if the player has not placed a marker.
   *
   * @return the current marker position, or {@code null} before a marker has been placed
   */
  GeoPoint guess();

  /**
   * Locks the guess, reveals the target, and returns the player's final selection.
   *
   * @param target capture coordinates to reveal after the guess is locked
   * @return the locked guess, or {@code null} for an unanswered round
   */
  GeoPoint reveal(GeoPoint target);

  /** Releases the map's resources when the game ends. */
  void close();
}
