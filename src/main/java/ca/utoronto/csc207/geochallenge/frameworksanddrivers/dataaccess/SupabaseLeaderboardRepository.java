package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendshipRepository;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.LeaderboardRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Concrete implementation of {@link LeaderboardRepository} communicating with Supabase PostgREST
 * API.
 *
 * <p>Queries {@code geochallenge_leaderboard_view}, which provides deterministic ordering and
 * aggregates the 5 round results per player in a single request.
 */
public final class SupabaseLeaderboardRepository implements LeaderboardRepository {
  private static final String SELECT_COLUMNS =
      "daily_result_id,user_id,username,display_name,"
          + "challenge_date,total_score,completed_at,round_results";
  private static final String ORDER_CLAUSE = "total_score.desc,completed_at.asc,username.asc";

  private final SupabaseRestClient restClient;
  private final FriendshipRepository friendshipRepository;

  /**
   * Connects authenticated leaderboard queries to Supabase and the friendship repository.
   *
   * @param configuration Supabase project endpoint and publishable key
   * @param httpTransport transport used to send requests to the provider
   * @param sessionStore in-memory token store shared with authenticated requests
   * @param friendshipRepository source of the player's accepted friendships
   */
  public SupabaseLeaderboardRepository(
      SupabaseConfiguration configuration,
      HttpTransport httpTransport,
      SupabaseSessionStore sessionStore,
      FriendshipRepository friendshipRepository) {
    this(new SupabaseRestClient(configuration, httpTransport, sessionStore), friendshipRepository);
  }

  /**
   * Uses the supplied REST client and friendship repository to fetch ranked results.
   *
   * @param restClient authenticated client for the Supabase REST API
   * @param friendshipRepository source of the player's accepted friendships
   */
  public SupabaseLeaderboardRepository(
      SupabaseRestClient restClient, FriendshipRepository friendshipRepository) {
    this.restClient = Objects.requireNonNull(restClient, "REST client is required.");
    this.friendshipRepository =
        Objects.requireNonNull(friendshipRepository, "Friendship repository is required.");
  }

  @Override
  public List<LeaderboardEntry> globalLeaderboard(LocalDate date) {
    Objects.requireNonNull(date, "Date is required.");

    String path =
        "rest/v1/geochallenge_leaderboard_view?select="
            + SupabaseRestClient.encode(SELECT_COLUMNS)
            + "&challenge_date=eq."
            + date
            + "&order="
            + SupabaseRestClient.encode(ORDER_CLAUSE);

    return fetchAndParseLeaderboard(path);
  }

  @Override
  public List<LeaderboardEntry> friendsLeaderboard(UUID userId, LocalDate date) {
    Objects.requireNonNull(userId, "User ID is required.");
    Objects.requireNonNull(date, "Date is required.");

    Set<String> allowedIds = new LinkedHashSet<>();
    allowedIds.add(userId.toString());

    List<Friendship> friendships = friendshipRepository.friendsOf(userId);
    for (Friendship friendship : friendships) {
      if (friendship.getStatus() == Friendship.Status.ACCEPTED) {
        UUID otherId =
            friendship.getRequesterId().equals(userId)
                ? friendship.getAddresseeId()
                : friendship.getRequesterId();
        allowedIds.add(otherId.toString());
      }
    }

    String inFilter = SupabaseRestClient.encode("(" + String.join(",", allowedIds) + ")");
    String path =
        "rest/v1/geochallenge_leaderboard_view?select="
            + SupabaseRestClient.encode(SELECT_COLUMNS)
            + "&challenge_date=eq."
            + date
            + "&user_id=in."
            + inFilter
            + "&order="
            + SupabaseRestClient.encode(ORDER_CLAUSE);

    return fetchAndParseLeaderboard(path);
  }

  private List<LeaderboardEntry> fetchAndParseLeaderboard(String path) {
    HttpResponseData response = restClient.get(path);
    if (!SupabaseRestClient.isSuccess(response)) {
      throw new DataAccessException("Could not load leaderboard.");
    }

    JsonNode rows = restClient.readTree(response.getBody());
    if (!rows.isArray()) {
      throw new DataAccessException("Unexpected response format while loading leaderboard.");
    }

    List<LeaderboardEntry> entries = new ArrayList<>(rows.size());
    for (JsonNode row : rows) {
      // Older deployments can still return daily totals with only some rounds saved.
      JsonNode rounds = row.path("round_results");
      if (rounds.isArray() && rounds.size() < 5) {
        continue;
      }
      entries.add(parseEntry(entries.size() + 1, row));
    }
    return Collections.unmodifiableList(entries);
  }

  private static LeaderboardEntry parseEntry(int rank, JsonNode row) {
    try {
      UUID dailyResultId =
          SupabaseResultMapper.parseUuid(SupabaseResultMapper.requireText(row, "daily_result_id"));
      UUID userId =
          SupabaseResultMapper.parseUuid(SupabaseResultMapper.requireText(row, "user_id"));
      String username = SupabaseResultMapper.requireText(row, "username");
      String displayName = SupabaseResultMapper.requireText(row, "display_name");
      LocalDate challengeDate =
          LocalDate.parse(SupabaseResultMapper.requireText(row, "challenge_date"));
      int totalScore = SupabaseResultMapper.requireInt(row, "total_score");
      Instant completedAt =
          SupabaseResultMapper.parseTimestamp(
              SupabaseResultMapper.requireText(row, "completed_at"));

      List<RoundResult> rounds = SupabaseResultMapper.parseRounds(row.get("round_results"));
      DailyResult dailyResult =
          new DailyResult(dailyResultId, userId, challengeDate, rounds, totalScore, completedAt);

      return new LeaderboardEntry(rank, username, displayName, dailyResult);
    } catch (IllegalArgumentException exception) {
      throw new DataAccessException("Leaderboard entry failed validation.", exception);
    }
  }
}
