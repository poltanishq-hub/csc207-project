package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access;

import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpTransport;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseLeaderboardRepositoryTest {
    private static final UUID USER_1 = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID USER_2 = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final LocalDate DATE = LocalDate.of(2026, 11, 29);

    @Test
    void loadsGlobalLeaderboardWithDailyResultAndRoundScores() {
        String viewResponse = "["
                + leaderboardRowJson(USER_2, "bob", "Bob", 24000, 4800)
                + ","
                + leaderboardRowJson(USER_1, "alice", "Alice", 20000, 4000)
                + "]";

        FakeTransport transport = new FakeTransport(new HttpResponseData(200, viewResponse));
        InMemoryFriendshipRepository friendshipRepo = new InMemoryFriendshipRepository();
        SupabaseLeaderboardRepository repository = repository(transport, friendshipRepo);

        List<LeaderboardEntry> entries = repository.globalLeaderboard(DATE);

        assertEquals(2, entries.size());
        assertEquals(1, entries.get(0).getRank());
        assertEquals("bob", entries.get(0).getUsername());
        assertEquals(24000, entries.get(0).getTotalScore());
        assertEquals(5, entries.get(0).getRoundResults().size());
        assertEquals(4800, entries.get(0).getRoundResults().get(0).getScore());

        assertEquals(2, entries.get(1).getRank());
        assertEquals("alice", entries.get(1).getUsername());
        assertEquals(20000, entries.get(1).getDailyResult().getTotalScore());
    }

    @Test
    void loadsFriendsLeaderboardFilteringByAcceptedFriends() {
        InMemoryFriendshipRepository friendshipRepo = new InMemoryFriendshipRepository();
        friendshipRepo.registerProfile(new PlayerProfile(USER_1, "alice", "Alice"));
        friendshipRepo.registerProfile(new PlayerProfile(USER_2, "bob", "Bob"));
        friendshipRepo.addFriend(USER_1, "bob");

        String viewResponse = "[" + leaderboardRowJson(USER_2, "bob", "Bob", 24000, 4800) + "]";
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, viewResponse));
        SupabaseLeaderboardRepository repository = repository(transport, friendshipRepo);

        List<LeaderboardEntry> entries = repository.friendsLeaderboard(USER_1, DATE);

        assertEquals(1, entries.size());
        String query = transport.requests.get(0).uri().getQuery();
        assertTrue(query.contains(USER_1.toString()));
        assertTrue(query.contains(USER_2.toString()));
    }

    @Test
    void olderViewWithIncompleteRowsRanksOnlyFinishedPlayers() {
        String rows = "[" + String.join(",",
                leaderboardRowJson(UUID.randomUUID(), "empty", "Empty", 25000, 0, 0),
                leaderboardRowJson(USER_2, "bob", "Bob", 24000, 4800),
                leaderboardRowJson(UUID.randomUUID(), "partial", "Partial", 22000, 4400, 4),
                leaderboardRowJson(USER_1, "alice", "Alice", 20000, 4000)) + "]";
        SupabaseLeaderboardRepository repository = repository(new FakeTransport(new HttpResponseData(200, rows)),
                new InMemoryFriendshipRepository());
        List<LeaderboardEntry> entries = repository.globalLeaderboard(DATE);
        assertEquals(2, entries.size());
        assertEquals("bob", entries.get(0).getUsername());
        assertEquals(1, entries.get(0).getRank());
        assertEquals("alice", entries.get(1).getUsername());
        assertEquals(2, entries.get(1).getRank());
    }

    @Test
    void friendsLeaderboardIsEmptyWhenTheOnlyMatchingResultIsUnfinished() {
        String rows = "[" + leaderboardRowJson(USER_1, "alice", "Alice", 20000, 4000, 4) + "]";
        SupabaseLeaderboardRepository repository = repository(new FakeTransport(new HttpResponseData(200, rows)),
                new InMemoryFriendshipRepository());
        assertTrue(repository.friendsLeaderboard(USER_1, DATE).isEmpty());
    }

    private static String leaderboardRowJson(UUID userId, String username, String displayName,
                                             int totalScore, int roundScore) {
        return leaderboardRowJson(userId, username, displayName, totalScore, roundScore, 5);
    }

    private static String leaderboardRowJson(UUID userId, String username, String displayName,
                                             int totalScore, int roundScore, int roundCount) {
        UUID dailyId = UUID.randomUUID();
        StringBuilder rounds = new StringBuilder("[");
        for (int i = 1; i <= roundCount; i++) {
            if (i > 1) rounds.append(",");
            rounds.append("{\"round_number\":").append(i)
                    .append(",\"location_id\":\"loc_").append(i).append("\"")
                    .append(",\"guess_lat\":43.6,\"guess_lon\":-79.4")
                    .append(",\"distance_km\":15.2,\"score\":").append(roundScore).append("}");
        }
        rounds.append("]");

        return "{"
                + "\"daily_result_id\":\"" + dailyId + "\","
                + "\"user_id\":\"" + userId + "\","
                + "\"username\":\"" + username + "\","
                + "\"display_name\":\"" + displayName + "\","
                + "\"challenge_date\":\"2026-11-29\","
                + "\"total_score\":" + totalScore + ","
                + "\"completed_at\":\"2026-11-29T18:05:00+00:00\","
                + "\"round_results\":" + rounds
                + "}";
    }

    private static SupabaseLeaderboardRepository repository(FakeTransport transport,
                                                            InMemoryFriendshipRepository friendshipRepo) {
        SupabaseConfiguration config = new SupabaseConfiguration("https://project.supabase.co", "publishable-key");
        SupabaseSessionStore sessionStore = new SupabaseSessionStore();
        sessionStore.setAccessToken("token-abc");
        return new SupabaseLeaderboardRepository(config, transport, sessionStore, friendshipRepo);
    }

    private static final class FakeTransport implements HttpTransport {
        private final Queue<HttpResponseData> responses = new ArrayDeque<>();
        private final List<HttpRequest> requests = new ArrayList<>();

        FakeTransport(HttpResponseData... responseData) {
            for (HttpResponseData response : responseData) {
                responses.add(response);
            }
        }

        @Override
        public HttpResponseData send(HttpRequest request) throws IOException {
            requests.add(request);
            return responses.remove();
        }
    }
}
