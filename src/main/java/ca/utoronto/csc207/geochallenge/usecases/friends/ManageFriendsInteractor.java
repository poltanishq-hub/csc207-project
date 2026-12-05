package ca.utoronto.csc207.geochallenge.usecases.friends;

import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

/** Use-case interactor for loading, adding, and removing friends. */
public final class ManageFriendsInteractor implements ManageFriendsInputBoundary {
  private final FriendshipRepository friendshipRepository;
  private final ManageFriendsOutputBoundary outputBoundary;

  /**
   * Connects friend-list operations to the repository and presenter.
   *
   * @param friendshipRepository source of the player's accepted friendships
   * @param outputBoundary presenter that receives the result or a user-facing failure
   */
  public ManageFriendsInteractor(
      FriendshipRepository friendshipRepository, ManageFriendsOutputBoundary outputBoundary) {
    this.friendshipRepository =
        Objects.requireNonNull(friendshipRepository, "Friendship repository is required.");
    this.outputBoundary = Objects.requireNonNull(outputBoundary, "Output boundary is required.");
  }

  @Override
  public void loadFriends(UUID userId) {
    if (userId == null) {
      outputBoundary.prepareFailView("Please log in to view your friends.");
      return;
    }
    presentList(userId, "");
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

    String normalizedUsername = rawUsername.trim().toLowerCase(Locale.ROOT);
    UUID userId = inputData.getUserId();

    try {
      friendshipRepository.addFriend(userId, normalizedUsername);
    } catch (NoSuchElementException exception) {
      outputBoundary.prepareFailView(
          "No player found with username \"" + normalizedUsername + "\".");
      return;
    } catch (IllegalArgumentException exception) {
      outputBoundary.prepareFailView("You cannot add yourself as a friend.");
      return;
    } catch (IllegalStateException existing) {
      presentList(
          userId, "A request or friendship already exists with \"" + normalizedUsername + "\".");
      return;
    } catch (RuntimeException exception) {
      outputBoundary.prepareFailView("Could not add friend right now. Please try again.");
      return;
    }
    presentList(userId, "Friend request sent to " + normalizedUsername + ".");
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
      presentList(userId, "Friend removed.");
    } catch (RuntimeException exception) {
      outputBoundary.prepareFailView("Could not remove friend right now. Please try again.");
    }
  }

  @Override
  public void acceptRequest(UUID userId, UUID requestId) {
    respond(userId, requestId, true);
  }

  @Override
  public void dismissRequest(UUID userId, UUID requestId) {
    respond(userId, requestId, false);
  }

  private void respond(UUID userId, UUID requestId, boolean accept) {
    if (userId == null || requestId == null) {
      outputBoundary.prepareFailView("Select a pending request while signed in.");
      return;
    }
    try {
      if (accept) {
        friendshipRepository.acceptRequest(userId, requestId);
      } else {
        friendshipRepository.dismissRequest(userId, requestId);
      }
      presentList(userId, accept ? "Friend request accepted." : "Friend request dismissed.");
    } catch (NoSuchElementException stale) {
      loadFriends(userId);
    } catch (RuntimeException exception) {
      outputBoundary.prepareFailView("Could not update the friend request. Please try again.");
    }
  }

  private void presentList(UUID userId, String message) {
    final FriendsList snapshot;
    try {
      snapshot = friendshipRepository.listFor(userId);
    } catch (RuntimeException exception) {
      outputBoundary.prepareFailView(
          (message.isEmpty() ? "" : message + " ")
              + "Could not load your friends list. Please try again.");
      return;
    }
    outputBoundary.prepareSuccessView(new ManageFriendsOutputData(snapshot, message));
  }
}
