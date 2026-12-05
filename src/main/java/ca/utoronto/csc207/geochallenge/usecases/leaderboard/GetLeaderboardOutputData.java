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

  /** Carries the ranked entries and their date, scope, and requesting player. */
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

  public LocalDate getChallengeDate() {
    return challengeDate;
  }

  public LeaderboardScope getScope() {
    return scope;
  }

  public List<LeaderboardEntry> getEntries() {
    return entries;
  }

  public UUID getCurrentUserId() {
    return currentUserId;
  }
}
