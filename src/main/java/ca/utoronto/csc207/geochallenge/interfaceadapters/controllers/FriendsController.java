package ca.utoronto.csc207.geochallenge.interfaceadapters.controllers;

import ca.utoronto.csc207.geochallenge.usecases.friends.AddFriendInputData;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsInputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.friends.RemoveFriendInputData;
import java.util.Objects;
import java.util.UUID;

/** Translates friends-screen actions into use-case input data. */
public final class FriendsController {
  private final ManageFriendsInputBoundary manageFriendsUseCase;

  /** Connects the Friends screen to the friendship use case. */
  public FriendsController(ManageFriendsInputBoundary manageFriendsUseCase) {
    this.manageFriendsUseCase =
        Objects.requireNonNull(manageFriendsUseCase, "Manage friends use case is required.");
  }

  /** Requests the player's friends list. */
  public void loadFriends(UUID userId) {
    manageFriendsUseCase.loadFriends(userId);
  }

  /** Adds the player identified by username. */
  public void addFriend(UUID userId, String friendUsername) {
    manageFriendsUseCase.addFriend(new AddFriendInputData(userId, friendUsername));
  }

  /** Removes the accepted friendship between the two players. */
  public void removeFriend(UUID userId, UUID friendId) {
    manageFriendsUseCase.removeFriend(new RemoveFriendInputData(userId, friendId));
  }
}
