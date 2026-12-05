package ca.utoronto.csc207.geochallenge.usecases.leaderboard;

import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Output data returned by {@link GetLeaderboardInteractor} to its presenter. */
public final class GetLeaderboardOutputData {
  private final LocalDate challengeDate;
  private final LeaderboardScope scope;
  private final List<LeaderboardEntry> entries;
  private final UUID currentUserId;

  /**
   * Carries the ranked entries and their date, scope, and requesting player.
   *
   * @param challengeDate date that identifies the daily challenge
   * @param scope selects global or friends-only rankings
   * @param entries ranked entries to present in display order
   * @param currentUserId ID used to identify the signed-in player's leaderboard row
   */
  public GetLeaderboardOutputData(
      LocalDate challengeDate,
      LeaderboardScope scope,
      List<LeaderboardEntry> entries,
      UUID currentUserId) {
    this.challengeDate = Objects.requireNonNull(challengeDate, "Challenge date is required.");
    this.scope = Objects.requireNonNull(scope, "Leaderboard scope is required.");
    Objects.requireNonNull(entries, "Entries list is required.");
    this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
    this.currentUserId = currentUserId;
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
   * Returns the scope.
   *
   * @return selected global or friends-only leaderboard
   */
  public LeaderboardScope getScope() {
    return scope;
  }

  /**
   * Returns the entries.
   *
   * @return ranked players in presentation order
   */
  public List<LeaderboardEntry> getEntries() {
    return entries;
  }

  /**
   * Returns the current user ID.
   *
   * @return ID used to highlight the signed-in player's leaderboard row
   */
  public UUID getCurrentUserId() {
    return currentUserId;
  }
}
