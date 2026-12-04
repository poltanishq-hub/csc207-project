package ca.utoronto.csc207.geochallenge.use_cases.leaderboard;

import java.time.LocalDate;
import java.util.UUID;

/** Input data for retrieving either a global or friends-only leaderboard for a challenge date. */
public final class GetLeaderboardInputData {
    private final UUID requesterUserId;
    private final LocalDate challengeDate;
    private final LeaderboardScope scope;

    public GetLeaderboardInputData(UUID requesterUserId, LocalDate challengeDate, LeaderboardScope scope) {
        this.requesterUserId = requesterUserId;
        this.challengeDate = challengeDate;
        this.scope = scope;
    }

    public UUID getRequesterUserId() {
        return requesterUserId;
    }

    public LocalDate getChallengeDate() {
        return challengeDate;
    }

    public LeaderboardScope getScope() {
        return scope;
    }
}
