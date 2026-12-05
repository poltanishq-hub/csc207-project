package ca.utoronto.csc207.geochallenge.interfaceadapters.controllers;

import ca.utoronto.csc207.geochallenge.usecases.friends.AddFriendInputData;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsInputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.friends.RemoveFriendInputData;
import java.util.Objects;
import java.util.UUID;

/** Translates friends-screen actions into use-case input data. */
public final class FriendsController {
  private final ManageFriendsInputBoundary manageFriendsUseCase;

  /**
   * Connects the Friends screen to the friendship use case.
   *
   * @param manageFriendsUseCase use case for listing and updating friendships
   */
  public FriendsController(ManageFriendsInputBoundary manageFriendsUseCase) {
    this.manageFriendsUseCase =
        Objects.requireNonNull(manageFriendsUseCase, "Manage friends use case is required.");
  }

  /**
   * Requests the player's friends list.
   *
   * @param userId ID of the player whose data is being accessed
   */
  public void loadFriends(UUID userId) {
    manageFriendsUseCase.loadFriends(userId);
  }

  /**
   * Adds the player identified by username.
   *
   * @param userId ID of the player whose data is being accessed
   * @param friendUsername exact username of the player to add
   */
  public void addFriend(UUID userId, String friendUsername) {
    manageFriendsUseCase.addFriend(new AddFriendInputData(userId, friendUsername));
  }

  /**
   * Accepts a pending request addressed to this player.
   *
   * @param userId current player
   * @param requestId ID of the pending request
   */
  public void acceptRequest(UUID userId, UUID requestId) {
    manageFriendsUseCase.acceptRequest(userId, requestId);
  }

  /**
   * Rejects an incoming request or cancels an outgoing one.
   *
   * @param userId current player
   * @param requestId ID of the pending request
   */
  public void dismissRequest(UUID userId, UUID requestId) {
    manageFriendsUseCase.dismissRequest(userId, requestId);
  }

  /**
   * Removes the accepted friendship between the two players.
   *
   * @param userId ID of the player whose data is being accessed
   * @param friendId ID of the other player in the friendship
   */
  public void removeFriend(UUID userId, UUID friendId) {
    manageFriendsUseCase.removeFriend(new RemoveFriendInputData(userId, friendId));
  }
}
