package ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * The view model for the final summary screen - Stores the text itll display. Presenter fills it in
 * w/ setters, View reads from it w/ getters
 */
public class ResultViewModel {

  /** Creates the initial summary state before a daily result is presented. */
  public ResultViewModel() {}

  // Event that is called when something changes. View listens for it
  /** Property name published when the final summary changes. */
  public static final String RESULT_CHANGED = "resultChanged";

  // PropertyChangeSupport is a built-in Java helper that keeps a list of
  // listeners (our view) and notifies them when we tell it to.
  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  // Data displayed on screen
  private String totalScore = "";
  private String maxScore = "25000";
  private String date = "";
  private List<RoundRow> rows = new ArrayList<>(); // one row per round

  // Error info for when saving result fails
  private boolean saveFailed = false;
  private String message = ""; // text user will see

  // Getters (called by the view)
  /**
   * Returns the total score.
   *
   * @return daily point total formatted for display
   */
  public String getTotalScore() {
    return totalScore;
  }

  /**
   * Returns the max score.
   *
   * @return maximum possible daily score formatted for display
   */
  public String getMaxScore() {
    return maxScore;
  }

  /**
   * Returns the date.
   *
   * @return challenge date formatted for display
   */
  public String getDate() {
    return date;
  }

  /**
   * Returns the rows.
   *
   * @return rows presented in display order
   */
  public List<RoundRow> getRows() {
    return rows;
  }

  /**
   * Indicates whether the last save failed.
   *
   * @return whether saving the completed result failed
   */
  public boolean isSaveFailed() {
    return saveFailed;
  }

  /**
   * Returns the message.
   *
   * @return feedback shown alongside the final result
   */
  public String getMessage() {
    return message;
  }

  // Setters (called by the presenter)
  /**
   * Updates the total score displayed by the view.
   *
   * @param totalScore daily score formatted for display
   */
  public void setTotalScore(String totalScore) {
    this.totalScore = totalScore;
  }

  /**
   * Updates the max score displayed by the view.
   *
   * @param maxScore maximum possible daily score formatted for display
   */
  public void setMaxScore(String maxScore) {
    this.maxScore = maxScore;
  }

  /**
   * Updates the date displayed by the view.
   *
   * @param date challenge date formatted for display
   */
  public void setDate(String date) {
    this.date = date;
  }

  /**
   * Updates the rows displayed by the view.
   *
   * @param rows rows presented in display order
   */
  public void setRows(List<RoundRow> rows) {
    this.rows = rows;
  }

  /**
   * Updates the save failed displayed by the view.
   *
   * @param saveFailed whether saving the completed result failed
   */
  public void setSaveFailed(boolean saveFailed) {
    this.saveFailed = saveFailed;
  }

  /**
   * Updates the message displayed by the view.
   *
   * @param message explanation of the data access failure
   */
  public void setMessage(String message) {
    this.message = message;
  }

  // Listeners

  /**
   * Called by View to check for changes.
   *
   * @param listener listener to notify when the presenter publishes new screen state
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Called by Presenter to tell View to refresh itself. */
  public void fireResultChanged() {
    support.firePropertyChange(RESULT_CHANGED, null, this);
  }

  // Formatting for a row on the breakdown table (like e.g. info for round 1)

  /** Stores all the text info for one round. */
  public static class RoundRow {
    private final int roundNumber;
    private final String targetName; // e.g. "AGO, Toronto"
    private final String guess;
    private final String distance;
    private final String points;

    /**
     * Stores the formatted cells for one round in the results table.
     *
     * @param roundNumber one-based round number
     * @param targetName display name of the target location
     * @param guess formatted coordinates or missed-guess text
     * @param distance distance text formatted for display
     * @param points points formatted for display
     */
    public RoundRow(
        int roundNumber, String targetName, String guess, String distance, String points) {
      this.roundNumber = roundNumber;
      this.targetName = targetName;
      this.guess = guess;
      this.distance = distance;
      this.points = points;
    }

    // All the methods called by View after Presenter sets rows with SetRows
    /**
     * Returns the round number.
     *
     * @return one-based round number
     */
    public int getRoundNumber() {
      return roundNumber;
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
  }
}
