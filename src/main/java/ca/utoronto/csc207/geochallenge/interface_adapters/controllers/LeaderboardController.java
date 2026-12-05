package ca.utoronto.csc207.geochallenge.interface_adapters.controllers;

import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.GetLeaderboardInputBoundary;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.GetLeaderboardInputData;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.LeaderboardScope;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Translates leaderboard UI actions into use-case input data. */
public final class LeaderboardController {
    private final GetLeaderboardInputBoundary getLeaderboardUseCase;

    public LeaderboardController(GetLeaderboardInputBoundary getLeaderboardUseCase) {
        this.getLeaderboardUseCase = Objects.requireNonNull(
                getLeaderboardUseCase, "Get leaderboard use case is required.");
    }

    public void loadGlobalLeaderboard(UUID requesterUserId, LocalDate date) {
        loadLeaderboard(requesterUserId, date, LeaderboardScope.GLOBAL);
    }

    public void loadFriendsLeaderboard(UUID requesterUserId, LocalDate date) {
        loadLeaderboard(requesterUserId, date, LeaderboardScope.FRIENDS);
    }

    public void loadLeaderboard(UUID requesterUserId, LocalDate date, LeaderboardScope scope) {
        getLeaderboardUseCase.execute(new GetLeaderboardInputData(requesterUserId, date, scope));
    }
}
