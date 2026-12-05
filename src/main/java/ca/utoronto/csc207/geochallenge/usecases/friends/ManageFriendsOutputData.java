package ca.utoronto.csc207.geochallenge.usecases.friends;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Output data for friend list operations. */
public final class ManageFriendsOutputData {
  private final List<PlayerProfile> friends;
  private final String statusMessage;

  /**
   * Pairs a snapshot of the player's friends with an action message.
   *
   * @param friends accepted friends to present
   * @param statusMessage feedback about the latest friend-list action
   */
  public ManageFriendsOutputData(List<PlayerProfile> friends, String statusMessage) {
    Objects.requireNonNull(friends, "Friends list is required.");
    this.friends = Collections.unmodifiableList(new ArrayList<>(friends));
    this.statusMessage = statusMessage == null ? "" : statusMessage;
  }

  /**
   * Returns the friends.
   *
   * @return accepted friends returned by the operation
   */
  public List<PlayerProfile> getFriends() {
    return friends;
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
