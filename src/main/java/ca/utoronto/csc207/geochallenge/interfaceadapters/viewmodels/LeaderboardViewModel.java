package ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels;

import ca.utoronto.csc207.geochallenge.usecases.leaderboard.LeaderboardScope;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Presentation state for the global and friends leaderboard screen. */
public final class LeaderboardViewModel {

  /** Creates an empty leaderboard with the global scope selected. */
  public LeaderboardViewModel() {}

  /** Property name published when the rankings changes. */
  public static final String LEADERBOARD_STATE_CHANGED = "leaderboardStateChanged";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private LeaderboardScope scope = LeaderboardScope.GLOBAL;
  private LocalDate challengeDate;
  private List<LeaderboardRow> rows = Collections.emptyList();
  private String emptyMessage = "";
  private String errorMessage = "";

  /**
   * Returns the scope.
   *
   * @return selected global or friends-only leaderboard
   */
  public LeaderboardScope getScope() {
    return scope;
  }

  /**
   * Updates the scope displayed by the view.
   *
   * @param scope selects global or friends-only rankings
   */
  public void setScope(LeaderboardScope scope) {
    this.scope = scope == null ? LeaderboardScope.GLOBAL : scope;
  }

  /**
   * Returns the challenge date.
   *
   * @return calendar date of the daily challenge
   */
  public LocalDate getChallengeDate() {
    return challengeDate;
  }

  /**
   * Updates the challenge date displayed by the view.
   *
   * @param challengeDate date that identifies the daily challenge
   */
  public void setChallengeDate(LocalDate challengeDate) {
    this.challengeDate = challengeDate;
  }

  /**
   * Returns the rows.
   *
   * @return rows presented in display order
   */
  public List<LeaderboardRow> getRows() {
    return rows;
  }

  /**
   * Updates the rows displayed by the view.
   *
   * @param rows rows presented in display order
   */
  public void setRows(List<LeaderboardRow> rows) {
    this.rows =
        rows == null
            ? Collections.emptyList()
            : Collections.unmodifiableList(new ArrayList<>(rows));
  }

  /**
   * Returns the empty message.
   *
   * @return message displayed when the list contains no entries
   */
  public String getEmptyMessage() {
    return emptyMessage;
  }

  /**
   * Updates the empty message displayed by the view.
   *
   * @param emptyMessage message displayed when the list contains no entries
   */
  public void setEmptyMessage(String emptyMessage) {
    this.emptyMessage = emptyMessage == null ? "" : emptyMessage;
  }

  /**
   * Returns the error message.
   *
   * @return error text to display, or an empty string when there is no error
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
   * Registers a listener for leaderboard updates.
   *
   * @param listener listener to notify when the presenter publishes new screen state
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Notifies listeners after the leaderboard rows and messages are ready. */
  public void fireStateChanged() {
    support.firePropertyChange(LEADERBOARD_STATE_CHANGED, null, this);
  }

  /** Formatted presentation row for a player on the leaderboard, including all 5 round scores. */
  public static final class LeaderboardRow {
    private final int rank;
    private final UUID userId;
    private final String username;
    private final String displayName;
    private final boolean currentUser;
    private final int totalScore;
    private final String completedTime;
    private final List<Integer> roundScores;
    private final List<RoundDetail> roundDetails;

    /**
     * Assembles a player's ranking and round breakdown for display.
     *
     * @param rank one-based position in the leaderboard
     * @param userId ID of the player whose data is being accessed
     * @param username public username that identifies the player
     * @param displayName public name shown to other players
     * @param currentUser whether this row belongs to the signed-in player
     * @param totalScore sum of the points awarded across the five rounds
     * @param completedTime completion time formatted for the leaderboard
     * @param roundScores points awarded in each round, in play order
     * @param roundDetails per-round breakdowns in play order
     */
    public LeaderboardRow(
        int rank,
        UUID userId,
        String username,
        String displayName,
        boolean currentUser,
        int totalScore,
        String completedTime,
        List<Integer> roundScores,
        List<RoundDetail> roundDetails) {
      this.rank = rank;
      this.userId = userId;
      this.username = username;
      this.displayName = displayName;
      this.currentUser = currentUser;
      this.totalScore = totalScore;
      this.completedTime = completedTime;
      this.roundScores = Collections.unmodifiableList(new ArrayList<>(roundScores));
      this.roundDetails = Collections.unmodifiableList(new ArrayList<>(roundDetails));
    }

    /**
     * Returns the rank.
     *
     * @return one-based leaderboard position
     */
    public int getRank() {
      return rank;
    }

    /**
     * Returns the user ID.
     *
     * @return player's stable account ID
     */
    public UUID getUserId() {
      return userId;
    }

    /**
     * Returns the username.
     *
     * @return public username used to identify the player
     */
    public String getUsername() {
      return username;
    }

    /**
     * Returns the display name.
     *
     * @return name shown to other players
     */
    public String getDisplayName() {
      return displayName;
    }

    /**
     * Identifies the signed-in player’s row.
     *
     * @return whether the row represents the signed-in player
     */
    public boolean isCurrentUser() {
      return currentUser;
    }

    /**
     * Returns the total score.
     *
     * @return total points across the five rounds
     */
    public int getTotalScore() {
      return totalScore;
    }

    /**
     * Returns the completed time.
     *
     * @return formatted completion time for the leaderboard
     */
    public String getCompletedTime() {
      return completedTime;
    }

    /**
     * Returns the round scores.
     *
     * @return round points in play order
     */
    public List<Integer> getRoundScores() {
      return roundScores;
    }

    /**
     * Returns the round details.
     *
     * @return per-round details in play order
     */
    public List<RoundDetail> getRoundDetails() {
      return roundDetails;
    }
  }

  /** Formatted per-round detail for inspecting a leaderboard row. */
  public static final class RoundDetail {
    private final int roundNumber;
    private final String locationId;
    private final String distanceText;
    private final int score;

    /**
     * Stores the displayed distance and score for one leaderboard round.
     *
     * @param roundNumber one-based round number
     * @param locationId stable identifier of the target location
     * @param distanceText distance or missed-guess text shown for this round
     * @param score points awarded for the round, from 0 to 5000
     */
    public RoundDetail(int roundNumber, String locationId, String distanceText, int score) {
      this.roundNumber = roundNumber;
      this.locationId = locationId;
      this.distanceText = distanceText;
      this.score = score;
    }

    /**
     * Returns the round number.
     *
     * @return one-based round number
     */
    public int getRoundNumber() {
      return roundNumber;
    }

    /**
     * Returns the location ID.
     *
     * @return identifier of the target location
     */
    public String getLocationId() {
      return locationId;
    }

    /**
     * Returns the distance text.
     *
     * @return formatted distance for this round
     */
    public String getDistanceText() {
      return distanceText;
    }

    /**
     * Returns the score.
     *
     * @return points awarded for the round
     */
    public int getScore() {
      return score;
    }
  }
}
