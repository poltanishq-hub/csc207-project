package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendsList;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendshipRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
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

  private final Map<UUID, Friendship> friendships = new LinkedHashMap<>();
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
      return friendships.values().stream()
          .filter(f -> f.involves(userId) && f.getStatus() == Friendship.Status.ACCEPTED)
          .collect(Collectors.toList());
    }
  }

  @Override
  public FriendsList listFor(UUID userId) {
    Objects.requireNonNull(userId);
    List<PlayerProfile> friends = new ArrayList<>();
    List<FriendsList.Request> requests = new ArrayList<>();
    synchronized (friendships) {
      friendships.forEach(
          (id, link) -> {
            if (link.involves(userId)) {
              boolean incoming = userId.equals(link.getAddresseeId());
              PlayerProfile other =
                  profilesById.get(incoming ? link.getRequesterId() : link.getAddresseeId());
              if (other == null) {
                return;
              }
              if (link.getStatus() == Friendship.Status.ACCEPTED) {
                friends.add(other);
              } else {
                requests.add(new FriendsList.Request(id, other, incoming));
              }
            }
          });
    }
    friends.sort(Comparator.comparing(PlayerProfile::getUsername));
    requests.sort(Comparator.comparing(request -> request.getOtherPlayer().getUsername()));
    return new FriendsList(friends, requests);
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
          friendships.values().stream()
              .anyMatch(f -> f.involves(userId) && f.involves(friend.getUserId()));
      if (exists) {
        throw new IllegalStateException(
            "Existing friend or pending request for " + friend.getUsername());
      }
      friendships.put(
          UUID.randomUUID(),
          new Friendship(userId, friend.getUserId(), Friendship.Status.PENDING, Instant.now()));
    }
  }

  @Override
  public void acceptRequest(UUID userId, UUID requestId) {
    synchronized (friendships) {
      Friendship link = friendships.get(requestId);
      if (link == null
          || link.getStatus() != Friendship.Status.PENDING
          || !link.getAddresseeId().equals(userId)) {
        throw new NoSuchElementException("No incoming request.");
      }
      friendships.put(
          requestId,
          new Friendship(
              link.getRequesterId(), userId, Friendship.Status.ACCEPTED, link.getCreatedAt()));
    }
  }

  @Override
  public void dismissRequest(UUID userId, UUID requestId) {
    synchronized (friendships) {
      Friendship link = friendships.get(requestId);
      if (link == null || link.getStatus() != Friendship.Status.PENDING || !link.involves(userId)) {
        throw new NoSuchElementException("No pending request.");
      }
      friendships.remove(requestId);
    }
  }

  @Override
  public void removeFriend(UUID userId, UUID friendId) {
    Objects.requireNonNull(userId, "User ID is required.");
    Objects.requireNonNull(friendId, "Friend ID is required.");

    synchronized (friendships) {
      friendships
          .values()
          .removeIf(
              f ->
                  f.getStatus() == Friendship.Status.ACCEPTED
                      && !userId.equals(friendId)
                      && f.involves(userId)
                      && f.involves(friendId));
    }
  }
}
