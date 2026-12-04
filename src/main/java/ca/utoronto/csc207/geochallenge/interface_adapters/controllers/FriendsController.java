package ca.utoronto.csc207.geochallenge.interface_adapters.controllers;

import ca.utoronto.csc207.geochallenge.use_cases.friends.AddFriendInputData;
import ca.utoronto.csc207.geochallenge.use_cases.friends.ManageFriendsInputBoundary;
import ca.utoronto.csc207.geochallenge.use_cases.friends.RemoveFriendInputData;

import java.util.Objects;
import java.util.UUID;

/** Translates friends-screen actions into use-case input data. */
public final class FriendsController {
    private final ManageFriendsInputBoundary manageFriendsUseCase;

    public FriendsController(ManageFriendsInputBoundary manageFriendsUseCase) {
        this.manageFriendsUseCase = Objects.requireNonNull(
                manageFriendsUseCase, "Manage friends use case is required.");
    }

    public void loadFriends(UUID userId) {
        manageFriendsUseCase.loadFriends(userId);
    }

    public void addFriend(UUID userId, String friendUsername) {
        manageFriendsUseCase.addFriend(new AddFriendInputData(userId, friendUsername));
    }

    public void removeFriend(UUID userId, UUID friendId) {
        manageFriendsUseCase.removeFriend(new RemoveFriendInputData(userId, friendId));
    }
}
