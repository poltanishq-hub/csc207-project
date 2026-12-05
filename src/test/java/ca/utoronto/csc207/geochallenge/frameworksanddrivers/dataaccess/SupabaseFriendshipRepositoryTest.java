package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.Friendship;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.FriendsPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.usecases.friends.AddFriendInputData;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendsList;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsInteractor;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SupabaseFriendshipRepositoryTest {
  private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID FRIEND_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

  @Test
  void loadsAcceptedFriendshipsAndProfiles() {
    String profilesJson =
        "[{\"status\":\"accepted\",\"user_id\":\""
            + FRIEND_ID
            + "\",\"username\":\"bob\",\"display_name\":\"Bob\"}]";
    FakeTransport transport = new FakeTransport(new HttpResponseData(200, profilesJson));
    SupabaseFriendshipRepository repository = repository(transport);

    List<PlayerProfile> profiles = repository.friendProfilesOf(USER_ID);

    assertEquals(1, profiles.size());
    assertEquals("bob", profiles.get(0).getUsername());
    assertEquals("Bob", profiles.get(0).getDisplayName());
    assertEquals("/rest/v1/geochallenge_friend_list", transport.requests.get(0).uri().getPath());
  }

  @Test
  void readsThePendingRowsWithTheirDatabaseIdAndDirection() {
    UUID requestId = UUID.randomUUID();
    String pending =
        "[{\"id\":\""
            + requestId
            + "\",\"status\":\"pending\",\"user_id\":\""
            + FRIEND_ID
            + "\",\"addressee_id\":\""
            + USER_ID
            + "\",\"username\":\"bob\",\"display_name\":\"Bob\"}]";
    FriendsList list =
        repository(new FakeTransport(new HttpResponseData(200, pending))).listFor(USER_ID);
    assertTrue(list.getFriends().isEmpty());
    FriendsList.Request request = list.getRequests().get(0);
    assertEquals(requestId, request.getId());
    assertTrue(request.isIncoming());
    assertEquals(FRIEND_ID, request.getOtherPlayer().getUserId());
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
  void sendsRequestAfterUsernameLookup() {
    String profileLookup =
        "[{\"user_id\":\"" + FRIEND_ID + "\",\"username\":\"bob\",\"display_name\":\"Bob\"}]";
    FakeTransport transport =
        new FakeTransport(new HttpResponseData(200, profileLookup), new HttpResponseData(201, ""));
    SupabaseFriendshipRepository repository = repository(transport);

    repository.addFriend(USER_ID, "Bob");

    assertEquals(2, transport.requests.size());
    assertEquals("POST", transport.requests.get(1).method());
    assertEquals("/rest/v1/geochallenge_friendships", transport.requests.get(1).uri().getPath());
  }

  @Test
  void throwsNoSuchElementWhenFriendUsernameNotFound() {
    FakeTransport transport = new FakeTransport(new HttpResponseData(200, "[]"));
    SupabaseFriendshipRepository repository = repository(transport);

    assertThrows(NoSuchElementException.class, () -> repository.addFriend(USER_ID, "missing_user"));
  }

  @Test
  void rejectsSelfFriending() {
    String selfLookup =
        "[{\"user_id\":\"" + USER_ID + "\",\"username\":\"me\",\"display_name\":\"Me\"}]";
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
  void requestChangesTargetOnlyTheOriginalPendingRow() {
    UUID requestId = UUID.randomUUID();
    FakeTransport transport =
        new FakeTransport(new HttpResponseData(200, "[]"), new HttpResponseData(200, "[{}]"));
    SupabaseFriendshipRepository repository = repository(transport);
    assertThrows(NoSuchElementException.class, () -> repository.acceptRequest(USER_ID, requestId));
    repository.dismissRequest(USER_ID, requestId);

    HttpRequest accept = transport.requests.get(0);
    assertEquals("PATCH", accept.method());
    assertTrue(accept.uri().getQuery().contains("addressee_id=eq." + USER_ID));
    HttpRequest dismiss = transport.requests.get(1);
    assertEquals("DELETE", dismiss.method());
    for (HttpRequest request : transport.requests) {
      assertTrue(request.uri().getQuery().contains("id=eq." + requestId));
      assertTrue(request.uri().getQuery().contains("status=eq.pending"));
    }
  }

  @Test
  void parsesFriendshipsDirectly() {
    String friendshipsJson =
        "[{"
            + "\"requester_id\":\""
            + USER_ID
            + "\","
            + "\"addressee_id\":\""
            + FRIEND_ID
            + "\","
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
    FakeTransport transport =
        new FakeTransport(found, new HttpResponseData(409, "{\"code\":\"23505\"}"));
    assertThrows(
        IllegalStateException.class, () -> repository(transport).addFriend(USER_ID, "bob"));
    assertEquals(2, transport.requests.size());
  }

  @Test
  void savedRequestSurvivesRefreshFailureAndDuplicateRetry() {
    UUID id = UUID.randomUUID();
    HttpResponseData found = new HttpResponseData(200, "[{\"user_id\":\"" + FRIEND_ID + "\"}]");
    String pending =
        "[{\"id\":\""
            + id
            + "\",\"user_id\":\""
            + FRIEND_ID
            + "\",\"addressee_id\":\""
            + FRIEND_ID
            + "\",\"status\":\"pending\",\"username\":\"bob\",\"display_name\":\"Bob\"}]";
    FakeTransport transport =
        new FakeTransport(
            found,
            new HttpResponseData(201, ""),
            new HttpResponseData(503, "{}"),
            found,
            new HttpResponseData(409, "{\"code\":\"23505\"}"),
            new HttpResponseData(200, pending));
    FriendsViewModel model = new FriendsViewModel();
    ManageFriendsInteractor interactor =
        new ManageFriendsInteractor(repository(transport), new FriendsPresenter(model));
    AddFriendInputData input = new AddFriendInputData(USER_ID, "bob");

    interactor.addFriend(input);
    assertEquals(
        "Friend request sent to bob. Could not load your friends list. Please try again.",
        model.getErrorMessage());
    interactor.addFriend(input);
    assertEquals("", model.getErrorMessage());
    assertEquals(1, model.getRequests().size());
    assertEquals(id, model.getRequests().get(0).getId());
  }

  @Test
  void failedUsernameLookupStopsBeforeInsert() {
    FakeTransport transport = new FakeTransport(new HttpResponseData(503, "{}"));
    assertThrows(DataAccessException.class, () -> repository(transport).addFriend(USER_ID, "bob"));
    assertEquals(1, transport.requests.size());
    assertEquals("GET", transport.requests.get(0).method());
  }

  @Test
  void unreadableListAndRejectedDeleteAreReportedToTheCaller() {
    FakeTransport transport =
        new FakeTransport(new HttpResponseData(200, "{}"), new HttpResponseData(403, "{}"));
    SupabaseFriendshipRepository repository = repository(transport);
    assertThrows(DataAccessException.class, () -> repository.friendProfilesOf(USER_ID));
    assertThrows(DataAccessException.class, () -> repository.removeFriend(USER_ID, FRIEND_ID));
    assertEquals(2, transport.requests.size());
  }

  private static SupabaseFriendshipRepository repository(FakeTransport transport) {
    SupabaseConfiguration config =
        new SupabaseConfiguration("https://project.supabase.co", "publishable-key");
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
