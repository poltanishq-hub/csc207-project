package ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Presentation state for the account-registration form. */
public final class RegisterViewModel {

  /** Creates a registration model with no initial error. */
  public RegisterViewModel() {}

  /** Property name published when registration feedback changes. */
  public static final String REGISTER_STATE_CHANGED = "registerStateChanged";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private String errorMessage = "";

  /**
   * Returns the error message.
   *
   * @return registration error text, or an empty string when there is no error
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Updates the error message displayed by the view.
   *
   * @param errorMessage explanation suitable for display to the player
   */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage == null ? "" : errorMessage;
  }

  /**
   * Registers a listener for registration feedback.
   *
   * @param listener listener to notify when the presenter publishes new screen state
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Publishes the current registration feedback to the view. */
  public void fireStateChanged() {
    support.firePropertyChange(REGISTER_STATE_CHANGED, null, this);
  }
}
