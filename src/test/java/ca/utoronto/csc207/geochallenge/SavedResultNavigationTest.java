package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.ChallengeGameView;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.DailyGameSession;
import org.junit.jupiter.api.Test;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.ResultRepository;
import java.time.LocalDate;
import java.util.Optional;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.*;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SavedResultNavigationTest {
    private final UUID player = UUID.randomUUID();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T17:00:00Z"), ZoneOffset.UTC);
    private final InMemoryResultRepository results = new InMemoryResultRepository();

    @Test
    void savedResultOpensWithoutLookingUpEitherGoogleKey() throws Exception {
        DailyResult saved = completeGame();
        AtomicInteger keyLookups = new AtomicInteger();
        CompletableFuture<DailyResult> opened = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> GameComposition.createWithGoogle(
                new DailyGameSession(player, clock, results), key -> {
                    keyLookups.incrementAndGet();
                    return null;
                }, () -> {}, result -> {
                    opened.complete(result);
                    return new JPanel();
                }));
        assertEquals(saved, opened.get(5, TimeUnit.SECONDS));
        assertEquals(0, keyLookups.get());
    }

    @Test
    void returningPlayerSeesTheFiveSavedRoundsIncludingAMissedGuess() throws Exception {
        DailyResult saved = completeGame();
        CompletableFuture<FinalResultView> opened = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> {
            ChallengeGameView game = GameComposition.create(new DailyGameSession(player, clock, results),
                    () -> {}, () -> {});
            game.addContainerListener(new ContainerAdapter() {
                @Override
                public void componentAdded(ContainerEvent event) {
                    if (event.getChild() instanceof FinalResultView) {
                        opened.complete((FinalResultView) event.getChild());
                    }
                }
            });
        });
        FinalResultView summary = opened.get(5, TimeUnit.SECONDS);
        SwingUtilities.invokeAndWait(() -> {
            JTable table = findTable(summary);
            assertNotNull(table);
            assertEquals(5, table.getRowCount());
            DailyGameSession session = new DailyGameSession(player, clock, results);
            for (int row = 0; row < 5; row++) {
                assertEquals(row + 1, table.getValueAt(row, 0));
                assertEquals(session.target(row + 1).name, table.getValueAt(row, 1));
                assertEquals(String.format("%,d", saved.getRoundResults().get(row).getScore()),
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
        ResultRepository intermittent = new ResultRepository() {
            public Optional<DailyResult> resultFor(UUID userId, LocalDate date) {
                if (lookups.incrementAndGet() == 1) throw new IllegalStateException("Offline");
                return results.resultFor(userId, date);
            }

            public void saveCompletedResult(DailyResult unexpected) {
                fail("A returning player must not save a second score");
            }
        };
        CompletableFuture<DailyResult> opened = new CompletableFuture<>();
        ChallengeGameView screen = onEdt(() -> GameComposition.createWithGoogle(
                new DailyGameSession(player, clock, intermittent), key -> fail("Unexpected Google setup"),
                () -> {}, result -> {
                    opened.complete(result);
                    return new JPanel();
                }));
        await("lookup error", () -> hasLabel(screen, "Could not check today's result. Check your connection."));
        click(screen, "Retry");
        assertEquals(saved, opened.get(5, TimeUnit.SECONDS));
        assertEquals(2, lookups.get());
    }

    private DailyResult completeGame() {
        DailyGameSession game = new DailyGameSession(player, clock, results);
        for (int round = 1; round <= 5; round++) {
            GeoPoint target = game.target(round).searchPoint;
            game.finishRound(round, round == 3 ? null : target, target);
        }
        return game.save();
    }

    private static JTable findTable(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JTable) return (JTable) child;
            if (child instanceof Container) {
                JTable table = findTable((Container) child);
                if (table != null) return table;
            }
        }
        return null;
    }
}
