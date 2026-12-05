package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.frameworksanddrivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.LeaderboardController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.LeaderboardPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.ResultViewModel;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.GetLeaderboardInputData;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.GetLeaderboardOutputData;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.LeaderboardScope;
import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LeaderboardRetryTest {
  private LeaderboardView view;
  private final List<GetLeaderboardInputData> requests = new ArrayList<>();

  @Test
  void comparingAfterTorontoMidnightLoadsTheScoredDayAndHomeStillOpensToday() throws Exception {
    LocalDate challengeDate = LocalDate.of(2026, 12, 4);
    Clock afterMidnight = Clock.fixed(Instant.parse("2026-12-05T05:01:00Z"), ZoneOffset.UTC);
    BlockingQueue<LocalDate> requested = new LinkedBlockingQueue<>();
    LeaderboardController controller =
        new LeaderboardController(input -> requested.add(input.getChallengeDate()));
    SwingUtilities.invokeAndWait(
        () -> {
          view =
              new LeaderboardView(
                  controller,
                  new LeaderboardViewModel(),
                  new InMemoryUserSession(),
                  screen -> {},
                  afterMidnight);
          FinalResultView summary =
              new FinalResultView(new ResultViewModel(), challengeDate, view::refresh, () -> {});
          findButton(summary, "Leaderboard").doClick(0);
        });
    assertEquals(challengeDate, requested.poll(5, TimeUnit.SECONDS));
    SwingUtilities.invokeAndWait(view::refresh);
    assertEquals(LocalDate.of(2026, 12, 5), requested.poll(5, TimeUnit.SECONDS));
    assertTrue(requested.isEmpty());
  }

  @ParameterizedTest
  @ValueSource(strings = {"Friends", "<"})
  void refreshRetriesTheScopeAndDateThatFailed(String selection) throws Exception {
    LeaderboardViewModel model = new LeaderboardViewModel();
    LeaderboardPresenter presenter = new LeaderboardPresenter(model);
    LeaderboardController controller =
        new LeaderboardController(
            input -> {
              requests.add(input);
              if (requests.size() == 2) {
                presenter.prepareFailView("Offline");
              } else {
                presenter.prepareSuccessView(
                    new GetLeaderboardOutputData(
                        input.getChallengeDate(),
                        input.getScope(),
                        List.of(),
                        input.getRequesterUserId()));
              }
            });
    Clock clock = Clock.fixed(Instant.parse("2026-12-04T17:00:00Z"), ZoneOffset.UTC);
    SwingUtilities.invokeAndWait(
        () ->
            view =
                new LeaderboardView(
                    controller, model, new InMemoryUserSession(), screen -> {}, clock));
    clickAndWaitForLoad("Refresh");
    clickAndWaitForLoad(selection);
    assertEquals("Offline", model.getErrorMessage());
    clickAndWaitForLoad("Refresh");

    assertEquals(3, requests.size());
    GetLeaderboardInputData failed = requests.get(1);
    assertEquals(
        selection.equals("Friends") ? LeaderboardScope.FRIENDS : LeaderboardScope.GLOBAL,
        failed.getScope());
    assertEquals(
        LocalDate.of(2026, 12, selection.equals("Friends") ? 4 : 3), failed.getChallengeDate());
    assertEquals(failed.getScope(), requests.get(2).getScope());
    assertEquals(failed.getChallengeDate(), requests.get(2).getChallengeDate());
    assertTrue(model.getErrorMessage().isEmpty());
  }

  private void clickAndWaitForLoad(String label) throws Exception {
    CountDownLatch finished = new CountDownLatch(1);
    SwingUtilities.invokeAndWait(
        () -> {
          JButton refresh = findButton(view, "Refresh");
          JButton action = findButton(view, label);
          assertNotNull(refresh);
          assertNotNull(action);
          assertTrue(action.isEnabled());
          refresh.addPropertyChangeListener(
              "enabled",
              event -> {
                if (refresh.isEnabled()) {
                  finished.countDown();
                }
              });
          action.doClick(0);
        });
    assertTrue(finished.await(5, TimeUnit.SECONDS), "Leaderboard did not finish loading");
  }

  private static JButton findButton(Container parent, String text) {
    for (Component child : parent.getComponents()) {
      if (child instanceof JButton && text.equals(((JButton) child).getText())) {
        return (JButton) child;
      }
      if (child instanceof Container) {
        JButton button = findButton((Container) child, text);
        if (button != null) {
          return button;
        }
      }
    }
    return null;
  }
}
