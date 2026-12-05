package ca.utoronto.csc207.geochallenge.usecases.friends;

import java.util.UUID;

/** Input boundary for viewing, adding, and removing friends. */
public interface ManageFriendsInputBoundary {
  /** Loads the player's friends. */
  void loadFriends(UUID userId);

  /** Adds the player identified by username. */
  void addFriend(AddFriendInputData inputData);

  /** Removes an accepted friend from the player's list. */
  void removeFriend(RemoveFriendInputData inputData);
}
