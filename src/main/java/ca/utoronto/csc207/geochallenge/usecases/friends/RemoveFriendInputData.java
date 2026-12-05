package ca.utoronto.csc207.geochallenge.usecases.friends;

import java.util.UUID;

/** Input data for removing an existing friend connection. */
public final class RemoveFriendInputData {
  private final UUID userId;
  private final UUID friendId;

  /**
   * Identifies the player and the accepted friend to remove.
   *
   * @param userId ID of the player whose data is being accessed
   * @param friendId ID of the other player in the friendship
   */
  public RemoveFriendInputData(UUID userId, UUID friendId) {
    this.userId = userId;
    this.friendId = friendId;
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
   * Returns the friend id.
   *
   * @return ID of the other player in the friendship
   */
  public UUID getFriendId() {
    return friendId;
  }
}
