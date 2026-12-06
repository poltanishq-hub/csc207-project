package ca.utoronto.csc207.geochallenge;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.await;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.click;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.hasLabel;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.ChallengeGameView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.RoundResultPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.FinishRoundInputData;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ResultRepository;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class SavedResultNavigationTest {
  private final UUID player = UUID.randomUUID();
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T17:00:00Z"), ZoneOffset.UTC);
  private final InMemoryResultRepository results = new InMemoryResultRepository();

  @Test
  void savedResultOpensWithoutInitializingMapillary() throws Exception {
    DailyResult saved = completeGame();
    AtomicInteger photoInitializations = new AtomicInteger();
    CompletableFuture<DailyResult> opened = new CompletableFuture<>();
    SwingUtilities.invokeAndWait(
        () ->
            GameComposition.createGame(
                player,
                clock,
                results,
                () -> {
                  photoInitializations.incrementAndGet();
                  return null;
                },
                changed -> fail("A saved result should open without initializing the map"),
                () -> {},
                result -> {
                  opened.complete(result);
                  return new JPanel();
                }));
    assertEquals(saved, opened.get(5, TimeUnit.SECONDS));
    assertEquals(0, photoInitializations.get());
  }

  @Test
  void returningPlayerSeesTheFiveSavedRoundsIncludingMissedGuess() throws Exception {
    DailyResult saved = completeGame();
    CompletableFuture<FinalResultView> opened = new CompletableFuture<>();
    SwingUtilities.invokeAndWait(
        () -> {
          ChallengeGameView game =
              GameComposition.create(player, clock, results, () -> {}, date -> {});
          game.addContainerListener(
              new ContainerAdapter() {
                @Override
                public void componentAdded(ContainerEvent event) {
                  if (event.getChild() instanceof FinalResultView) {
                    opened.complete((FinalResultView) event.getChild());
                  }
                }
              });
        });
    FinalResultView summary = opened.get(5, TimeUnit.SECONDS);
    SwingUtilities.invokeAndWait(
        () -> {
          JTable table = findTable(summary);
          assertNotNull(table);
          assertEquals(5, table.getRowCount());
          for (int row = 0; row < 5; row++) {
            assertEquals(row + 1, table.getValueAt(row, 0));
            assertEquals(
                ChallengeTarget.forDate(LocalDate.now(clock)).get(row).name,
                table.getValueAt(row, 1));
            assertEquals(
                String.format("%,d", saved.getRoundResults().get(row).getScore()),
                table.getValueAt(row, 4));
          }
          assertEquals("No guess", table.getValueAt(2, 2));
          assertEquals("—", table.getValueAt(2, 3));
        });
  }

  @Test
  void retryingSavedResultLookupReopensTheSummaryWithoutStartingAnotherRound() throws Exception {
    DailyResult saved = completeGame();
    AtomicInteger lookups = new AtomicInteger();
    ResultRepository intermittent =
        new ResultRepository() {
          public Optional<DailyResult> resultFor(UUID userId, LocalDate date) {
            if (lookups.incrementAndGet() == 1) {
              throw new IllegalStateException("Offline");
            }
            return results.resultFor(userId, date);
          }

          public void saveCompletedResult(DailyResult unexpected) {
            fail("A returning player must not save a second score");
          }
        };
    CompletableFuture<DailyResult> opened = new CompletableFuture<>();
    ChallengeGameView screen =
        onEdt(
            () ->
                GameComposition.createGame(
                    player,
                    clock,
                    intermittent,
                    () -> fail("Unexpected photo initialization"),
                    changed -> fail("A saved result should open without initializing the map"),
                    () -> {},
                    result -> {
                      opened.complete(result);
                      return new JPanel();
                    }));
    await(
        "lookup error",
        () -> hasLabel(screen, "Could not check today's result. Check your connection."));
    click(screen, "Retry");
    assertEquals(saved, opened.get(5, TimeUnit.SECONDS));
    assertEquals(2, lookups.get());
  }

  private DailyResult completeGame() {
    RoundViewModel model = new RoundViewModel();
    DailyGameSession game =
        new DailyGameSession(
            player,
            clock,
            results,
            () -> target -> fail("Unexpected photo"),
            new RoundResultPresenter(model, Runnable::run));
    for (int round = 1; round <= 5; round++) {
      GeoPoint target = ChallengeTarget.forDate(LocalDate.now(clock)).get(round - 1).searchPoint;
      game.finishRound(new FinishRoundInputData(round, round == 3 ? null : target, target));
    }
    game.saveGame();
    return model.getSavedResult();
  }

  private static JTable findTable(Container parent) {
    for (Component child : parent.getComponents()) {
      if (child instanceof JTable) {
        return (JTable) child;
      }
      if (child instanceof Container) {
        JTable table = findTable((Container) child);
        if (table != null) {
          return table;
        }
      }
    }
    return null;
  }
}
