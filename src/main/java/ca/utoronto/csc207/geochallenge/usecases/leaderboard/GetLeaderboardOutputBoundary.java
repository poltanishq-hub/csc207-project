package ca.utoronto.csc207.geochallenge.usecases.leaderboard;

/** Output boundary implemented by the leaderboard presenter. */
public interface GetLeaderboardOutputBoundary {
  /**
   * Presents the ranked entries for the selected leaderboard.
   *
   * @param outputData rankings for the selected date and scope
   */
  void prepareSuccessView(GetLeaderboardOutputData outputData);

  /**
   * Presents a leaderboard lookup failure.
   *
   * @param errorMessage explanation suitable for display to the player
   */
  void prepareFailView(String errorMessage);
}
