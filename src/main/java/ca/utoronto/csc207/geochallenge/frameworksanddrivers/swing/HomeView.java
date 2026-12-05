package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.AuthController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.usecases.auth.UserSession;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.BiPredicate;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

/** Swing home panel for the authenticated player. */
public final class HomeView extends JPanel {
  private static final ZoneId CHALLENGE_ZONE = ZoneId.of("America/Toronto");

  /** Handles player actions originating from this screen. */
  private final AuthController controller;

  /** Supplies the currently signed-in player's identity. */
  private final UserSession userSession;

  /** Supplies the current date for daily challenge lookups. */
  private final Clock clock;

  /** Opens the destination selected by the player. */
  private final AppNavigator navigator;

  /** Looks up whether the player has finished the selected daily challenge. */
  private final BiPredicate<UUID, LocalDate> hasCompleted;

  /** Loads the player's daily completion status in the background. */
  private SwingWorker<Boolean, Void> statusWorker;

  /** Challenge date currently shown on the home screen. */
  private LocalDate displayedDate;

  /** Indicates that the play button should retry the completion lookup. */
  private boolean retryStatus;

  /** Greets the signed-in player. */
  private final JLabel welcomeLabel = new JLabel();

  /** Displays the selected challenge date. */
  private final JLabel dateLabel = new JLabel();

  /** Displays whether the current daily challenge is complete. */
  private final JLabel completionLabel = new JLabel();

  /** Displays loading, completion, or error feedback. */
  private final JLabel statusLabel = new JLabel(" ");

  /** Opens the daily challenge or its saved results. */
  private final JButton playButton = new JButton("Play today's challenge");

  /** Opens the leaderboard screen. */
  private final JButton leaderboardButton = new JButton("Leaderboards");

  /** Opens the player's friends list. */
  private final JButton friendsButton = new JButton("Friends");

  /** Ends the current player's session. */
  private final JButton logoutButton = new JButton("Log out");

  /**
   * Builds a home screen with a play action for the signed-in player.
   *
   * @param controller controller that handles actions from this screen
   * @param userSession local session that holds the signed-in player's profile
   * @param clock clock used to determine the current challenge date
   * @param playChallenge action invoked when the player opens today's challenge
   */
  public HomeView(
      AuthController controller, UserSession userSession, Clock clock, Runnable playChallenge) {
    this(controller, userSession, clock, playChallenge, null);
  }

  /**
   * Builds a home screen with play and navigation actions.
   *
   * @param controller controller that handles actions from this screen
   * @param userSession local session that holds the signed-in player's profile
   * @param clock clock used to determine the current challenge date
   * @param playChallenge action invoked when the player opens today's challenge
   * @param navigator handles navigation between application screens
   */
  public HomeView(
      AuthController controller,
      UserSession userSession,
      Clock clock,
      Runnable playChallenge,
      AppNavigator navigator) {
    this(controller, userSession, clock, playChallenge, navigator, null);
  }

  /**
   * Builds a home screen that can check whether the player has completed today's challenge.
   *
   * @param controller controller that handles actions from this screen
   * @param userSession local session that holds the signed-in player's profile
   * @param clock clock used to determine the current challenge date
   * @param playChallenge action invoked when the player opens today's challenge
   * @param navigator handles navigation between application screens
   * @param hasCompleted lookup for whether a player has finished the challenge on a given date
   */
  public HomeView(
      AuthController controller,
      UserSession userSession,
      Clock clock,
      Runnable playChallenge,
      AppNavigator navigator,
      BiPredicate<UUID, LocalDate> hasCompleted) {
    super(new BorderLayout(12, 12));
    this.controller = Objects.requireNonNull(controller, "Controller is required.");
    this.userSession = Objects.requireNonNull(userSession, "User session is required.");
    this.clock = Objects.requireNonNull(clock, "Clock is required.");
    this.navigator = navigator;
    this.hasCompleted = hasCompleted;

    buildLayout();
    bindActions(Objects.requireNonNull(playChallenge, "Play challenge action is required."));
    refresh();
  }

  private void buildLayout() {
    setBorder(BorderFactory.createEmptyBorder(32, 48, 32, 48));
    JPanel information = new JPanel(new GridLayout(3, 1, 6, 6));
    information.add(welcomeLabel);
    information.add(dateLabel);
    information.add(completionLabel);
    add(information, BorderLayout.NORTH);

    JPanel actions = new JPanel(new GridLayout(4, 1, 8, 8));
    actions.add(playButton);
    actions.add(leaderboardButton);
    actions.add(friendsButton);
    actions.add(logoutButton);
    add(actions, BorderLayout.CENTER);
    add(statusLabel, BorderLayout.SOUTH);
  }

  private void bindActions(Runnable playChallenge) {
    playButton.addActionListener(
        event -> {
          if (retryStatus || !today().equals(displayedDate)) {
            refresh();
          } else {
            playChallenge.run();
          }
        });
    leaderboardButton.addActionListener(
        event -> {
          if (navigator != null) {
            navigator.show(AppScreen.LEADERBOARD);
          } else {
            showPendingMessage("Leaderboards");
          }
        });
    friendsButton.addActionListener(
        event -> {
          if (navigator != null) {
            navigator.show(AppScreen.FRIENDS);
          } else {
            showPendingMessage("Friends");
          }
        });
    logoutButton.addActionListener(event -> submitLogout());
  }

  private LocalDate today() {
    return LocalDate.now(clock.withZone(CHALLENGE_ZONE));
  }

  /** Refreshes the active player's completion status whenever Home is displayed. */
  public void refresh() {
    if (statusWorker != null) {
      statusWorker.cancel(true);
    }
    Optional<PlayerProfile> profile = userSession.currentUser();
    welcomeLabel.setText(
        profile
            .map(value -> "Welcome, " + value.getDisplayName() + "! (@" + value.getUsername() + ")")
            .orElse("Welcome!"));
    LocalDate challengeDate = today();
    displayedDate = challengeDate;
    dateLabel.setText("Today's challenge: " + challengeDate);
    statusLabel.setText(" ");
    retryStatus = false;
    playButton.setText("Play today's challenge");
    completionLabel.setText(" ");
    playButton.setEnabled(profile.isPresent());
    if (profile.isEmpty() || hasCompleted == null) {
      return;
    }

    UUID player = profile.get().getUserId();
    playButton.setEnabled(false);
    completionLabel.setText("Checking today's challenge…");
    statusWorker =
        new SwingWorker<>() {
          @Override
          protected Boolean doInBackground() {
            return hasCompleted.test(player, challengeDate);
          }

          @Override
          protected void done() {
            if (this != statusWorker
                || isCancelled()
                || userSession
                    .currentUser()
                    .map(PlayerProfile::getUserId)
                    .filter(player::equals)
                    .isEmpty()) {
              return;
            }
            if (!today().equals(challengeDate)) {
              refresh();
              return;
            }
            try {
              boolean completed = get();
              completionLabel.setText(
                  completed
                      ? "Today's challenge is complete."
                      : "Today's challenge is incomplete.");
              if (completed) {
                playButton.setText("View today's results");
              }
            } catch (ExecutionException failure) {
              showStatusFailure();
            } catch (InterruptedException interrupted) {
              Thread.currentThread().interrupt();
              showStatusFailure();
            }
            playButton.setEnabled(true);
          }
        };
    statusWorker.execute();
  }

  private void showStatusFailure() {
    completionLabel.setText("Could not check today's challenge.");
    playButton.setText("Retry status check");
    retryStatus = true;
  }

  private void showPendingMessage(String feature) {
    statusLabel.setText(feature + " will be available soon.");
  }

  private void submitLogout() {
    setLogoutBusy(true);
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.logout();
        return null;
      }

      @Override
      protected void done() {
        setLogoutBusy(false);
      }
    }.execute();
  }

  private void setLogoutBusy(boolean busy) {
    logoutButton.setEnabled(!busy);
  }
}
