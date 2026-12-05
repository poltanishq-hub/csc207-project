package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access;

import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpTransport;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseFriendshipRepositoryTest {
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID FRIEND_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void loadsAcceptedFriendshipsAndProfiles() {
        String friendshipsJson = "[{"
                + "\"requester_id\":\"" + USER_ID + "\","
                + "\"addressee_id\":\"" + FRIEND_ID + "\","
                + "\"status\":\"accepted\","
                + "\"created_at\":\"2026-11-29T12:00:00+00:00\""
                + "}]";
        String profilesJson = "[{"
                + "\"user_id\":\"" + FRIEND_ID + "\","
                + "\"username\":\"bob\","
                + "\"display_name\":\"Bob\""
                + "}]";

        FakeTransport transport = new FakeTransport(
                new HttpResponseData(200, friendshipsJson),
                new HttpResponseData(200, profilesJson));
        SupabaseFriendshipRepository repository = repository(transport);

        List<PlayerProfile> profiles = repository.friendProfilesOf(USER_ID);

        assertEquals(1, profiles.size());
        assertEquals("bob", profiles.get(0).getUsername());
        assertEquals("Bob", profiles.get(0).getDisplayName());
        assertEquals(2, transport.requests.size());
    }

    @Test
    void returnsEmptyProfilesWithoutSecondQueryWhenNoFriendsExist() {
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, "[]"));
        SupabaseFriendshipRepository repository = repository(transport);

        List<PlayerProfile> profiles = repository.friendProfilesOf(USER_ID);

        assertTrue(profiles.isEmpty());
        assertEquals(1, transport.requests.size());
    }

    @Test
    void addsFriendAfterLookupAndDuplicateCheck() {
        String profileLookup = "[{\"user_id\":\"" + FRIEND_ID + "\",\"username\":\"bob\",\"display_name\":\"Bob\"}]";
        FakeTransport transport = new FakeTransport(
                new HttpResponseData(200, profileLookup),
                new HttpResponseData(200, "[]"),
                new HttpResponseData(201, ""));
        SupabaseFriendshipRepository repository = repository(transport);

        repository.addFriend(USER_ID, "Bob");

        assertEquals(3, transport.requests.size());
        assertEquals("POST", transport.requests.get(2).method());
        assertEquals("/rest/v1/geochallenge_friendships", transport.requests.get(2).uri().getPath());
    }

    @Test
    void throwsNoSuchElementWhenFriendUsernameNotFound() {
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, "[]"));
        SupabaseFriendshipRepository repository = repository(transport);

        assertThrows(NoSuchElementException.class, () -> repository.addFriend(USER_ID, "missing_user"));
    }

    @Test
    void rejectsSelfFriending() {
        String selfLookup = "[{\"user_id\":\"" + USER_ID + "\",\"username\":\"me\",\"display_name\":\"Me\"}]";
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, selfLookup));
        SupabaseFriendshipRepository repository = repository(transport);

        assertThrows(IllegalArgumentException.class, () -> repository.addFriend(USER_ID, "me"));
    }

    @Test
    void removesFriendWithDeleteRequest() {
        FakeTransport transport = new FakeTransport(new HttpResponseData(204, ""));
        SupabaseFriendshipRepository repository = repository(transport);

        repository.removeFriend(USER_ID, FRIEND_ID);

        assertEquals(1, transport.requests.size());
        assertEquals("DELETE", transport.requests.get(0).method());
        assertEquals("/rest/v1/geochallenge_friendships", transport.requests.get(0).uri().getPath());
    }

    @Test
    void parsesFriendshipsDirectly() {
        String friendshipsJson = "[{"
                + "\"requester_id\":\"" + USER_ID + "\","
                + "\"addressee_id\":\"" + FRIEND_ID + "\","
                + "\"status\":\"accepted\","
                + "\"created_at\":\"2026-11-29T12:00:00Z\""
                + "}]";
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, friendshipsJson));
        SupabaseFriendshipRepository repository = repository(transport);

        List<Friendship> friendships = repository.friendsOf(USER_ID);
        assertEquals(1, friendships.size());
        assertEquals(Friendship.Status.ACCEPTED, friendships.get(0).getStatus());
    }

    @Test
    void conflictDuringInsertIsReportedAsAlreadyFriends() {
        HttpResponseData found = new HttpResponseData(200, "[{\"user_id\":\"" + FRIEND_ID + "\"}]");
        FakeTransport transport = new FakeTransport(found, new HttpResponseData(200, "[]"),
                new HttpResponseData(409, "{}"));
        assertThrows(IllegalStateException.class, () -> repository(transport).addFriend(USER_ID, "bob"));
        assertEquals(3, transport.requests.size());
    }

    @Test
    void failedDuplicateCheckStopsBeforeInsert() {
        HttpResponseData found = new HttpResponseData(200, "[{\"user_id\":\"" + FRIEND_ID + "\"}]");
        FakeTransport transport = new FakeTransport(found, new HttpResponseData(503, "{}"));
        assertThrows(DataAccessException.class, () -> repository(transport).addFriend(USER_ID, "bob"));
        assertEquals(2, transport.requests.size());
        assertTrue(transport.requests.stream().allMatch(request -> "GET".equals(request.method())));
    }

    @Test
    void unreadableListAndRejectedDeleteAreReportedToTheCaller() {
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, "{}"), new HttpResponseData(403, "{}"));
        SupabaseFriendshipRepository repository = repository(transport);
        assertThrows(DataAccessException.class, () -> repository.friendProfilesOf(USER_ID));
        assertThrows(DataAccessException.class, () -> repository.removeFriend(USER_ID, FRIEND_ID));
        assertEquals(2, transport.requests.size());
    }

    private static SupabaseFriendshipRepository repository(FakeTransport transport) {
        SupabaseConfiguration config = new SupabaseConfiguration("https://project.supabase.co", "publishable-key");
        SupabaseSessionStore sessionStore = new SupabaseSessionStore();
        sessionStore.setAccessToken("token-abc");
        return new SupabaseFriendshipRepository(config, transport, sessionStore);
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
