package ca.utoronto.csc207.geochallenge.interfaceadapters.navigation;

import java.util.Objects;

/**
 * An application navigator whose final Swing destination is supplied during composition.
 *
 * <p>This keeps presenters and views independent from the frame while allowing both to be
 * constructed before the frame that implements {@link AppNavigator} exists.
 */
public final class DelegatingAppNavigator implements AppNavigator {

  /** Creates a navigator that must be connected to a destination before use. */
  public DelegatingAppNavigator() {}

  private AppNavigator delegate;

  /**
   * Connects this adapter to the final navigation implementation exactly once.
   *
   * @param delegate navigator that will handle subsequent screen changes
   */
  public void setDelegate(AppNavigator delegate) {
    if (this.delegate != null) {
      throw new IllegalStateException("Navigation delegate is already configured.");
    }
    this.delegate = Objects.requireNonNull(delegate, "Navigation delegate is required.");
  }

  @Override
  public void show(AppScreen screen) {
    if (delegate == null) {
      throw new IllegalStateException("Navigation delegate has not been configured.");
    }
    delegate.show(screen);
  }
}
