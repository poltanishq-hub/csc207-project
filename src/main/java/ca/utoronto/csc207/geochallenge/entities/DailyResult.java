package ca.utoronto.csc207.geochallenge.entities;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A completed 5-round daily challenge result for a single player on a specific date.
 *
 * <p>Enforces core domain invariants: exactly 5 rounds, matching total score sum, and valid score
 * bounds.
 */
public final class DailyResult {
  private final UUID id;
  private final UUID userId;
  private final LocalDate challengeDate;
  private final List<RoundResult> roundResults;
  private final int totalScore;
  private final Instant completedAt;

  /**
   * Creates a completed result after checking its five rounds and total score.
   *
   * @param id saved result ID, or {@code null} to generate a new UUID
   * @param userId ID of the player whose data is being accessed
   * @param challengeDate date that identifies the daily challenge
   * @param roundResults five round outcomes in play order
   * @param totalScore sum of the points awarded across the five rounds
   * @param completedAt instant when the player finished the challenge
   */
  public DailyResult(
      UUID id,
      UUID userId,
      LocalDate challengeDate,
      List<RoundResult> roundResults,
      int totalScore,
      Instant completedAt) {
    this.id = id != null ? id : UUID.randomUUID();
    this.userId = Objects.requireNonNull(userId, "User ID is required.");
    this.challengeDate = Objects.requireNonNull(challengeDate, "Challenge date is required.");
    this.completedAt = Objects.requireNonNull(completedAt, "Completion timestamp is required.");

    if (roundResults == null || roundResults.size() != 5) {
      throw new IllegalArgumentException("Daily challenge must contain exactly 5 round results.");
    }

    int calculatedTotal = 0;
    for (int i = 0; i < 5; i++) {
      RoundResult r = roundResults.get(i);
      if (r == null) {
        throw new IllegalArgumentException("Round results cannot contain null entries.");
      }
      if (r.getRoundNumber() != i + 1) {
        throw new IllegalArgumentException("Rounds must be ordered 1 through 5.");
      }
      calculatedTotal += r.getScore();
    }

    if (totalScore < 0 || totalScore > 25000) {
      throw new IllegalArgumentException("Total score must be between 0 and 25000.");
    }
    if (totalScore != calculatedTotal) {
      throw new IllegalArgumentException(
          "Total score ("
              + totalScore
              + ") does not equal sum of round scores ("
              + calculatedTotal
              + ").");
    }

    this.totalScore = totalScore;
    this.roundResults = Collections.unmodifiableList(new ArrayList<>(roundResults));
  }

  /**
   * Returns the id.
   *
   * @return identifier of this saved result
   */
  public UUID getId() {
    return id;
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
   * Returns the challenge date.
   *
   * @return calendar date of the daily challenge
   */
  public LocalDate getChallengeDate() {
    return challengeDate;
  }

  /**
   * Returns the round results.
   *
   * @return round outcomes in play order
   */
  public List<RoundResult> getRoundResults() {
    return roundResults;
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

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof DailyResult)) {
      return false;
    }
    DailyResult that = (DailyResult) o;
    return totalScore == that.totalScore
        && id.equals(that.id)
        && userId.equals(that.userId)
        && challengeDate.equals(that.challengeDate)
        && roundResults.equals(that.roundResults)
        && completedAt.equals(that.completedAt);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, userId, challengeDate, roundResults, totalScore, completedAt);
  }
}
