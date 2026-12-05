package ca.utoronto.csc207.geochallenge.usecases.leaderboard;

import java.time.LocalDate;
import java.util.UUID;

/** Input data for retrieving either a global or friends-only leaderboard for a challenge date. */
public final class GetLeaderboardInputData {
  private final UUID requesterUserId;
  private final LocalDate challengeDate;
  private final LeaderboardScope scope;

  /**
   * Identifies the date, scope, and player for a leaderboard lookup.
   *
   * @param requesterUserId ID of the player requesting the rankings; required for friends-only
   *     rankings
   * @param challengeDate date that identifies the daily challenge
   * @param scope selects global or friends-only rankings
   */
  public GetLeaderboardInputData(
      UUID requesterUserId, LocalDate challengeDate, LeaderboardScope scope) {
    this.requesterUserId = requesterUserId;
    this.challengeDate = challengeDate;
    this.scope = scope;
  }

  /**
   * Returns the requester user ID.
   *
   * @return ID of the player requesting the leaderboard
   */
  public UUID getRequesterUserId() {
    return requesterUserId;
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
}
