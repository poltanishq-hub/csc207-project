package ca.utoronto.csc207.geochallenge.usecases.friends;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import java.util.List;
import java.util.UUID;

/** The accepted friends and pending requests visible to one player. */
public final class FriendsList {
  private final List<PlayerProfile> friends;
  private final List<Request> requests;

  /**
   * Takes a snapshot of the player’s relationships.
   *
   * @param friends accepted friends
   * @param requests incoming and outgoing requests
   */
  public FriendsList(List<PlayerProfile> friends, List<Request> requests) {
    this.friends = List.copyOf(friends);
    this.requests = List.copyOf(requests);
  }

  /**
   * Lists the accepted friends.
   *
   * @return accepted friend profiles
   */
  public List<PlayerProfile> getFriends() {
    return friends;
  }

  /**
   * Lists the pending requests.
   *
   * @return incoming and outgoing requests
   */
  public List<Request> getRequests() {
    return requests;
  }

  /** A pending request as seen by one of its participants. */
  public static final class Request {
    private final UUID id;
    private final PlayerProfile otherPlayer;
    private final boolean incoming;

    /**
     * Describes an incoming or outgoing request.
     *
     * @param id database ID for this request
     * @param otherPlayer the other participant
     * @param incoming whether the viewer can accept the request
     */
    public Request(UUID id, PlayerProfile otherPlayer, boolean incoming) {
      this.id = id;
      this.otherPlayer = otherPlayer;
      this.incoming = incoming;
    }

    /**
     * Identifies the pending request.
     *
     * @return request ID
     */
    public UUID getId() {
      return id;
    }

    /**
     * Identifies the other participant.
     *
     * @return the other player’s public profile
     */
    public PlayerProfile getOtherPlayer() {
      return otherPlayer;
    }

    /**
     * Indicates whether the viewer received the request.
     *
     * @return true for the recipient
     */
    public boolean isIncoming() {
      return incoming;
    }
  }
}
