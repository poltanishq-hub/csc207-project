package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.FriendsController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel.FriendRow;
import ca.utoronto.csc207.geochallenge.usecases.auth.UserSession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/** Swing panel for searching by exact username, adding friends, and removing friends. */
public final class FriendsView extends JPanel {
  private static final String[] COLUMNS = {"Display Name", "Username"};

  /** Handles player actions originating from this screen. */
  private final FriendsController controller;

  /** Holds the presenter output displayed by this screen. */
  private final FriendsViewModel viewModel;

  /** Supplies the currently signed-in player's identity. */
  private final UserSession userSession;

  /** Opens the destination selected by the player. */
  private final AppNavigator navigator;

  /** Heading displayed above the screen's contents. */
  private final JLabel titleLabel = new JLabel("Friends", SwingConstants.LEFT);

  /** Input for a player's public username. */
  private final JTextField usernameField = new JTextField(18);

  /** Submits a username to add to the current player's friends. */
  private final JButton addFriendButton = new JButton("Add Friend");

  /** Holds the values displayed in the table. */
  private final DefaultTableModel tableModel;

  /** Displays the current rows and tracks the player's selection. */
  private final JTable table;

  /** Displays feedback about the current operation. */
  private final JLabel messageLabel = new JLabel(" ");

  /** Removes the friend selected in the table. */
  private final JButton removeButton = new JButton("Remove Selected");

  /** Opens the leaderboard screen. */
  private final JButton leaderboardButton = new JButton("Leaderboard");

  /** Reloads data for the current screen. */
  private final JButton refreshButton = new JButton("Refresh");

  /** Returns to the home screen. */
  private final JButton homeButton = new JButton("Back to Home");

  /**
   * Builds the signed-in player's Friends screen and binds its request and navigation actions.
   *
   * @param controller controller that handles actions from this screen
   * @param viewModel supplies the presentation state for this screen
   * @param userSession local session that holds the signed-in player's profile
   * @param navigator handles navigation between application screens
   */
  public FriendsView(
      FriendsController controller,
      FriendsViewModel viewModel,
      UserSession userSession,
      AppNavigator navigator) {
    super(new BorderLayout(12, 12));
    this.controller = Objects.requireNonNull(controller, "Controller is required.");
    this.viewModel = Objects.requireNonNull(viewModel, "View model is required.");
    this.userSession = Objects.requireNonNull(userSession, "User session is required.");
    this.navigator = Objects.requireNonNull(navigator, "Navigator is required.");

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
    setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

    titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 20f));

    JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
    addPanel.add(new JLabel("Username:"));
    addPanel.add(usernameField);
    addPanel.add(addFriendButton);

    JPanel topPanel = new JPanel(new BorderLayout(8, 8));
    topPanel.add(titleLabel, BorderLayout.WEST);
    topPanel.add(addPanel, BorderLayout.EAST);
    add(topPanel, BorderLayout.NORTH);

    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    table.setRowHeight(24);

    JPanel centerPanel = new JPanel(new BorderLayout(6, 6));
    centerPanel.add(new JScrollPane(table), BorderLayout.CENTER);
    centerPanel.add(messageLabel, BorderLayout.SOUTH);
    add(centerPanel, BorderLayout.CENTER);

    JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    bottomPanel.add(removeButton);
    bottomPanel.add(refreshButton);
    bottomPanel.add(leaderboardButton);
    bottomPanel.add(homeButton);
    add(bottomPanel, BorderLayout.SOUTH);

    removeButton.setEnabled(false);
  }

  private void bindActions() {
    addFriendButton.addActionListener(e -> submitAddFriend());
    usernameField.addActionListener(e -> submitAddFriend());
    removeButton.addActionListener(e -> submitRemoveSelected());
    refreshButton.addActionListener(e -> refresh());
    leaderboardButton.addActionListener(e -> navigator.show(AppScreen.LEADERBOARD));
    homeButton.addActionListener(e -> navigator.show(AppScreen.HOME));

    table
        .getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) {
                removeButton.setEnabled(table.getSelectedRow() >= 0);
              }
            });
  }

  /** Loads the authenticated player's friend list whenever this screen is shown. */
  public void refresh() {
    final UUID userId = currentUserId();
    setBusy(true);
    messageLabel.setForeground(Color.DARK_GRAY);
    messageLabel.setText("Loading friends...");

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.loadFriends(userId);
        return null;
      }

      @Override
      protected void done() {
        setBusy(false);
      }
    }.execute();
  }

  private void submitAddFriend() {
    final UUID userId = currentUserId();
    final String targetUsername = usernameField.getText();
    setBusy(true);
    messageLabel.setForeground(Color.DARK_GRAY);
    messageLabel.setText("Adding friend...");

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.addFriend(userId, targetUsername);
        return null;
      }

      @Override
      protected void done() {
        setBusy(false);
        if (viewModel.getErrorMessage().isEmpty()) {
          usernameField.setText("");
        }
      }
    }.execute();
  }

  private void submitRemoveSelected() {
    int rowIndex = table.getSelectedRow();
    List<FriendRow> rows = viewModel.getFriends();
    if (rowIndex < 0 || rowIndex >= rows.size()) {
      return;
    }

    final UUID userId = currentUserId();
    final UUID friendId = rows.get(rowIndex).getUserId();
    setBusy(true);
    messageLabel.setForeground(Color.DARK_GRAY);
    messageLabel.setText("Removing friend...");

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.removeFriend(userId, friendId);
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
    for (FriendRow row : viewModel.getFriends()) {
      tableModel.addRow(new Object[] {row.getDisplayName(), "@" + row.getUsername()});
    }
    removeButton.setEnabled(table.getSelectedRow() >= 0);

    if (!viewModel.getErrorMessage().isEmpty()) {
      messageLabel.setForeground(new Color(170, 0, 0));
      messageLabel.setText(viewModel.getErrorMessage());
    } else if (!viewModel.getStatusMessage().isEmpty()) {
      messageLabel.setForeground(new Color(0, 110, 0));
      messageLabel.setText(viewModel.getStatusMessage());
    } else if (!viewModel.getEmptyMessage().isEmpty()) {
      messageLabel.setForeground(Color.DARK_GRAY);
      messageLabel.setText(viewModel.getEmptyMessage());
    } else {
      messageLabel.setForeground(Color.DARK_GRAY);
      messageLabel.setText(viewModel.getFriends().size() + " friend(s).");
    }
  }

  private UUID currentUserId() {
    return userSession.currentUser().map(PlayerProfile::getUserId).orElse(null);
  }

  private void setBusy(boolean busy) {
    usernameField.setEnabled(!busy);
    addFriendButton.setEnabled(!busy);
    refreshButton.setEnabled(!busy);
    removeButton.setEnabled(!busy && table.getSelectedRow() >= 0);
  }
}
