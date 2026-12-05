package ca.utoronto.csc207.geochallenge.usecases.friends;

import java.util.UUID;

/** Input data for adding a friend by exact username. */
public final class AddFriendInputData {
  private final UUID userId;
  private final String friendUsername;

  /** Identifies the sender and the username to which the request should be sent. */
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
