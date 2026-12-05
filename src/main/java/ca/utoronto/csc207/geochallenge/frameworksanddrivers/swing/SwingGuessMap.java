package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.interfaceadapters.GuessMap;
import java.util.function.Consumer;
import javax.swing.JPanel;

/** A guess map hosted by the desktop round screen. All callbacks run on the Swing event thread. */
public interface SwingGuessMap extends GuessMap {
  /** Availability of the map imagery used to place a guess. */
  enum Status {
    LOADING,
    READY,
    FAILED
  }

  /**
   * Opens the map view on its first use.
   *
   * @param listener receives changes to tile availability
   * @return the component to display in the game window
   */
  JPanel openPanel(Consumer<Status> listener);

  /** Retries loading imagery without clearing the current round or marker. */
  void retry();
}
