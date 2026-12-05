package ca.utoronto.csc207.geochallenge.usecases.friends;

import java.util.UUID;

/** Input data for removing an existing friend connection. */
public final class RemoveFriendInputData {
  private final UUID userId;
  private final UUID friendId;

  /** Identifies the player and the accepted friend to remove. */
  public RemoveFriendInputData(UUID userId, UUID friendId) {
    this.userId = userId;
    this.friendId = friendId;
  }

  public UUID getUserId() {
    return userId;
  }

  public UUID getFriendId() {
    return friendId;
  }
}
