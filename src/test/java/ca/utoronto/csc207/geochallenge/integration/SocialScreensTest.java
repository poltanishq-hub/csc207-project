package ca.utoronto.csc207.geochallenge.integration;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.await;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.button;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.click;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.components;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.hasLabel;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryFriendshipRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryLeaderboardRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.FriendsView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.LeaderboardView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.FriendsController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.LeaderboardController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.FriendsPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.LeaderboardPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsInteractor;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.GetLeaderboardInteractor;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SocialScreensTest {
  private final InMemoryFriendshipRepository friendships = new InMemoryFriendshipRepository();
  private final InMemoryLeaderboardRepository rankings =
      new InMemoryLeaderboardRepository(friendships);
  private final InMemoryUserSession session = new InMemoryUserSession();
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T15:00:00Z"), ZoneOffset.UTC);
  private final AtomicReference<AppScreen> destination = new AtomicReference<>();
  private PlayerProfile alex;
  private PlayerProfile blair;
  private FriendsView friends;
  private LeaderboardView leaderboard;
  private JTable friendsTable;
  private JTable scores;
  private JTextField username;

  @BeforeEach
  void setUp() throws Exception {
    alex = player("alex", 300);
    blair = player("blair", 400);
    session.start(alex);
    player("casey", 500);
    onEdt(
        () -> {
          FriendsViewModel list = new FriendsViewModel();
          friends =
              new FriendsView(
                  new FriendsController(
                      new ManageFriendsInteractor(friendships, new FriendsPresenter(list))),
                  list,
                  session,
                  destination::set);
          LeaderboardViewModel board = new LeaderboardViewModel();
          leaderboard =
              new LeaderboardView(
                  new LeaderboardController(
                      new GetLeaderboardInteractor(rankings, new LeaderboardPresenter(board))),
                  board,
                  session,
                  destination::set,
                  clock);
          friendsTable = components(friends, JTable.class).get(0);
          scores = components(leaderboard, JTable.class).get(0);
          username = components(friends, JTextField.class).get(0);
          return null;
        });
  }

  private PlayerProfile player(String name, int points) {
    PlayerProfile player = new PlayerProfile(UUID.randomUUID(), name, name);
    friendships.registerProfile(player);
    rankings.registerProfile(player);
    List<RoundResult> rounds = new ArrayList<>();
    for (int r = 1; r <= 5; r++) {
      rounds.add(new RoundResult(r, "place-" + r, new GeoPoint(1, 2), 3, points));
    }
    rankings.addResult(
        new DailyResult(
            null, player.getUserId(), LocalDate.now(clock), rounds, points * 5, clock.instant()));
    return player;
  }

  private void load(JPanel screen, String action) throws Exception {
    click(screen, action);
    await(action + " to finish", () -> button(screen, "Refresh").isEnabled());
  }

  @Test
  void addingAndRemovingPlayerUpdatesTheFriendsRankingAndRetainsGlobalScores() throws Exception {
    load(friends, "Refresh");
    assertTrue(onEdt(() -> hasLabel(friends, "You have not added any friends yet.")));
    load(leaderboard, "Refresh");
    assertEquals(3, onEdt(scores::getRowCount));
    assertEquals("casey (@casey)", onEdt(() -> scores.getValueAt(0, 1)));
    load(leaderboard, "Friends");
    assertEquals(1, onEdt(scores::getRowCount));
    onEdt(
        () -> {
          username.setText(" BLAIR ");
          return null;
        });
    load(friends, "Add Friend");
    assertEquals(0, onEdt(friendsTable::getRowCount));
    load(leaderboard, "Refresh");
    assertEquals(1, onEdt(scores::getRowCount));
    switchAccount(blair);
    load(friends, "Accept");
    switchAccount(alex);
    assertEquals("@blair", onEdt(() -> friendsTable.getValueAt(0, 1)));
    assertEquals("", onEdt(username::getText));
    load(leaderboard, "Refresh");
    assertEquals(2, onEdt(scores::getRowCount));
    assertEquals("blair (@blair)", onEdt(() -> scores.getValueAt(0, 1)));
    assertEquals("alex (@alex) [You]", onEdt(() -> scores.getValueAt(1, 1)));
    onEdt(
        () -> {
          scores.setRowSelectionInterval(0, 0);
          assertEquals(2000, scores.getValueAt(0, 7));
          assertTrue(
              components(leaderboard, JLabel.class).stream()
                  .anyMatch(label -> label.getText().contains("R5: 400 pts (3.0 km)")));
          friendsTable.setRowSelectionInterval(0, 0);
          return null;
        });
    load(friends, "Remove Selected");
    assertEquals(0, onEdt(friendsTable::getRowCount));
    assertFalse(onEdt(() -> button(friends, "Remove Selected").isEnabled()));
    load(leaderboard, "Refresh");
    assertEquals(1, onEdt(scores::getRowCount));
    load(leaderboard, "Global");
    assertEquals(3, onEdt(scores::getRowCount));
  }

  private void switchAccount(PlayerProfile profile) throws Exception {
    session.clear();
    session.start(profile);
    load(friends, "Refresh");
  }

  @Test
  void readdingAfterRemovalBlocksReverseRequestsAndClearsThePreviousSearch() throws Exception {
    load(friends, "Refresh");
    typeUsername("blair");
    load(friends, "Add Friend");
    switchAccount(blair);
    load(friends, "Accept");
    onEdt(
        () -> {
          friendsTable.setRowSelectionInterval(0, 0);
          return null;
        });
    load(friends, "Remove Selected");
    typeUsername("alex");
    load(friends, "Add Friend");
    typeUsername("casey");
    switchAccount(alex);
    assertEquals("", onEdt(username::getText));
    assertEquals(0, onEdt(friendsTable::getRowCount));
    typeUsername(" BLAIR ");
    assertFalse(onEdt(() -> button(friends, "Add Friend").isEnabled()));
    onEdt(
        () -> {
          username.postActionEvent();
          return null;
        });
    assertEquals(1, friendships.listFor(alex.getUserId()).getRequests().size());
    load(friends, "Accept");
    assertEquals("@blair", onEdt(() -> friendsTable.getValueAt(0, 1)));
    switchAccount(blair);
    assertEquals("@alex", onEdt(() -> friendsTable.getValueAt(0, 1)));
  }

  private void typeUsername(String text) throws Exception {
    onEdt(
        () -> {
          username.setText(text);
          return null;
        });
  }

  @Test
  void invalidSearchKeepsTheInputAndDoesNotCreateFriendship() throws Exception {
    for (String name : List.of("", "missing", "alex")) {
      onEdt(
          () -> {
            username.setText(name);
            username.postActionEvent();
            return null;
          });
      await("friend search", () -> button(friends, "Refresh").isEnabled());
      assertEquals(name, onEdt(username::getText));
      String message =
          name.isEmpty()
              ? "Enter a username to add as a friend."
              : name.equals("alex")
                  ? "You cannot add yourself as a friend."
                  : "No player found with username \"missing\".";
      assertTrue(onEdt(() -> hasLabel(friends, message)));
      assertEquals(0, onEdt(friendsTable::getRowCount));
    }
    click(friends, "Leaderboard");
    assertEquals(AppScreen.LEADERBOARD, destination.get());
    click(leaderboard, "Manage Friends");
    assertEquals(AppScreen.FRIENDS, destination.get());
    click(friends, "Back to Home");
    assertEquals(AppScreen.HOME, destination.get());
  }
}
