package ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Display state and notifications shared by the game screen and the round reveal. */
public class RoundViewModel {

  /** Creates an empty reveal with the default next-round caption. */
  public RoundViewModel() {}

  // Event fired when something happens
  /** Property name published when the round reveal changes. */
  public static final String ROUND_CHANGED = "roundChanged";

  public static final String GAME_CHECKED = "gameChecked";
  public static final String PHOTO_LOADED = "photoLoaded";
  public static final String GAME_SAVED = "gameSaved";
  public static final String LOOKUP_FAILED = "lookupFailed";
  public static final String PHOTO_UNAVAILABLE =
      "Photo unavailable. Check your connection and Mapillary access token.";
  public static final String PHOTO_FAILED = "photoFailed";
  public static final String SAVE_FAILED = "saveFailed";

  private boolean finalRound;
  private DailyResult savedResult;
  private byte[] photoBytes;
  private GeoPoint photoLocation;
  private String credit;

  public boolean isFinalRound() {
    return finalRound;
  }

  public void setFinalRound(boolean finalRound) {
    this.finalRound = finalRound;
  }

  public DailyResult getSavedResult() {
    return savedResult;
  }

  public byte[] getPhotoBytes() {
    return photoBytes;
  }

  public GeoPoint getPhotoLocation() {
    return photoLocation;
  }

  public String getCredit() {
    return credit;
  }

  /** Publishes the stored result, or null when the player can start a new game. */
  public void gameChecked(DailyResult result) {
    savedResult = result;
    support.firePropertyChange(GAME_CHECKED, null, this);
  }

  /** Publishes image bytes, capture position, and attribution together. */
  public void photoLoaded(byte[] bytes, GeoPoint position, String attribution) {
    photoBytes = bytes;
    photoLocation = position;
    credit = attribution;
    support.firePropertyChange(PHOTO_LOADED, null, this);
  }

  /** Publishes the durable result that the summary screen can open. */
  public void gameSaved(DailyResult result) {
    savedResult = result;
    support.firePropertyChange(GAME_SAVED, null, this);
  }

  /** Notifies the view which operation can be retried and what to show the player. */
  public void reportFailure(String operation, String message) {
    support.firePropertyChange(operation, null, message);
  }

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  // The data the screen displays (all Strings, already formatted)
  private String roundLabel = ""; // e.g. "Round 2 of 5"
  private String targetName = ""; // e.g. "Eiffel Tower, Paris"
  private String guess = ""; // e.g. "43.65, -79.38"
  private String distance = ""; // e.g. "1,234 km"
  private String points = ""; // e.g. "4,312"
  private String nextButtonText = "Next round"; // or "See final results" on round 5

  // Getters (called by View)
  /**
   * Returns the round label.
   *
   * @return heading identifying the current round
   */
  public String getRoundLabel() {
    return roundLabel;
  }

  /**
   * Returns the target name.
   *
   * @return display name of the target location
   */
  public String getTargetName() {
    return targetName;
  }

  /**
   * Returns the guess.
   *
   * @return formatted coordinates or missed-guess text
   */
  public String getGuess() {
    return guess;
  }

  /**
   * Returns the distance.
   *
   * @return formatted distance or missed-round indicator
   */
  public String getDistance() {
    return distance;
  }

  /**
   * Returns the points.
   *
   * @return points formatted for display
   */
  public String getPoints() {
    return points;
  }

  /**
   * Returns the next button text.
   *
   * @return caption for continuing to the next round or the final results
   */
  public String getNextButtonText() {
    return nextButtonText;
  }

  // Setters (called by Presenter)
  /**
   * Updates the round label displayed by the view.
   *
   * @param roundLabel heading identifying the current round
   */
  public void setRoundLabel(String roundLabel) {
    this.roundLabel = roundLabel;
  }

  /**
   * Updates the target name displayed by the view.
   *
   * @param targetName display name of the target location
   */
  public void setTargetName(String targetName) {
    this.targetName = targetName;
  }

  /**
   * Updates the guess displayed by the view.
   *
   * @param guess formatted coordinates or missed-guess text
   */
  public void setGuess(String guess) {
    this.guess = guess;
  }

  /**
   * Updates the distance displayed by the view.
   *
   * @param distance distance text formatted for display
   */
  public void setDistance(String distance) {
    this.distance = distance;
  }

  /**
   * Updates the points displayed by the view.
   *
   * @param points points formatted for display
   */
  public void setPoints(String points) {
    this.points = points;
  }

  /**
   * Updates the next button text displayed by the view.
   *
   * @param nextButtonText caption for continuing to the next round or the final results
   */
  public void setNextButtonText(String nextButtonText) {
    this.nextButtonText = nextButtonText;
  }

  // Listener Methods
  /**
   * The view calls this once to say "tell me when the data changes".
   *
   * @param listener listener to notify when the presenter publishes new screen state
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** The presenter calls this after setting the fields, so the view refreshes. */
  public void fireRoundChanged() {
    support.firePropertyChange(ROUND_CHANGED, null, this);
  }
}
