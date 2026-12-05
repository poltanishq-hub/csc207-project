package ca.utoronto.csc207.geochallenge.usecases.leaderboard;

/** Input boundary for the leaderboard retrieval use case. */
public interface GetLeaderboardInputBoundary {
  /** Loads the rankings for the requested scope and date. */
  void execute(GetLeaderboardInputData inputData);
}
