package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.GameComposition;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.time.LocalDate;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** The single application window that switches focused panels using a {@link CardLayout}. */
public final class MainFrame extends JFrame implements AppNavigator {
  /** Chooses the visible panel in the card container. */
  private final CardLayout cardLayout = new CardLayout();

  /** Contains the panels managed by the card layout. */
  private final JPanel cards = new JPanel(cardLayout);

  /** Refreshes completion status when the home screen opens. */
  private final Runnable homeRefresh;

  /** Loads rankings when the leaderboard opens. */
  private final Runnable leaderboardRefresh;

  /** Loads rankings for the date of a completed game. */
  private final Consumer<LocalDate> resultLeaderboardRefresh;

  /** Reloads friendships when the Friends screen opens. */
  private final Runnable friendsRefresh;

  /** Panel for the active game, removed when the player leaves. */
  private JPanel gameCard;

  /** Creates the game panel and binds its navigation callbacks. */
  private BiFunction<Runnable, Consumer<LocalDate>, JPanel> gameFactory = GameComposition::practice;

  /** Temporary constructor retained until full composition root wiring. */
  public MainFrame() {
    this(
        setupPanel(),
        setupPanel(),
        setupPanel(),
        setupPanel(),
        setupPanel(),
        () -> {},
        () -> {},
        date -> {},
        () -> {});
  }

  /**
   * Creates a navigation-capable frame from the focused account-access panels.
   *
   * @param loginView panel for signing in
   * @param registerView panel for creating an account
   * @param homeView panel shown after successful authentication
   */
  public MainFrame(LoginView loginView, RegisterView registerView, HomeView homeView) {
    this(
        loginView,
        registerView,
        homeView,
        setupPanel(),
        setupPanel(),
        homeView::refresh,
        () -> {},
        date -> {},
        () -> {});
  }

  /**
   * Creates a navigation-capable frame including leaderboard and friends panels.
   *
   * @param loginView panel for signing in
   * @param registerView panel for creating an account
   * @param homeView panel shown after successful authentication
   * @param leaderboardView panel for comparing daily scores
   * @param friendsView panel for managing the current player's friends
   */
  public MainFrame(
      LoginView loginView,
      RegisterView registerView,
      HomeView homeView,
      LeaderboardView leaderboardView,
      FriendsView friendsView) {
    this(
        loginView,
        registerView,
        homeView,
        leaderboardView,
        friendsView,
        homeView::refresh,
        leaderboardView::refresh,
        leaderboardView::refresh,
        friendsView::refresh);
  }

  /**
   * Builds the application window and registers the factory for opening a game.
   *
   * @param login panel for signing in
   * @param register panel for creating an account
   * @param home home panel for the signed-in player
   * @param leaderboard rankings panel
   * @param friends panel that manages the current player’s friendships
   * @param gameFactory builds a game panel with home and leaderboard navigation callbacks
   */
  public MainFrame(
      LoginView login,
      RegisterView register,
      HomeView home,
      LeaderboardView leaderboard,
      FriendsView friends,
      BiFunction<Runnable, Consumer<LocalDate>, JPanel> gameFactory) {
    this(login, register, home, leaderboard, friends);
    this.gameFactory = gameFactory;
  }

  private MainFrame(
      JPanel loginView,
      JPanel registerView,
      JPanel homeView,
      JPanel leaderboardView,
      JPanel friendsView,
      Runnable homeRefresh,
      Runnable leaderboardRefresh,
      Consumer<LocalDate> resultLeaderboardRefresh,
      Runnable friendsRefresh) {
    super("GeoGuessr Daily Challenge");
    this.homeRefresh = homeRefresh;
    this.leaderboardRefresh = leaderboardRefresh;
    this.resultLeaderboardRefresh = resultLeaderboardRefresh;
    this.friendsRefresh = friendsRefresh;

    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    Dimension available =
        GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
    setMinimumSize(new Dimension(Math.min(780, available.width), Math.min(560, available.height)));
    setSize(Math.min(1040, available.width), Math.min(700, available.height));
    setLocationRelativeTo(null);

    cards.add(loginView, AppScreen.LOGIN.name());
    cards.add(registerView, AppScreen.REGISTER.name());
    cards.add(homeView, AppScreen.HOME.name());
    cards.add(leaderboardView, AppScreen.LEADERBOARD.name());
    cards.add(friendsView, AppScreen.FRIENDS.name());
    setContentPane(cards);
    show(AppScreen.LOGIN);
  }

  @Override
  public void show(AppScreen screen) {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(() -> show(screen));
      return;
    }
    if (screen == AppScreen.GAME && gameCard == null) {
      try {
        gameCard = gameFactory.apply(() -> leaveGame(AppScreen.HOME), this::openResultLeaderboard);
        cards.add(gameCard, AppScreen.GAME.name());
      } catch (IllegalStateException exception) {
        JOptionPane.showMessageDialog(
            this, exception.getMessage(), "Challenge unavailable", JOptionPane.ERROR_MESSAGE);
        return;
      }
    }
    if (screen == AppScreen.HOME) {
      homeRefresh.run();
    } else if (screen == AppScreen.LEADERBOARD) {
      leaderboardRefresh.run();
    } else if (screen == AppScreen.FRIENDS) {
      friendsRefresh.run();
    }
    cardLayout.show(cards, screen.name());
  }

  private void leaveGame(AppScreen destination) {
    removeGameCard();
    show(destination);
  }

  private void openResultLeaderboard(LocalDate date) {
    removeGameCard();
    resultLeaderboardRefresh.accept(date);
    cardLayout.show(cards, AppScreen.LEADERBOARD.name());
  }

  private void removeGameCard() {
    cards.remove(gameCard);
    gameCard = null;
  }

  private static JPanel setupPanel() {
    JPanel panel = new JPanel(new BorderLayout(12, 12));
    panel.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

    JLabel heading = new JLabel("GeoGuessr Daily Challenge", SwingConstants.CENTER);
    AtlasTheme.heading(heading, 32);
    JLabel status =
        new JLabel(
            "Screens are ready to be wired by the application composition root.",
            SwingConstants.CENTER);

    panel.add(heading, BorderLayout.CENTER);
    panel.add(status, BorderLayout.SOUTH);
    return panel;
  }
}
