package ca.utoronto.csc207.geochallenge.use_cases.friends;

import java.util.UUID;

/** Input data for adding a friend by exact username. */
public final class AddFriendInputData {
    private final UUID userId;
    private final String friendUsername;

    public AddFriendInputData(UUID userId, String friendUsername) {
        this.userId = userId;
        this.friendUsername = friendUsername;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFriendUsername() {
        return friendUsername;
    }
}
