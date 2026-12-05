package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendshipRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** In-memory fake for FriendshipRepository. */
public final class InMemoryFriendshipRepository implements FriendshipRepository {

  /** Creates an empty friendship store with no registered profiles. */
  public InMemoryFriendshipRepository() {}

  private final List<Friendship> friendships = Collections.synchronizedList(new ArrayList<>());
  private final Map<String, PlayerProfile> profilesByUsername = new ConcurrentHashMap<>();
  private final Map<UUID, PlayerProfile> profilesById = new ConcurrentHashMap<>();

  /**
   * Indexes a public profile for friend and username lookups.
   *
   * @param profile public profile to register for subsequent lookups
   */
  public void registerProfile(PlayerProfile profile) {
    Objects.requireNonNull(profile, "Profile is required.");
    profilesByUsername.put(profile.getUsername().toLowerCase(Locale.ROOT), profile);
    profilesById.put(profile.getUserId(), profile);
  }

  @Override
  public List<Friendship> friendsOf(UUID userId) {
    Objects.requireNonNull(userId, "User ID is required.");
    synchronized (friendships) {
      return friendships.stream()
          .filter(f -> f.involves(userId) && f.getStatus() == Friendship.Status.ACCEPTED)
          .collect(Collectors.toList());
    }
  }

  @Override
  public List<PlayerProfile> friendProfilesOf(UUID userId) {
    Objects.requireNonNull(userId, "User ID is required.");
    List<Friendship> accepted = friendsOf(userId);
    List<PlayerProfile> result = new ArrayList<>();
    for (Friendship f : accepted) {
      UUID otherId = f.getRequesterId().equals(userId) ? f.getAddresseeId() : f.getRequesterId();
      PlayerProfile profile = profilesById.get(otherId);
      if (profile != null) {
        result.add(profile);
      }
    }
    result.sort(Comparator.comparing(PlayerProfile::getUsername));
    return Collections.unmodifiableList(result);
  }

  @Override
  public void addFriend(UUID userId, String friendUsername) {
    Objects.requireNonNull(userId, "User ID is required.");
    Objects.requireNonNull(friendUsername, "Friend username is required.");

    PlayerProfile friend = profilesByUsername.get(friendUsername.trim().toLowerCase(Locale.ROOT));
    if (friend == null) {
      throw new NoSuchElementException("No user found with username: " + friendUsername);
    }
    if (friend.getUserId().equals(userId)) {
      throw new IllegalArgumentException("Cannot add yourself as a friend.");
    }

    synchronized (friendships) {
      boolean exists =
          friendships.stream()
              .anyMatch(
                  f ->
                      f.involves(userId)
                          && f.involves(friend.getUserId())
                          && f.getStatus() == Friendship.Status.ACCEPTED);
      if (exists) {
        throw new IllegalStateException("Already friends with " + friend.getUsername());
      }
      friendships.add(
          new Friendship(userId, friend.getUserId(), Friendship.Status.ACCEPTED, Instant.now()));
    }
  }

  @Override
  public void removeFriend(UUID userId, UUID friendId) {
    Objects.requireNonNull(userId, "User ID is required.");
    Objects.requireNonNull(friendId, "Friend ID is required.");

    synchronized (friendships) {
      friendships.removeIf(f -> f.involves(userId) && f.involves(friendId));
    }
  }
}
