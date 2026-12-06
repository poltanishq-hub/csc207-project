package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.LeaderboardController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel.LeaderboardRow;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel.RoundDetail;
import ca.utoronto.csc207.geochallenge.usecases.auth.UserSession;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.LeaderboardScope;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Swing panel displaying the global and friends daily leaderboards, including per-round scores and
 * total scores.
 */
public final class LeaderboardView extends JPanel {
  private static final ZoneId CHALLENGE_ZONE = ZoneId.of("America/Toronto");
  private static final String[] COLUMNS = {
    "Rank", "Player", "R1", "R2", "R3", "R4", "R5", "Total", "Time"
  };

  /** Handles player actions originating from this screen. */
  private final LeaderboardController controller;

  /** Holds the presenter output displayed by this screen. */
  private final LeaderboardViewModel viewModel;

  /** Supplies the currently signed-in player's identity. */
  private final UserSession userSession;

  /** Opens the destination selected by the player. */
  private final AppNavigator navigator;

  /** Supplies the current date for daily challenge lookups. */
  private final Clock clock;

  /** Challenge date used to query the leaderboard. */
  private LocalDate selectedDate;

  /** Determines whether to show global or friends-only scores. */
  private LeaderboardScope selectedScope = LeaderboardScope.GLOBAL;

  /** Heading displayed above the screen's contents. */
  private final JLabel titleLabel = new JLabel("Daily Leaderboard", SwingConstants.LEFT);

  /** Displays the selected challenge date. */
  private final JLabel dateLabel = new JLabel("", SwingConstants.CENTER);

  /** Selects the preceding challenge date. */
  private final JButton prevDayButton = new JButton("<");

  /** Selects today's challenge date. */
  private final JButton todayButton = new JButton("Today");

  /** Selects the following challenge date. */
  private final JButton nextDayButton = new JButton(">");

  /** Selects the global rankings. */
  private final JButton globalButton = new JButton("Global");

  /** Selects the friends-only rankings. */
  private final JButton friendsButton = new JButton("Friends");

  /** Holds the values displayed in the table. */
  private final DefaultTableModel tableModel;

  /** Displays the current rows and tracks the player's selection. */
  private final JTable table;

  /** Displays loading, completion, or error feedback. */
  private final JLabel statusLabel = new JLabel(" ");

  /** Displays the round breakdown for the selected player. */
  private final JLabel roundDetailLabel =
      new JLabel("Select a player row to view round distances.");

  private final JPanel roundDetailsPanel = new JPanel(new GridLayout(0, 3, 8, 4));

  /** Reloads data for the current screen. */
  private final JButton refreshButton = new JButton("Refresh");

  /** Opens friend management from the leaderboard. */
  private final JButton manageFriendsButton = new JButton("Manage Friends");

  /** Returns to the home screen. */
  private final JButton homeButton = new JButton("Back to Home");

  /**
   * Builds the rankings screen with scope selection and friend-list navigation.
   *
   * @param controller controller that handles actions from this screen
   * @param viewModel supplies the presentation state for this screen
   * @param userSession local session that holds the signed-in player's profile
   * @param navigator handles navigation between application screens
   * @param clock clock used to determine the current challenge date
   */
  public LeaderboardView(
      LeaderboardController controller,
      LeaderboardViewModel viewModel,
      UserSession userSession,
      AppNavigator navigator,
      Clock clock) {
    super(new BorderLayout(12, 12));
    this.controller = Objects.requireNonNull(controller, "Controller is required.");
    this.viewModel = Objects.requireNonNull(viewModel, "View model is required.");
    this.userSession = Objects.requireNonNull(userSession, "User session is required.");
    this.navigator = Objects.requireNonNull(navigator, "Navigator is required.");
    this.clock = Objects.requireNonNull(clock, "Clock is required.");
    this.selectedDate = today();

    this.tableModel =
        new DefaultTableModel(COLUMNS, 0) {
          @Override
          public boolean isCellEditable(int row, int column) {
            return false;
          }
        };
    this.table = new JTable(tableModel);

    buildLayout();
    bindActions();
    this.viewModel.addPropertyChangeListener(event -> refreshFromViewModel());
  }

  private void buildLayout() {
    AtlasTheme.page(this);

    AtlasTheme.heading(titleLabel, 34);

    JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    datePanel.add(prevDayButton);
    datePanel.add(dateLabel);
    datePanel.add(nextDayButton);
    datePanel.add(todayButton);

    JPanel scopePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
    scopePanel.add(globalButton);
    scopePanel.add(friendsButton);

    JPanel headerControls = new JPanel(new BorderLayout(8, 8));
    headerControls.add(titleLabel, BorderLayout.WEST);
    headerControls.add(homeButton, BorderLayout.EAST);
    JPanel filters = new JPanel(new BorderLayout());
    filters.add(datePanel, BorderLayout.WEST);
    filters.add(scopePanel, BorderLayout.EAST);
    headerControls.add(filters, BorderLayout.SOUTH);
    prevDayButton.getAccessibleContext().setAccessibleName("Previous challenge date");
    nextDayButton.getAccessibleContext().setAccessibleName("Next challenge date");

    add(headerControls, BorderLayout.NORTH);

    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

    table.getColumnModel().getColumn(0).setPreferredWidth(45);
    table.getColumnModel().getColumn(1).setPreferredWidth(180);
    for (int col = 2; col <= 6; col++) {
      table.getColumnModel().getColumn(col).setPreferredWidth(55);
    }
    table.getColumnModel().getColumn(7).setPreferredWidth(76);
    table.getColumnModel().getColumn(7).setCellRenderer(new ScoreCellRenderer(25000));
    table.getColumnModel().getColumn(8).setPreferredWidth(80);

    JPanel centerPanel = new JPanel(new BorderLayout(6, 6));
    centerPanel.add(AtlasTheme.tablePane(table), BorderLayout.CENTER);

    JPanel infoPanel = new JPanel(new BorderLayout(4, 4));
    infoPanel.add(statusLabel, BorderLayout.NORTH);
    roundDetailLabel.setFont(roundDetailLabel.getFont().deriveFont(Font.PLAIN, 12f));
    infoPanel.add(roundDetailLabel, BorderLayout.CENTER);
    infoPanel.add(roundDetailsPanel, BorderLayout.SOUTH);
    roundDetailsPanel.setVisible(false);
    centerPanel.add(infoPanel, BorderLayout.SOUTH);

    add(centerPanel, BorderLayout.CENTER);

    JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    bottomPanel.add(refreshButton);
    bottomPanel.add(manageFriendsButton);

    add(bottomPanel, BorderLayout.SOUTH);

    updateHeaderState();
  }

  private void bindActions() {
    prevDayButton.addActionListener(
        e -> {
          selectedDate = selectedDate.minusDays(1);
          loadCurrentLeaderboard();
        });
    nextDayButton.addActionListener(
        e -> {
          LocalDate maxDate = today();
          if (selectedDate.isBefore(maxDate)) {
            selectedDate = selectedDate.plusDays(1);
            loadCurrentLeaderboard();
          }
        });
    todayButton.addActionListener(
        e -> {
          selectedDate = today();
          loadCurrentLeaderboard();
        });

    globalButton.addActionListener(
        e -> {
          selectedScope = LeaderboardScope.GLOBAL;
          loadCurrentLeaderboard();
        });
    friendsButton.addActionListener(
        e -> {
          selectedScope = LeaderboardScope.FRIENDS;
          loadCurrentLeaderboard();
        });

    refreshButton.addActionListener(e -> loadCurrentLeaderboard());
    manageFriendsButton.addActionListener(e -> navigator.show(AppScreen.FRIENDS));
    homeButton.addActionListener(e -> navigator.show(AppScreen.HOME));

    table
        .getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) {
                updateSelectedRoundDetails();
              }
            });
  }

  /** Refreshes the leaderboard for today whenever this screen is displayed. */
  public void refresh() {
    refresh(today());
  }

  /**
   * Opens the rankings for the challenge being reviewed.
   *
   * @param challengeDate date that identifies the daily challenge
   */
  public void refresh(LocalDate challengeDate) {
    selectedDate = Objects.requireNonNull(challengeDate);
    loadCurrentLeaderboard();
  }

  private void loadCurrentLeaderboard() {
    updateHeaderState();
    setBusy(true);
    statusLabel.setForeground(AtlasTheme.MUTED);
    statusLabel.setText("Loading leaderboard...");
    roundDetailsPanel.setVisible(false);
    roundDetailLabel.setText("Select a player row to view round distances.");

    final UUID userId = userSession.currentUser().map(PlayerProfile::getUserId).orElse(null);
    final LocalDate dateToLoad = selectedDate;
    final LeaderboardScope scopeToLoad = selectedScope;

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.loadLeaderboard(userId, dateToLoad, scopeToLoad);
        return null;
      }

      @Override
      protected void done() {
        setBusy(false);
      }
    }.execute();
  }

  private void refreshFromViewModel() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refreshFromViewModel);
      return;
    }

    tableModel.setRowCount(0);
    for (LeaderboardRow row : viewModel.getRows()) {
      String playerLabel =
          row.getDisplayName()
              + " (@"
              + row.getUsername()
              + ")"
              + (row.isCurrentUser() ? " [You]" : "");
      List<Integer> scores = row.getRoundScores();
      tableModel.addRow(
          new Object[] {
            row.getRank(),
            playerLabel,
            scoreAt(scores, 0),
            scoreAt(scores, 1),
            scoreAt(scores, 2),
            scoreAt(scores, 3),
            scoreAt(scores, 4),
            row.getTotalScore(),
            row.getCompletedTime()
          });
    }

    if (!viewModel.getErrorMessage().isEmpty()) {
      statusLabel.setForeground(AtlasTheme.ERROR);
      statusLabel.setText(viewModel.getErrorMessage());
    } else if (!viewModel.getEmptyMessage().isEmpty()) {
      statusLabel.setForeground(AtlasTheme.MUTED);
      statusLabel.setText(viewModel.getEmptyMessage());
    } else {
      statusLabel.setForeground(AtlasTheme.MUTED);
      statusLabel.setText("Showing " + viewModel.getRows().size() + " ranked player(s).");
    }
  }

  private void updateSelectedRoundDetails() {
    int selectedRowIndex = table.getSelectedRow();
    List<LeaderboardRow> rows = viewModel.getRows();
    if (selectedRowIndex < 0 || selectedRowIndex >= rows.size()) {
      roundDetailsPanel.setVisible(false);
      roundDetailLabel.setText("Select a player row to view round distances.");
      return;
    }

    LeaderboardRow row = rows.get(selectedRowIndex);
    roundDetailLabel.putClientProperty("html.disable", Boolean.TRUE);
    roundDetailLabel.setText(row.getDisplayName());
    roundDetailsPanel.removeAll();
    for (RoundDetail detail : row.getRoundDetails()) {
      JLabel score =
          new JLabel(
              "R"
                  + detail.getRoundNumber()
                  + ": "
                  + detail.getScore()
                  + " pts ("
                  + detail.getDistanceText()
                  + ")");
      score.setOpaque(true);
      score.setBackground(Color.WHITE);
      score.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
      roundDetailsPanel.add(score);
    }
    roundDetailsPanel.setVisible(roundDetailsPanel.getComponentCount() > 0);
    roundDetailsPanel.revalidate();
    roundDetailsPanel.repaint();
  }

  private void updateHeaderState() {
    dateLabel.setText("Date: " + selectedDate);
    highlightScope(globalButton, selectedScope == LeaderboardScope.GLOBAL);
    highlightScope(friendsButton, selectedScope == LeaderboardScope.FRIENDS);
    nextDayButton.setEnabled(selectedDate.isBefore(today()));
    globalButton.setEnabled(selectedScope != LeaderboardScope.GLOBAL);
    friendsButton.setEnabled(selectedScope != LeaderboardScope.FRIENDS);
  }

  private static void highlightScope(JButton button, boolean selected) {
    button.putClientProperty(
        "FlatLaf.style",
        selected
            ? "disabledBackground: #d5e8db; disabledText: #174f42; disabledBorderColor: #8ab19e"
            : null);
  }

  private void setBusy(boolean busy) {
    refreshButton.setEnabled(!busy);
    prevDayButton.setEnabled(!busy);
    todayButton.setEnabled(!busy);
    nextDayButton.setEnabled(!busy && selectedDate.isBefore(today()));
    if (busy) {
      globalButton.setEnabled(false);
      friendsButton.setEnabled(false);
    } else {
      updateHeaderState();
    }
  }

  private LocalDate today() {
    return LocalDate.now(clock.withZone(CHALLENGE_ZONE));
  }

  private static String scoreAt(List<Integer> scores, int index) {
    return index < scores.size() ? String.valueOf(scores.get(index)) : "-";
  }
}
