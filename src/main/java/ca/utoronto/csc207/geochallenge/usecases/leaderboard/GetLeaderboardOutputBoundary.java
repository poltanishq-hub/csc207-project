package ca.utoronto.csc207.geochallenge.usecases.leaderboard;

/** Output boundary implemented by the leaderboard presenter. */
public interface GetLeaderboardOutputBoundary {
  /** Presents the ranked entries for the selected leaderboard. */
  void prepareSuccessView(GetLeaderboardOutputData outputData);

  /** Presents a leaderboard lookup failure. */
  void prepareFailView(String errorMessage);
}
