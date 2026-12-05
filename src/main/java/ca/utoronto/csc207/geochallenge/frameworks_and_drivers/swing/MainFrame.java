package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing;

import ca.utoronto.csc207.geochallenge.interface_adapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interface_adapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.GameComposition;
import java.util.function.BiFunction;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Font;

/** The single application window that switches focused panels using a {@link CardLayout}. */
public final class MainFrame extends JFrame implements AppNavigator {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final Runnable homeRefresh;
    private final Runnable leaderboardRefresh;
    private final Runnable friendsRefresh;
    private JPanel gameCard;
    private BiFunction<Runnable, Runnable, JPanel> gameFactory = GameComposition::practice;

    /**
     * Temporary constructor retained until full composition root wiring.
     */
    public MainFrame() {
        this(setupPanel(), setupPanel(), setupPanel(), setupPanel(), setupPanel(),
                () -> { }, () -> { }, () -> { });
    }

    /** Creates a navigation-capable frame from the focused account-access panels. */
    public MainFrame(LoginView loginView, RegisterView registerView, HomeView homeView) {
        this(loginView, registerView, homeView, setupPanel(), setupPanel(),
                homeView::refresh, () -> { }, () -> { });
    }

    /** Creates a navigation-capable frame including leaderboard and friends panels. */
    public MainFrame(LoginView loginView, RegisterView registerView, HomeView homeView,
                     LeaderboardView leaderboardView, FriendsView friendsView) {
        this(loginView, registerView, homeView, leaderboardView, friendsView,
                homeView::refresh, leaderboardView::refresh, friendsView::refresh);
    }

    public MainFrame(LoginView login, RegisterView register, HomeView home,
                     LeaderboardView leaderboard, FriendsView friends,
                     BiFunction<Runnable, Runnable, JPanel> gameFactory) {
        this(login, register, home, leaderboard, friends);
        this.gameFactory = gameFactory;
    }

    private MainFrame(JPanel loginView, JPanel registerView, JPanel homeView,
                      JPanel leaderboardView, JPanel friendsView,
                      Runnable homeRefresh, Runnable leaderboardRefresh, Runnable friendsRefresh) {
        super("GeoGuessr Daily Challenge");
        this.homeRefresh = homeRefresh;
        this.leaderboardRefresh = leaderboardRefresh;
        this.friendsRefresh = friendsRefresh;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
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
                gameCard = gameFactory.apply(() -> leaveGame(AppScreen.HOME),
                        () -> leaveGame(AppScreen.LEADERBOARD));
                cards.add(gameCard, AppScreen.GAME.name());
                pack();
            }
            catch (IllegalStateException exception) {
                JOptionPane.showMessageDialog(this,
                        exception.getMessage(),
                        "Challenge unavailable", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
        if (screen == AppScreen.HOME) {
            homeRefresh.run();
        }
        else if (screen == AppScreen.LEADERBOARD) {
            leaderboardRefresh.run();
        }
        else if (screen == AppScreen.FRIENDS) {
            friendsRefresh.run();
        }
        cardLayout.show(cards, screen.name());
    }

    private void leaveGame(AppScreen destination) {
        cards.remove(gameCard);
        gameCard = null;
        show(destination);
    }

    private static JPanel setupPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        JLabel heading = new JLabel("GeoGuessr Daily Challenge", SwingConstants.CENTER);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 26.0f));
        JLabel status = new JLabel(
                "Screens are ready to be wired by the application composition root.",
                SwingConstants.CENTER);

        panel.add(heading, BorderLayout.CENTER);
        panel.add(status, BorderLayout.SOUTH);
        return panel;
    }
}
