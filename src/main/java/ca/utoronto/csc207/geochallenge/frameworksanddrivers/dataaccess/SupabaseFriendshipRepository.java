package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendshipRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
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
  public List<PlayerProfile> friendProfilesOf(UUID userId) {
    Objects.requireNonNull(userId, "User ID is required.");

    List<Friendship> friendships = friendsOf(userId);
    if (friendships.isEmpty()) {
      return Collections.emptyList();
    }

    Set<String> friendIds = new LinkedHashSet<>();
    for (Friendship f : friendships) {
      UUID otherId = f.getRequesterId().equals(userId) ? f.getAddresseeId() : f.getRequesterId();
      friendIds.add(otherId.toString());
    }

    String select = SupabaseRestClient.encode("user_id,username,display_name");
    String inList = SupabaseRestClient.encode("(" + String.join(",", friendIds) + ")");
    String path =
        "rest/v1/geochallenge_profiles?select="
            + select
            + "&user_id=in."
            + inList
            + "&order=username.asc";

    HttpResponseData response = restClient.get(path);
    if (!SupabaseRestClient.isSuccess(response)) {
      throw new DataAccessException("Could not load friends' profiles.");
    }

    JsonNode rows = restClient.readTree(response.getBody());
    if (!rows.isArray()) {
      throw new DataAccessException("Unexpected response format while loading friend profiles.");
    }

    List<PlayerProfile> profiles = new ArrayList<>(rows.size());
    for (JsonNode row : rows) {
      UUID friendUuid =
          SupabaseResultMapper.parseUuid(SupabaseResultMapper.requireText(row, "user_id"));
      String username = SupabaseResultMapper.requireText(row, "username");
      String displayName = SupabaseResultMapper.requireText(row, "display_name");
      profiles.add(new PlayerProfile(friendUuid, username, displayName));
    }
    return Collections.unmodifiableList(profiles);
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

    String existingOrFilter =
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
    String existingPath =
        "rest/v1/geochallenge_friendships?select=requester_id,addressee_id,status&or="
            + existingOrFilter;

    HttpResponseData existingResponse = restClient.get(existingPath);
    if (!SupabaseRestClient.isSuccess(existingResponse)) {
      throw new DataAccessException("Could not verify existing friendships.");
    }

    JsonNode existingRows = restClient.readTree(existingResponse.getBody());
    if (existingRows.isArray() && !existingRows.isEmpty()) {
      throw new IllegalStateException("Already friends with " + normalized);
    }

    ObjectNode body = restClient.objectMapper().createObjectNode();
    body.put("requester_id", userId.toString());
    body.put("addressee_id", friendId.toString());
    body.put("status", "accepted");

    HttpResponseData createResponse =
        restClient.post("rest/v1/geochallenge_friendships", body.toString(), "return=minimal");

    if (createResponse.getStatusCode() == 409) {
      throw new IllegalStateException("Already friends with " + normalized);
    }
    if (!SupabaseRestClient.isSuccess(createResponse)) {
      throw new DataAccessException("Could not add friend.");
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
    String path = "rest/v1/geochallenge_friendships?or=" + orFilter;

    HttpResponseData response = restClient.delete(path);
    if (!SupabaseRestClient.isSuccess(response)) {
      throw new DataAccessException("Could not remove friend.");
    }
  }
}
