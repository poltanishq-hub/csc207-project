package ca.utoronto.csc207.geochallenge.use_cases.leaderboard;

/** Output boundary implemented by the leaderboard presenter. */
public interface GetLeaderboardOutputBoundary {
    void prepareSuccessView(GetLeaderboardOutputData outputData);

    void prepareFailView(String errorMessage);
}
