package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.fail;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.RoundResultView;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ResultRepository;
import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class FinalScoreRetryTest {
  private ChallengeGameView view;
  private JButton action;
  private JLabel message;

  @Test
  void retryClearsTheSaveWarningAndKeepsTheFinalRoundReveal() throws Exception {
    AtomicInteger attempts = new AtomicInteger();
    AtomicReference<DailyResult> stored = new AtomicReference<>();
    ResultRepository repository =
        new ResultRepository() {
          public Optional<DailyResult> resultFor(UUID player, LocalDate date) {
            return Optional.ofNullable(stored.get());
          }

          public void saveCompletedResult(DailyResult result) {
            if (attempts.incrementAndGet() == 1) {
              throw new IllegalStateException("Offline");
            }
            stored.set(result);
          }
        };
    DailyGameSession session =
        new DailyGameSession(UUID.randomUUID(), Clock.systemUTC(), repository);
    GeoPoint point = new GeoPoint(43, -79);
    for (int round = 1; round < 5; round++) {
      session.finishRound(round, point, point);
    }
    RoundResult finalRound = session.finishRound(5, null, point);
    BlockingQueue<String> actions = new LinkedBlockingQueue<>();
    AtomicReference<DailyResult> opened = new AtomicReference<>();
    SwingUtilities.invokeAndWait(
        () -> {
          // The session is already complete. Keep the initial game lookup independent of Google
          // Maps.
          view =
              new ChallengeGameView(
                  session,
                  target -> fail("Unexpected photo request"),
                  changed -> {
                    throw new IOException("No map in this test");
                  },
                  () -> {},
                  result -> {
                    opened.set(result);
                    return new JPanel();
                  });
          action = find(view, JButton.class, b -> b.getText().equals("Loading…"));
          message =
              find(view, JLabel.class, l -> l.getText().equals("Checking your daily result…"));
          assertNotNull(action);
          assertNotNull(message);
          action.addPropertyChangeListener("text", e -> actions.add((String) e.getNewValue()));
        });
    assertEquals("Retry", actions.poll(5, TimeUnit.SECONDS)); // Initial map lookup finished.
    SwingUtilities.invokeAndWait(
        () -> {
          view.showRoundResult(finalRound);
          assertMissedRoundIsVisible(session.target(5).name);
        });
    assertEquals("Saving score…", actions.poll(5, TimeUnit.SECONDS));
    assertEquals("Retry", actions.poll(5, TimeUnit.SECONDS));
    SwingUtilities.invokeAndWait(
        () -> {
          assertEquals("Your score could not be saved. Retry before leaving.", message.getText());
          assertMissedRoundIsVisible(session.target(5).name);
          action.doClick(0);
          assertEquals("", message.getText());
          assertFalse(action.isEnabled());
        });
    assertEquals("Saving score…", actions.poll(5, TimeUnit.SECONDS));
    assertEquals("View final results", actions.poll(5, TimeUnit.SECONDS));
    SwingUtilities.invokeAndWait(
        () -> {
          assertEquals("Score saved.", message.getText());
          assertMissedRoundIsVisible(session.target(5).name);
          action.doClick(0);
        });
    assertEquals(2, attempts.get());
    assertNotNull(stored.get());
    assertSame(stored.get(), opened.get());
  }

  private void assertMissedRoundIsVisible(String targetName) {
    RoundResultView reveal = find(view, RoundResultView.class, panel -> panel.isVisible());
    assertNotNull(reveal);
    for (String text :
        new String[] {
          "Actual location: " + targetName, "Your guess: No guess", "Distance: —", "Points: 0"
        }) {
      assertNotNull(find(reveal, JLabel.class, label -> text.equals(label.getText())), text);
    }
  }

  private static <T> T find(Container parent, Class<T> type, Predicate<T> matches) {
    for (Component child : parent.getComponents()) {
      if (type.isInstance(child) && matches.test(type.cast(child))) {
        return type.cast(child);
      }
      if (child instanceof Container) {
        T match = find((Container) child, type, matches);
        if (match != null) {
          return match;
        }
      }
    }
    return null;
  }
}
