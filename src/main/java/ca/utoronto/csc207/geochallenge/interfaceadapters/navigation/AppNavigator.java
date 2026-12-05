package ca.utoronto.csc207.geochallenge.interfaceadapters.navigation;

/** Adapter boundary for application navigation; Swing implements this in the outer layer. */
public interface AppNavigator {
  /**
   * Displays the requested application screen.
   *
   * @param screen application screen to display
   */
  void show(AppScreen screen);
}
