package ca.utoronto.csc207.geochallenge.usecases.friends;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import java.util.List;
import java.util.Objects;

/** Output data for friend list operations. */
public final class ManageFriendsOutputData {
  private final FriendsList list;
  private final String statusMessage;

  /**
   * Pairs a snapshot of the player's friends with an action message.
   *
   * @param friends accepted friends to present
   * @param statusMessage feedback about the latest friend-list action
   */
  public ManageFriendsOutputData(List<PlayerProfile> friends, String statusMessage) {
    this(new FriendsList(friends, List.of()), statusMessage);
  }

  /**
   * Pairs the relationship snapshot with feedback for the player.
   *
   * @param list accepted friends and pending requests
   * @param statusMessage result of the latest action
   */
  public ManageFriendsOutputData(FriendsList list, String statusMessage) {
    this.list = Objects.requireNonNull(list);
    this.statusMessage = statusMessage == null ? "" : statusMessage;
  }

  /**
   * Returns the friends.
   *
   * @return accepted friends returned by the operation
   */
  public List<PlayerProfile> getFriends() {
    return list.getFriends();
  }

  /**
   * Lists the pending requests for this player.
   *
   * @return incoming and outgoing requests
   */
  public List<FriendsList.Request> getRequests() {
    return list.getRequests();
  }

  /**
   * Returns the status message.
   *
   * @return feedback from the most recent friend-list action
   */
  public String getStatusMessage() {
    return statusMessage;
  }
}
