package ca.utoronto.csc207.geochallenge.use_cases.friends;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

/**
 * Use-case interactor for loading, adding, and removing friends.
 */
public final class ManageFriendsInteractor implements ManageFriendsInputBoundary {
    private final FriendshipRepository friendshipRepository;
    private final ManageFriendsOutputBoundary outputBoundary;

    public ManageFriendsInteractor(FriendshipRepository friendshipRepository,
                                   ManageFriendsOutputBoundary outputBoundary) {
        this.friendshipRepository = Objects.requireNonNull(
                friendshipRepository, "Friendship repository is required.");
        this.outputBoundary = Objects.requireNonNull(
                outputBoundary, "Output boundary is required.");
    }

    @Override
    public void loadFriends(UUID userId) {
        if (userId == null) {
            outputBoundary.prepareFailView("Please log in to view your friends.");
            return;
        }
        try {
            List<PlayerProfile> friends = friendshipRepository.friendProfilesOf(userId);
            outputBoundary.prepareSuccessView(new ManageFriendsOutputData(friends, ""));
        }
        catch (RuntimeException exception) {
            outputBoundary.prepareFailView("Could not load your friends list. Please try again.");
        }
    }

    @Override
    public void addFriend(AddFriendInputData inputData) {
        if (inputData == null || inputData.getUserId() == null) {
            outputBoundary.prepareFailView("Please log in to add friends.");
            return;
        }
        String rawUsername = inputData.getFriendUsername();
        if (rawUsername == null || rawUsername.trim().isEmpty()) {
            outputBoundary.prepareFailView("Enter a username to add as a friend.");
            return;
        }

        String normalizedUsername = rawUsername.trim().toLowerCase();
        UUID userId = inputData.getUserId();

        try {
            friendshipRepository.addFriend(userId, normalizedUsername);
            List<PlayerProfile> updated = friendshipRepository.friendProfilesOf(userId);
            outputBoundary.prepareSuccessView(
                    new ManageFriendsOutputData(updated, "Added " + normalizedUsername + " to your friends."));
        }
        catch (NoSuchElementException exception) {
            outputBoundary.prepareFailView("No player found with username \"" + normalizedUsername + "\".");
        }
        catch (IllegalArgumentException exception) {
            outputBoundary.prepareFailView("You cannot add yourself as a friend.");
        }
        catch (IllegalStateException exception) {
            outputBoundary.prepareFailView("You are already friends with \"" + normalizedUsername + "\".");
        }
        catch (RuntimeException exception) {
            outputBoundary.prepareFailView("Could not add friend right now. Please try again.");
        }
    }

    @Override
    public void removeFriend(RemoveFriendInputData inputData) {
        if (inputData == null || inputData.getUserId() == null || inputData.getFriendId() == null) {
            outputBoundary.prepareFailView("Select a friend to remove.");
            return;
        }

        UUID userId = inputData.getUserId();
        UUID friendId = inputData.getFriendId();

        try {
            friendshipRepository.removeFriend(userId, friendId);
            List<PlayerProfile> updated = friendshipRepository.friendProfilesOf(userId);
            outputBoundary.prepareSuccessView(
                    new ManageFriendsOutputData(updated, "Friend removed."));
        }
        catch (RuntimeException exception) {
            outputBoundary.prepareFailView("Could not remove friend right now. Please try again.");
        }
    }
}
