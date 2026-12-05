package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.AuthController;
import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiPredicate;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class HomePlayTest {
  @Test
  void greetingShowsTheCurrentPlayersUsernameEvenWhenDisplayNamesMatch() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          InMemoryUserSession session = new InMemoryUserSession();
          HomeView home =
              new HomeView(
                  new AuthController(input -> {}, input -> {}, () -> {}),
                  session,
                  Clock.systemUTC(),
                  () -> {});
          session.start(new PlayerProfile(UUID.randomUUID(), "alex42", "Alex"));
          home.refresh();
          assertTrue(showsMessage(home, "Welcome, Alex! (@alex42)"));

          session.start(new PlayerProfile(UUID.randomUUID(), "alex99", "Alex"));
          home.refresh();
          assertTrue(showsMessage(home, "Welcome, Alex! (@alex99)"));
          assertFalse(showsMessage(home, "Welcome, Alex! (@alex42)"));

          session.clear();
          home.refresh();
          assertTrue(showsMessage(home, "Welcome!"));
        });
  }

  @Test
  void playStartsTheChallengeOnlyWhenClicked() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          InMemoryUserSession session = new InMemoryUserSession();
          session.start(new PlayerProfile(UUID.randomUUID(), "traveler", "Traveler"));
          AtomicInteger launches = new AtomicInteger();
          HomeView home =
              new HomeView(
                  new AuthController(input -> {}, input -> {}, () -> {}),
                  session,
                  Clock.systemUTC(),
                  launches::incrementAndGet);

          JButton play = findPrimaryButton(home);
          assertNotNull(play);
          assertEquals(0, launches.get());
          play.doClick(0);
          assertEquals(1, launches.get());
        });
  }

  @Test
  void homeShowsCompletedStatusOnFirstVisitWhenTodaysResultAlreadyExists() throws Exception {
    HomeView home = onEdt(() -> home(UUID.randomUUID(), (id, date) -> true, new AtomicInteger()));
    JButton action = onEdt(() -> findPrimaryButton(home));
    awaitReady(action);
    onEdt(
        () -> {
          assertTrue(showsMessage(home, "Today's challenge is complete."));
          assertEquals("View today's results", action.getText());
          return null;
        });
  }

  @Test
  void returningHomeAfterCompletionChangesPlayToViewResults() throws Exception {
    UUID player = UUID.randomUUID();
    AtomicBoolean completed = new AtomicBoolean();
    AtomicInteger launches = new AtomicInteger();
    HomeView home =
        onEdt(
            () ->
                home(
                    player,
                    (id, date) -> {
                      assertFalse(SwingUtilities.isEventDispatchThread());
                      assertEquals(player, id);
                      assertEquals(LocalDate.of(2026, 12, 4), date);
                      return completed.get();
                    },
                    launches));

    JButton action = onEdt(() -> findPrimaryButton(home));
    awaitReady(action);
    onEdt(
        () -> {
          assertTrue(showsMessage(home, "Today's challenge is incomplete."));
          assertEquals("Play today's challenge", action.getText());
          completed.set(true);
          home.refresh();
          return null;
        });
    awaitReady(action);
    onEdt(
        () -> {
          assertTrue(showsMessage(home, "Today's challenge is complete."));
          assertEquals("View today's results", action.getText());
          assertEquals(0, launches.get());
          action.doClick(0);
          assertEquals(1, launches.get());
          return null;
        });
  }

  @Test
  void failedLookupCanBeRetriedWithoutLaunchingTheGame() throws Exception {
    AtomicInteger attempts = new AtomicInteger();
    AtomicInteger launches = new AtomicInteger();
    HomeView home =
        onEdt(
            () ->
                home(
                    UUID.randomUUID(),
                    (id, date) -> {
                      if (attempts.getAndIncrement() == 0) {
                        throw new IllegalStateException("Offline");
                      }
                      return true;
                    },
                    launches));
    JButton action = onEdt(() -> findPrimaryButton(home));
    awaitReady(action);
    onEdt(
        () -> {
          assertEquals("Retry status check", action.getText());
          action.doClick(0);
          return null;
        });
    awaitReady(action);
    assertEquals("View today's results", onEdt(action::getText));
    assertEquals(0, launches.get());
    assertEquals(2, attempts.get());
  }

  private static HomeView home(
      UUID player, BiPredicate<UUID, LocalDate> lookup, AtomicInteger launches) {
    InMemoryUserSession session = new InMemoryUserSession();
    session.start(new PlayerProfile(player, "traveler", "Traveler"));
    Clock clock = Clock.fixed(Instant.parse("2026-12-05T02:00:00Z"), ZoneOffset.UTC);
    return new HomeView(
        new AuthController(input -> {}, input -> {}, () -> {}),
        session,
        clock,
        launches::incrementAndGet,
        null,
        lookup);
  }

  private static void awaitReady(JButton button) throws Exception {
    CompletableFuture<Void> ready = new CompletableFuture<>();
    onEdt(
        () -> {
          if (button.isEnabled()) {
            ready.complete(null);
          } else {
            button.addPropertyChangeListener(
                "enabled",
                e -> {
                  if (button.isEnabled()) {
                    ready.complete(null);
                  }
                });
          }
          return null;
        });
    ready.get(5, TimeUnit.SECONDS);
  }

  private static <T> T onEdt(Callable<T> task) throws Exception {
    FutureTask<T> future = new FutureTask<>(task);
    SwingUtilities.invokeAndWait(future);
    return future.get();
  }

  private static JButton findPrimaryButton(Container parent) {
    for (Component child : parent.getComponents()) {
      if (child instanceof JButton) {
        return (JButton) child;
      }
      if (child instanceof Container) {
        JButton found = findPrimaryButton((Container) child);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static boolean showsMessage(Container parent, String text) {
    for (Component child : parent.getComponents()) {
      if (child instanceof JLabel && child.isVisible() && text.equals(((JLabel) child).getText())) {
        return true;
      }
      if (child instanceof Container
          && child.isVisible()
          && showsMessage((Container) child, text)) {
        return true;
      }
    }
    return false;
  }
}
