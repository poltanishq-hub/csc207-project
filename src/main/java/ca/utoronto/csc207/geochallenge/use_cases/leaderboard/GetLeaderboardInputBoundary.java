package ca.utoronto.csc207.geochallenge.use_cases.leaderboard;

/** Input boundary for the leaderboard retrieval use case. */
public interface GetLeaderboardInputBoundary {
    void execute(GetLeaderboardInputData inputData);
}
