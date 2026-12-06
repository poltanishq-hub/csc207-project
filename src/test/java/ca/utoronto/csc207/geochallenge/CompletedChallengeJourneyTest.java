package ca.utoronto.csc207.geochallenge;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.await;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.click;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.components;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.hasLabel;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryFriendshipRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryLeaderboardRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.ChallengeGameView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.HomeView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.LeaderboardView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.LoginView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.MainFrame;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.testing.OfflineRoundMap;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthGateway;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthenticationResult;
import ca.utoronto.csc207.geochallenge.usecases.auth.LoginRequest;
import ca.utoronto.csc207.geochallenge.usecases.auth.RegistrationRequest;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The application window and player-facing controls run against local provider fixtures. */
class CompletedChallengeJourneyTest {
  private final PlayerProfile player = new PlayerProfile(UUID.randomUUID(), "traveler", "Traveler");
  private final InMemoryResultRepository results = new InMemoryResultRepository();
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T15:00:00Z"), ZoneOffset.UTC);
  private final AtomicInteger mapOpens = new AtomicInteger();
  private OfflineRoundMap map;
  private MainFrame frame;

  @AfterEach
  void closeWindow() throws Exception {
    if (frame != null) {
      onEdt(
          () -> {
            frame.dispose();
            return null;
          });
    }
    if (map != null) {
      map.close();
    }
  }

  @Test
  void playerCanFinishReviewAllFiveRoundsAndReopenTheSameScoreAfterLogin() throws Exception {
    assumeFalse(
        GraphicsEnvironment.isHeadless(), "The full application window needs a desktop display");
    InMemoryFriendshipRepository friends = new InMemoryFriendshipRepository();
    frame =
        onEdt(
            () ->
                Main.createMainFrame(
                    new ReturningAccount(),
                    results,
                    friends,
                    new InMemoryLeaderboardRepository(friends),
                    clock,
                    (id, gameClock, repository, home, leaderboard) ->
                        GameComposition.createGame(
                            id,
                            gameClock,
                            repository,
                            () -> target -> OfflineRoundMap.photo(),
                            changed -> {
                              mapOpens.incrementAndGet();
                              map = new OfflineRoundMap(changed);
                              return map;
                            },
                            home,
                            result -> GameComposition.resultView(result, home, leaderboard))));
    HomeView home = login();
    awaitButton(home, "Play today's challenge");
    click(home, "Play today's challenge");
    ChallengeGameView game = activeCard(ChallengeGameView.class);
    for (int round = 1; round <= 5; round++) {
      awaitButton(game, "Show map");
      String heading = "Round " + round + " of 5";
      assertTrue(onEdt(() -> hasLabel(game, heading)));
      click(game, "Show map");
      boolean perfect = round % 2 == 1;
      GeoPoint selection = perfect ? OfflineRoundMap.POSITION : new GeoPoint(-43, 101);
      onEdt(
          () -> {
            map.select(selection);
            return null;
          });
      awaitButton(game, "Confirm guess");
      click(game, "Confirm guess");
      assertTrue(
          onEdt(() -> hasLabel(game, "Points: " + String.format("%,d", perfect ? 5000 : 0))));
      if (round < 5) {
        click(game, "Next round");
      }
    }
    awaitButton(game, "View final results");
    click(game, "View final results");
    FinalResultView summary = summaryIn(game);
    List<List<Object>> original = breakdown(summary);
    assertEquals(5, original.size());
    for (int i = 0; i < 5; i++) {
      assertEquals(i + 1, original.get(i).get(0));
      assertEquals(String.format("%,d", i % 2 == 0 ? 5000 : 0), original.get(i).get(4));
      assertEquals(
          i % 2 == 0
              ? String.format("%.2f, %.2f", 43.0, -79.0)
              : String.format("%.2f, %.2f", -43.0, 101.0),
          original.get(i).get(2));
    }
    assertEquals(
        15000,
        results.resultFor(player.getUserId(), LocalDate.now(clock)).orElseThrow().getTotalScore());
    click(summary, "Home");
    awaitButton(home, "View today's results");
    click(home, "Log out");
    home = login();
    awaitButton(home, "View today's results");
    click(home, "View today's results");
    FinalResultView reopened = summaryIn(activeCard(ChallengeGameView.class));
    assertEquals(original, breakdown(reopened));
    assertEquals(1, mapOpens.get());
    click(reopened, "Leaderboard");
    LeaderboardView board = activeCard(LeaderboardView.class);
    assertTrue(onEdt(() -> hasLabel(board, "Date: 2026-12-04")));
    click(board, "Back to Home");
    awaitButton(activeCard(HomeView.class), "View today's results");
  }

  private HomeView login() throws Exception {
    LoginView login = activeCard(LoginView.class);
    onEdt(
        () -> {
          components(login, JTextField.class).get(0).setText("traveler@example.com");
          components(login, JPasswordField.class).get(0).setText("password1");
          return null;
        });
    click(login, "Log in");
    return activeCard(HomeView.class);
  }

  private <T extends JPanel> T activeCard(Class<T> type) throws Exception {
    await(
        type.getSimpleName(),
        () -> components(frame.getContentPane(), type).stream().anyMatch(JPanel::isVisible));
    return onEdt(
        () ->
            components(frame.getContentPane(), type).stream()
                .filter(JPanel::isVisible)
                .findFirst()
                .orElseThrow());
  }

  private static void awaitButton(Container screen, String label) throws Exception {
    await(
        label,
        () ->
            components(screen, JButton.class).stream()
                .anyMatch(b -> b.isEnabled() && label.equals(b.getText())));
  }

  private static FinalResultView summaryIn(ChallengeGameView game) throws Exception {
    await("final summary", () -> !components(game, FinalResultView.class).isEmpty());
    FinalResultView view = onEdt(() -> components(game, FinalResultView.class).get(0));
    await(
        "score and five rows",
        () ->
            hasLabel(view, String.format("%,d", 15000) + " / 25,000")
                && components(view, JTable.class).get(0).getRowCount() == 5);
    return view;
  }

  private static List<List<Object>> breakdown(FinalResultView summary) throws Exception {
    return onEdt(
        () -> {
          JTable table = components(summary, JTable.class).get(0);
          List<List<Object>> rows = new ArrayList<>();
          for (int r = 0; r < table.getRowCount(); r++) {
            List<Object> cells = new ArrayList<>();
            for (int c = 0; c < table.getColumnCount(); c++) {
              cells.add(table.getValueAt(r, c));
            }
            rows.add(cells);
          }
          return rows;
        });
  }

  private final class ReturningAccount implements AuthGateway {
    public AuthenticationResult register(RegistrationRequest request) {
      return fail("Unexpected signup");
    }

    public AuthenticationResult login(LoginRequest request) {
      assertEquals("traveler@example.com", request.getEmail());
      return AuthenticationResult.success(player);
    }

    public void logout() {}
  }
}
