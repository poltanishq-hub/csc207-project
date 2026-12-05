package ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Presentation state for the login form. */
public final class LoginViewModel {

  /** Creates a sign-in model with no initial error. */
  public LoginViewModel() {}

  /** Property name published when sign-in feedback changes. */
  public static final String LOGIN_STATE_CHANGED = "loginStateChanged";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private String errorMessage = "";

  /**
   * Returns the error message.
   *
   * @return sign-in error text, or an empty string when there is no error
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
   * Registers a listener for login feedback.
   *
   * @param listener listener to notify when the presenter publishes new screen state
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Publishes the current login feedback to the view. */
  public void fireStateChanged() {
    support.firePropertyChange(LOGIN_STATE_CHANGED, null, this);
  }
}
