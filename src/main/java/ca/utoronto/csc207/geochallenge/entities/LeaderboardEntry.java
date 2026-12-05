package ca.utoronto.csc207.geochallenge.entities;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A single player's ranked standing on a daily leaderboard.
 *
 * <p>Immutable view model/domain entity used for displaying global and friend rankings. Contains
 * both high-level summary info and detailed access to the full DailyResult and its 5 RoundResults.
 */
public final class LeaderboardEntry {
  private final int rank;
  private final UUID userId;
  private final String username;
  private final String displayName;
  private final int totalScore;
  private final Instant completedAt;
  private final DailyResult dailyResult;

  /**
   * Creates a ranked entry and validates its summary against the daily result.
   *
   * @param rank one-based position in the leaderboard
   * @param userId ID of the player whose data is being accessed
   * @param username public username that identifies the player
   * @param displayName public name shown to other players
   * @param totalScore sum of the points awarded across the five rounds
   * @param completedAt instant when the player finished the challenge
   * @param dailyResult completed challenge with its round breakdown
   */
  public LeaderboardEntry(
      int rank,
      UUID userId,
      String username,
      String displayName,
      int totalScore,
      Instant completedAt,
      DailyResult dailyResult) {
    if (rank < 1) {
      throw new IllegalArgumentException("Rank must be positive.");
    }
    this.rank = rank;
    this.userId = Objects.requireNonNull(userId, "User ID is required.");
    this.username = requireNonBlank(username, "Username is required.");
    this.displayName = requireNonBlank(displayName, "Display name is required.");
    if (totalScore < 0 || totalScore > 25000) {
      throw new IllegalArgumentException("Total score must be between 0 and 25000.");
    }
    this.totalScore = totalScore;
    this.completedAt = Objects.requireNonNull(completedAt, "Completion timestamp is required.");
    this.dailyResult = Objects.requireNonNull(dailyResult, "Daily result is required.");

    if (!dailyResult.getUserId().equals(userId)) {
      throw new IllegalArgumentException("User ID must match daily result user ID.");
    }
    if (dailyResult.getTotalScore() != totalScore) {
      throw new IllegalArgumentException("Total score must match daily result total score.");
    }
  }

  /**
   * Derives the ranked player's ID, total score, and completion time from the result.
   *
   * @param rank one-based position in the leaderboard
   * @param username public username that identifies the player
   * @param displayName public name shown to other players
   * @param dailyResult completed challenge with its round breakdown
   */
  public LeaderboardEntry(int rank, String username, String displayName, DailyResult dailyResult) {
    this(
        rank,
        Objects.requireNonNull(dailyResult, "Daily result is required.").getUserId(),
        username,
        displayName,
        dailyResult.getTotalScore(),
        dailyResult.getCompletedAt(),
        dailyResult);
  }

  private static String requireNonBlank(String value, String message) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalArgumentException(message);
    }
    return value.trim();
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
   * Returns the total score.
   *
   * @return total points across the five rounds
   */
  public int getTotalScore() {
    return totalScore;
  }

  /**
   * Returns the completed at.
   *
   * @return instant the player completed the challenge
   */
  public Instant getCompletedAt() {
    return completedAt;
  }

  /**
   * Returns the daily result.
   *
   * @return completed challenge with its individual round results
   */
  public DailyResult getDailyResult() {
    return dailyResult;
  }

  /**
   * Returns the round results.
   *
   * @return round outcomes in play order
   */
  public List<RoundResult> getRoundResults() {
    return dailyResult.getRoundResults();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof LeaderboardEntry)) {
      return false;
    }
    LeaderboardEntry that = (LeaderboardEntry) o;
    return rank == that.rank
        && totalScore == that.totalScore
        && userId.equals(that.userId)
        && username.equals(that.username)
        && displayName.equals(that.displayName)
        && completedAt.equals(that.completedAt)
        && dailyResult.equals(that.dailyResult);
  }

  @Override
  public int hashCode() {
    return Objects.hash(rank, userId, username, displayName, totalScore, completedAt, dailyResult);
  }
}
