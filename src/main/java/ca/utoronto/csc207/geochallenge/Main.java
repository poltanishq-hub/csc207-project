package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.JavaHttpTransport;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.SupabaseAuthGateway;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.SupabaseConfiguration;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.SupabaseFriendshipRepository;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.SupabaseLeaderboardRepository;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.SupabaseRestClient;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.SupabaseResultRepository;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.SupabaseSessionStore;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.FriendsView;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.HomeView;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.LeaderboardView;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.LoginView;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.MainFrame;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.RegisterView;
import ca.utoronto.csc207.geochallenge.interface_adapters.controllers.AuthController;
import ca.utoronto.csc207.geochallenge.interface_adapters.controllers.FriendsController;
import ca.utoronto.csc207.geochallenge.interface_adapters.controllers.LeaderboardController;
import ca.utoronto.csc207.geochallenge.interface_adapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interface_adapters.navigation.DelegatingAppNavigator;
import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.AuthPresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.FriendsPresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.LeaderboardPresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LoginViewModel;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.RegisterViewModel;
import ca.utoronto.csc207.geochallenge.use_cases.auth.AuthGateway;
import ca.utoronto.csc207.geochallenge.use_cases.auth.LoginInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.auth.LogoutInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.auth.RegisterInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.auth.UserSession;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.ResultRepository;
import ca.utoronto.csc207.geochallenge.use_cases.friends.FriendshipRepository;
import ca.utoronto.csc207.geochallenge.use_cases.friends.ManageFriendsInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.GetLeaderboardInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.LeaderboardRepository;

import ca.utoronto.csc207.geochallenge.use_cases.challenge.DailyGameSession;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.function.Consumer;
import javax.swing.JPanel;

/** Application entry point and composition root. */
public final class Main {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private Main() {
        // Utility class; do not instantiate.
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                MainFrame mainFrame = createMainFrame();
                mainFrame.setVisible(true);
            }
            catch (IllegalArgumentException exception) {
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

    /** Creates and connects every outer implementation needed by the application flows. */
    static MainFrame createMainFrame() {
        SupabaseConfiguration configuration = SupabaseConfiguration.fromEnvironment();
        HttpTransport httpTransport = new JavaHttpTransport(HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build());
        SupabaseSessionStore sessionStore = new SupabaseSessionStore();
        SupabaseRestClient restClient = new SupabaseRestClient(configuration, httpTransport, sessionStore);

        AuthGateway authGateway = new SupabaseAuthGateway(configuration, httpTransport, sessionStore);

        ResultRepository resultRepository = new SupabaseResultRepository(restClient);
        FriendshipRepository friendshipRepository = new SupabaseFriendshipRepository(restClient);
        LeaderboardRepository leaderboardRepository =
                new SupabaseLeaderboardRepository(restClient, friendshipRepository);

        return createMainFrame(authGateway, resultRepository, friendshipRepository, leaderboardRepository,
                Clock.systemDefaultZone(), GameComposition::create);
    }

    @FunctionalInterface
    interface GameFactory {
        JPanel create(DailyGameSession session, Runnable home, Consumer<LocalDate> leaderboard);
    }

    static MainFrame createMainFrame(AuthGateway authGateway, ResultRepository resultRepository,
                                     FriendshipRepository friendshipRepository, LeaderboardRepository leaderboardRepository,
                                     Clock clock, GameFactory games) {
        UserSession userSession = new InMemoryUserSession();
        DelegatingAppNavigator navigator = new DelegatingAppNavigator();

        LoginViewModel loginViewModel = new LoginViewModel();
        RegisterViewModel registerViewModel = new RegisterViewModel();
        AuthPresenter authPresenter = new AuthPresenter(loginViewModel, registerViewModel, navigator);
        AuthController authController = new AuthController(
                new RegisterInteractor(authGateway, userSession, authPresenter.registerOutputBoundary()),
                new LoginInteractor(authGateway, userSession, authPresenter.loginOutputBoundary()),
                new LogoutInteractor(authGateway, userSession, authPresenter.logoutOutputBoundary()));

        LeaderboardViewModel leaderboardViewModel = new LeaderboardViewModel();
        LeaderboardPresenter leaderboardPresenter = new LeaderboardPresenter(leaderboardViewModel);
        LeaderboardController leaderboardController = new LeaderboardController(
                new GetLeaderboardInteractor(leaderboardRepository, leaderboardPresenter));

        FriendsViewModel friendsViewModel = new FriendsViewModel();
        FriendsPresenter friendsPresenter = new FriendsPresenter(friendsViewModel);
        FriendsController friendsController = new FriendsController(
                new ManageFriendsInteractor(friendshipRepository, friendsPresenter));

        LoginView loginView = new LoginView(authController, navigator, loginViewModel);
        RegisterView registerView = new RegisterView(authController, navigator, registerViewModel);
        HomeView homeView = new HomeView(authController, userSession, clock,
                () -> navigator.show(AppScreen.GAME), navigator,
                (player, date) -> resultRepository.resultFor(player, date).isPresent());
        LeaderboardView leaderboardView = new LeaderboardView(
                leaderboardController, leaderboardViewModel, userSession, navigator, clock);
        FriendsView friendsView = new FriendsView(
                friendsController, friendsViewModel, userSession, navigator);

        MainFrame mainFrame = new MainFrame(
                loginView, registerView, homeView, leaderboardView, friendsView,
                (home, leaderboard) -> games.create(new DailyGameSession(
                        userSession.currentUser().orElseThrow().getUserId(), clock, resultRepository), home, leaderboard));
        navigator.setDelegate(mainFrame);
        return mainFrame;
    }
}
