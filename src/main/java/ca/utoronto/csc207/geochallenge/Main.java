package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.JavaHttpTransport;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.SupabaseAuthGateway;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.SupabaseConfiguration;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.SupabaseFriendshipRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.SupabaseLeaderboardRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.SupabaseRestClient;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.SupabaseResultRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.SupabaseSessionStore;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.AtlasTheme;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.FriendsView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.HomeView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.LeaderboardView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.LoginView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.MainFrame;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.RegisterView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.AuthController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.FriendsController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.LeaderboardController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.DelegatingAppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.AuthPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.FriendsPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.LeaderboardPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LoginViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RegisterViewModel;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthGateway;
import ca.utoronto.csc207.geochallenge.usecases.auth.LoginInteractor;
import ca.utoronto.csc207.geochallenge.usecases.auth.LogoutInteractor;
import ca.utoronto.csc207.geochallenge.usecases.auth.RegisterInteractor;
import ca.utoronto.csc207.geochallenge.usecases.auth.UserSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ResultRepository;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendshipRepository;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsInteractor;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.GetLeaderboardInteractor;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.LeaderboardRepository;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.function.Consumer;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Application entry point and composition root. */
public final class Main {
  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

  private Main() {
    // Utility class; do not instantiate.
  }

  /**
   * Starts the desktop application and connects its screens to their use cases.
   *
   * @param args command-line arguments, currently unused
   */
  public static void main(String[] args) {
    SwingUtilities.invokeLater(
        () -> {
          AtlasTheme.install();
          try {
            MainFrame mainFrame = createMainFrame();
            mainFrame.setVisible(true);
          } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(
                null,
                "The application is not configured. Set SUPABASE_URL and "
                    + "SUPABASE_PUBLISHABLE_KEY, then restart.\n\n"
                    + "See .env.example for the expected variable names.",
                "Configuration required",
                JOptionPane.ERROR_MESSAGE);
          }
        });
  }

  @FunctionalInterface
  interface GameFactory {
    JPanel create(DailyGameSession session, Runnable home, Consumer<LocalDate> leaderboard);
  }

  /** Creates and connects every outer implementation needed by the application flows. */
  static MainFrame createMainFrame() {
    SupabaseConfiguration configuration = SupabaseConfiguration.fromEnvironment();
    HttpTransport httpTransport =
        new JavaHttpTransport(HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
    SupabaseSessionStore sessionStore = new SupabaseSessionStore();
    SupabaseRestClient restClient =
        new SupabaseRestClient(configuration, httpTransport, sessionStore);

    AuthGateway authGateway = new SupabaseAuthGateway(configuration, httpTransport, sessionStore);

    ResultRepository resultRepository = new SupabaseResultRepository(restClient);
    FriendshipRepository friendshipRepository = new SupabaseFriendshipRepository(restClient);
    LeaderboardRepository leaderboardRepository =
        new SupabaseLeaderboardRepository(restClient, friendshipRepository);

    return createMainFrame(
        authGateway,
        resultRepository,
        friendshipRepository,
        leaderboardRepository,
        Clock.systemDefaultZone(),
        GameComposition::create);
  }

  static MainFrame createMainFrame(
      AuthGateway authGateway,
      ResultRepository resultRepository,
      FriendshipRepository friendshipRepository,
      LeaderboardRepository leaderboardRepository,
      Clock clock,
      GameFactory games) {
    UserSession userSession = new InMemoryUserSession();
    DelegatingAppNavigator navigator = new DelegatingAppNavigator();

    LoginViewModel loginViewModel = new LoginViewModel();
    RegisterViewModel registerViewModel = new RegisterViewModel();
    AuthPresenter authPresenter = new AuthPresenter(loginViewModel, registerViewModel, navigator);
    AuthController authController =
        new AuthController(
            new RegisterInteractor(
                authGateway, userSession, authPresenter.registerOutputBoundary()),
            new LoginInteractor(authGateway, userSession, authPresenter.loginOutputBoundary()),
            new LogoutInteractor(authGateway, userSession, authPresenter.logoutOutputBoundary()));

    LeaderboardViewModel leaderboardViewModel = new LeaderboardViewModel();
    LeaderboardPresenter leaderboardPresenter = new LeaderboardPresenter(leaderboardViewModel);
    LeaderboardController leaderboardController =
        new LeaderboardController(
            new GetLeaderboardInteractor(leaderboardRepository, leaderboardPresenter));

    FriendsViewModel friendsViewModel = new FriendsViewModel();
    FriendsPresenter friendsPresenter = new FriendsPresenter(friendsViewModel);
    FriendsController friendsController =
        new FriendsController(new ManageFriendsInteractor(friendshipRepository, friendsPresenter));

    LoginView loginView = new LoginView(authController, navigator, loginViewModel);
    RegisterView registerView = new RegisterView(authController, navigator, registerViewModel);
    HomeView homeView =
        new HomeView(
            authController,
            userSession,
            clock,
            () -> navigator.show(AppScreen.GAME),
            navigator,
            (player, date) -> resultRepository.resultFor(player, date).isPresent());
    LeaderboardView leaderboardView =
        new LeaderboardView(
            leaderboardController, leaderboardViewModel, userSession, navigator, clock);
    FriendsView friendsView =
        new FriendsView(friendsController, friendsViewModel, userSession, navigator);

    MainFrame mainFrame =
        new MainFrame(
            loginView,
            registerView,
            homeView,
            leaderboardView,
            friendsView,
            (home, leaderboard) ->
                games.create(
                    new DailyGameSession(
                        userSession.currentUser().orElseThrow().getUserId(),
                        clock,
                        resultRepository),
                    home,
                    leaderboard));
    navigator.setDelegate(mainFrame);
    return mainFrame;
  }
}
