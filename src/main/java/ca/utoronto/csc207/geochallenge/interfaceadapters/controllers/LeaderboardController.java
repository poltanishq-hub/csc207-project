package ca.utoronto.csc207.geochallenge.interfaceadapters.controllers;

import ca.utoronto.csc207.geochallenge.usecases.leaderboard.GetLeaderboardInputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.GetLeaderboardInputData;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.LeaderboardScope;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Translates leaderboard UI actions into use-case input data. */
public final class LeaderboardController {
  private final GetLeaderboardInputBoundary getLeaderboardUseCase;

  /**
   * Connects leaderboard selections to the ranking use case.
   *
   * @param getLeaderboardUseCase use case that retrieves rankings for the requested scope
   */
  public LeaderboardController(GetLeaderboardInputBoundary getLeaderboardUseCase) {
    this.getLeaderboardUseCase =
        Objects.requireNonNull(getLeaderboardUseCase, "Get leaderboard use case is required.");
  }

  /**
   * Requests the global rankings for the given date.
   *
   * @param requesterUserId ID of the player requesting the rankings; required for friends-only
   *     rankings
   * @param date date that identifies the daily challenge
   */
  public void loadGlobalLeaderboard(UUID requesterUserId, LocalDate date) {
    loadLeaderboard(requesterUserId, date, LeaderboardScope.GLOBAL);
  }

  /**
   * Requests the player's friends rankings for the given date.
   *
   * @param requesterUserId ID of the player requesting the rankings; required for friends-only
   *     rankings
   * @param date date that identifies the daily challenge
   */
  public void loadFriendsLeaderboard(UUID requesterUserId, LocalDate date) {
    loadLeaderboard(requesterUserId, date, LeaderboardScope.FRIENDS);
  }

  /**
   * Requests the rankings for the selected date and scope.
   *
   * @param requesterUserId ID of the player requesting the rankings; required for friends-only
   *     rankings
   * @param date date that identifies the daily challenge
   * @param scope selects global or friends-only rankings
   */
  public void loadLeaderboard(UUID requesterUserId, LocalDate date, LeaderboardScope scope) {
    getLeaderboardUseCase.execute(new GetLeaderboardInputData(requesterUserId, date, scope));
  }
}
