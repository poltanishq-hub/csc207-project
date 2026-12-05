package ca.utoronto.csc207.geochallenge.usecases.friends;

import java.util.UUID;

/** Input boundary for viewing, adding, and removing friends. */
public interface ManageFriendsInputBoundary {
  /**
   * Loads the player's friends.
   *
   * @param userId ID of the player whose data is being accessed
   */
  void loadFriends(UUID userId);

  /**
   * Adds the player identified by username.
   *
   * @param inputData current player's ID and the friend's exact username
   */
  void addFriend(AddFriendInputData inputData);

  /**
   * Accepts a pending request addressed to this player.
   *
   * @param userId current player
   * @param requestId ID of the pending request
   */
  void acceptRequest(UUID userId, UUID requestId);

  /**
   * Rejects an incoming request or cancels an outgoing one.
   *
   * @param userId current player
   * @param requestId ID of the pending request
   */
  void dismissRequest(UUID userId, UUID requestId);

  /**
   * Removes an accepted friend from the player's list.
   *
   * @param inputData IDs of the two players whose connection will be removed
   */
  void removeFriend(RemoveFriendInputData inputData);
}
