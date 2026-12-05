package ca.utoronto.csc207.geochallenge.usecases.friends;

import java.util.UUID;

/** Input data for adding a friend by exact username. */
public final class AddFriendInputData {
  private final UUID userId;
  private final String friendUsername;

  /**
   * Identifies the sender and the username to which the request should be sent.
   *
   * @param userId ID of the player whose data is being accessed
   * @param friendUsername exact username of the player to add
   */
  public AddFriendInputData(UUID userId, String friendUsername) {
    this.userId = userId;
    this.friendUsername = friendUsername;
  }

  /**
   * Returns the user ID.
   *
   * @return player's stable account ID
   */
  public UUID getUserId() {
    return userId;
  }

  /**
   * Returns the friend username.
   *
   * @return exact username of the player to add
   */
  public String getFriendUsername() {
    return friendUsername;
  }
}
