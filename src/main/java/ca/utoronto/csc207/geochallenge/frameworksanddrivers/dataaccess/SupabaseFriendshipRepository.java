package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendsList;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendshipRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

/**
 * Concrete implementation of {@link FriendshipRepository} communicating with Supabase PostgREST
 * API.
 */
public final class SupabaseFriendshipRepository implements FriendshipRepository {
  private final SupabaseRestClient restClient;

  /**
   * Connects friendship persistence to an authenticated Supabase transport.
   *
   * @param configuration Supabase project endpoint and publishable key
   * @param httpTransport transport used to send requests to the provider
   * @param sessionStore in-memory token store shared with authenticated requests
   */
  public SupabaseFriendshipRepository(
      SupabaseConfiguration configuration,
      HttpTransport httpTransport,
      SupabaseSessionStore sessionStore) {
    this(new SupabaseRestClient(configuration, httpTransport, sessionStore));
  }

  /**
   * Uses the supplied REST client to manage friendships.
   *
   * @param restClient authenticated client for the Supabase REST API
   */
  public SupabaseFriendshipRepository(SupabaseRestClient restClient) {
    this.restClient = Objects.requireNonNull(restClient, "REST client is required.");
  }

  @Override
  public List<Friendship> friendsOf(UUID userId) {
    Objects.requireNonNull(userId, "User ID is required.");

    String select = SupabaseRestClient.encode("requester_id,addressee_id,status,created_at");
    String orFilter =
        SupabaseRestClient.encode(
            "(requester_id.eq." + userId + ",addressee_id.eq." + userId + ")");
    String path =
        "rest/v1/geochallenge_friendships?select="
            + select
            + "&or="
            + orFilter
            + "&status=eq.accepted";

    HttpResponseData response = restClient.get(path);
    if (!SupabaseRestClient.isSuccess(response)) {
      throw new DataAccessException("Could not load friendships.");
    }

    JsonNode rows = restClient.readTree(response.getBody());
    if (!rows.isArray()) {
      throw new DataAccessException("Unexpected response format while loading friendships.");
    }

    List<Friendship> friendships = new ArrayList<>(rows.size());
    for (JsonNode row : rows) {
      UUID requesterId =
          SupabaseResultMapper.parseUuid(SupabaseResultMapper.requireText(row, "requester_id"));
      UUID addresseeId =
          SupabaseResultMapper.parseUuid(SupabaseResultMapper.requireText(row, "addressee_id"));
      Friendship.Status status =
          Friendship.Status.fromString(SupabaseResultMapper.textAt(row, "status"));
      String createdAtRaw = SupabaseResultMapper.textAt(row, "created_at");
      Instant createdAt =
          createdAtRaw != null ? SupabaseResultMapper.parseTimestamp(createdAtRaw) : Instant.now();
      friendships.add(new Friendship(requesterId, addresseeId, status, createdAt));
    }
    return Collections.unmodifiableList(friendships);
  }

  @Override
  public FriendsList listFor(UUID userId) {
    Objects.requireNonNull(userId);
    HttpResponseData response =
        restClient.get("rest/v1/geochallenge_friend_list?order=username.asc");
    if (!SupabaseRestClient.isSuccess(response)) {
      throw new DataAccessException("Could not load your friends list.");
    }
    JsonNode rows = restClient.readTree(response.getBody());
    if (!rows.isArray()) {
      throw new DataAccessException("Unexpected friends list.");
    }
    List<PlayerProfile> friends = new ArrayList<>();
    List<FriendsList.Request> requests = new ArrayList<>();
    for (JsonNode row : rows) {
      PlayerProfile other =
          new PlayerProfile(
              uuid(row, "user_id"),
              SupabaseResultMapper.requireText(row, "username"),
              SupabaseResultMapper.requireText(row, "display_name"));
      if ("accepted".equals(SupabaseResultMapper.requireText(row, "status"))) {
        friends.add(other);
      } else {
        requests.add(
            new FriendsList.Request(
                uuid(row, "id"), other, userId.equals(uuid(row, "addressee_id"))));
      }
    }
    return new FriendsList(friends, requests);
  }

  private static UUID uuid(JsonNode row, String key) {
    return SupabaseResultMapper.parseUuid(SupabaseResultMapper.requireText(row, key));
  }

  @Override
  public void addFriend(UUID userId, String friendUsername) {
    Objects.requireNonNull(userId, "User ID is required.");
    Objects.requireNonNull(friendUsername, "Friend username is required.");

    String normalized = friendUsername.trim().toLowerCase(Locale.ROOT);
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException("Friend username cannot be blank.");
    }

    String selectProfile = SupabaseRestClient.encode("user_id,username,display_name");
    String lookupPath =
        "rest/v1/geochallenge_profiles?select="
            + selectProfile
            + "&username=eq."
            + SupabaseRestClient.encode(normalized);

    HttpResponseData lookupResponse = restClient.get(lookupPath);
    if (!SupabaseRestClient.isSuccess(lookupResponse)) {
      throw new DataAccessException("Could not search for player username.");
    }

    JsonNode matchedProfiles = restClient.readTree(lookupResponse.getBody());
    if (!matchedProfiles.isArray() || matchedProfiles.isEmpty()) {
      throw new NoSuchElementException("No user found with username: " + normalized);
    }

    UUID friendId =
        SupabaseResultMapper.parseUuid(
            SupabaseResultMapper.requireText(matchedProfiles.get(0), "user_id"));
    if (friendId.equals(userId)) {
      throw new IllegalArgumentException("Cannot add yourself as a friend.");
    }

    ObjectNode body = restClient.objectMapper().createObjectNode();
    body.put("requester_id", userId.toString());
    body.put("addressee_id", friendId.toString());
    body.put("status", "pending");

    HttpResponseData createResponse =
        restClient.post("rest/v1/geochallenge_friendships", body.toString(), "return=minimal");

    if (createResponse.getStatusCode() == 409
        && "23505".equals(restClient.readTree(createResponse.getBody()).path("code").asText())) {
      throw new IllegalStateException("Existing friend or pending request for " + normalized);
    }
    if (!SupabaseRestClient.isSuccess(createResponse)) {
      throw new DataAccessException("Could not add friend.");
    }
  }

  @Override
  public void acceptRequest(UUID userId, UUID requestId) {
    String path = pendingPath(requestId) + "&addressee_id=eq." + Objects.requireNonNull(userId);
    checkRequestChanged(restClient.patch(path, "{\"status\":\"accepted\"}"));
  }

  @Override
  public void dismissRequest(UUID userId, UUID requestId) {
    Objects.requireNonNull(userId);
    String participants =
        SupabaseRestClient.encode(
            "(requester_id.eq." + userId + ",addressee_id.eq." + userId + ")");
    checkRequestChanged(restClient.deleteReturning(pendingPath(requestId) + "&or=" + participants));
  }

  private static String pendingPath(UUID requestId) {
    return "rest/v1/geochallenge_friendships?id=eq."
        + Objects.requireNonNull(requestId)
        + "&status=eq.pending&select=id";
  }

  private void checkRequestChanged(HttpResponseData response) {
    if (!SupabaseRestClient.isSuccess(response)) {
      throw new DataAccessException("Could not update the friend request.");
    }
    if (restClient.readTree(response.getBody()).isEmpty()) {
      throw new NoSuchElementException("Request is no longer pending.");
    }
  }

  @Override
  public void removeFriend(UUID userId, UUID friendId) {
    Objects.requireNonNull(userId, "User ID is required.");
    Objects.requireNonNull(friendId, "Friend ID is required.");

    String orFilter =
        SupabaseRestClient.encode(
            "(and(requester_id.eq."
                + userId
                + ",addressee_id.eq."
                + friendId
                + "),and(requester_id.eq."
                + friendId
                + ",addressee_id.eq."
                + userId
                + "))");
    String path = "rest/v1/geochallenge_friendships?status=eq.accepted&or=" + orFilter;

    HttpResponseData response = restClient.delete(path);
    if (!SupabaseRestClient.isSuccess(response)) {
      throw new DataAccessException("Could not remove friend.");
    }
  }
}
