package ca.utoronto.csc207.geochallenge.usecases.friends;

import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import java.util.List;
import java.util.UUID;

/**
 * Repository interface for managing player friendships.
 *
 * <p>Declared in the use cases layer.
 */
public interface FriendshipRepository {

  /**
   * Lists all accepted friendships involving the specified player.
   *
   * @param userId the player's user ID
   * @return the list of active friendships
   */
  List<Friendship> friendsOf(UUID userId);

  /**
   * Lists the public profiles of all accepted friends of the specified player.
   *
   * @param userId the player's user ID
   * @return the list of accepted friends' public profiles, ordered by username
   */
  default List<PlayerProfile> friendProfilesOf(UUID userId) {
    return listFor(userId).getFriends();
  }

  /**
   * Loads both sides of the current player’s friends screen.
   *
   * @param userId current player
   * @return accepted friends and pending requests
   */
  FriendsList listFor(UUID userId);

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
   * Sends a pending friend request by looking up the friend by their unique username.
   *
   * @param userId the player initiating the addition
   * @param friendUsername the exact username of the friend to add
   */
  void addFriend(UUID userId, String friendUsername);

  /**
   * Removes an existing friend connection.
   *
   * @param userId the current player
   * @param friendId the user ID of the friend to remove
   */
  void removeFriend(UUID userId, UUID friendId);
}
