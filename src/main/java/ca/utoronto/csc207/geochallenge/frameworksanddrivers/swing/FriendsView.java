package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.FriendsController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel.FriendRow;
import ca.utoronto.csc207.geochallenge.usecases.auth.UserSession;
import ca.utoronto.csc207.geochallenge.usecases.friends.FriendsList;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.HierarchyEvent;
import java.util.ArrayList;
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
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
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

  private final JPanel requestRows = new JPanel(new GridLayout(0, 1));
  private final JScrollPane requestPane = new JScrollPane(requestRows);
  private final Timer poll = new Timer(5000, e -> refresh(true));
  private List<FriendRow> displayed = List.of();
  private List<FriendsList.Request> displayedRequests = List.of();
  private UUID displayedUser;
  private final List<JButton> requestButtons = new ArrayList<>();
  private boolean busy;
  private boolean polling;
  private Runnable afterPoll;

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
    addHierarchyListener(
        event -> {
          if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
            if (isShowing()) {
              poll.start();
            } else {
              poll.stop();
            }
          }
        });
  }

  private void buildLayout() {
    AtlasTheme.page(this);

    AtlasTheme.heading(titleLabel, 34);
    AtlasTheme.primary(addFriendButton);

    JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    JLabel username = new JLabel("Username");
    username.setLabelFor(usernameField);
    addPanel.add(username);
    addPanel.add(usernameField);
    addPanel.add(addFriendButton);

    JPanel topPanel = new JPanel(new BorderLayout(8, 8));
    topPanel.add(titleLabel, BorderLayout.WEST);
    topPanel.add(homeButton, BorderLayout.EAST);
    topPanel.add(addPanel, BorderLayout.SOUTH);
    add(topPanel, BorderLayout.NORTH);

    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    requestRows.setBackground(Color.WHITE);
    requestPane.setBorder(BorderFactory.createLineBorder(AtlasTheme.LINE));

    JPanel centerPanel = new JPanel(new BorderLayout(6, 6));
    requestPane.setVisible(false);
    centerPanel.add(requestPane, BorderLayout.NORTH);
    centerPanel.add(AtlasTheme.tablePane(table), BorderLayout.CENTER);
    centerPanel.add(messageLabel, BorderLayout.SOUTH);
    add(centerPanel, BorderLayout.CENTER);

    JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    bottomPanel.add(removeButton);
    bottomPanel.add(refreshButton);
    bottomPanel.add(leaderboardButton);

    add(bottomPanel, BorderLayout.SOUTH);

    removeButton.setEnabled(false);
  }

  private void bindActions() {
    addFriendButton.addActionListener(e -> submitAddFriend());
    usernameField.addActionListener(e -> submitAddFriend());
    usernameField
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {
              @Override
              public void insertUpdate(DocumentEvent event) {
                updateAddButton();
              }

              @Override
              public void removeUpdate(DocumentEvent event) {
                updateAddButton();
              }

              @Override
              public void changedUpdate(DocumentEvent event) {
                updateAddButton();
              }
            });
    removeButton.addActionListener(e -> submitRemoveSelected());
    refreshButton.addActionListener(e -> refresh());
    leaderboardButton.addActionListener(e -> navigator.show(AppScreen.LEADERBOARD));
    homeButton.addActionListener(e -> navigator.show(AppScreen.HOME));

    table
        .getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) {
                removeButton.setEnabled(!busy && table.getSelectedRow() >= 0);
              }
            });
  }

  /** Loads the authenticated player's friend list whenever this screen is shown. */
  public void refresh() {
    refresh(false);
  }

  private void refresh(boolean quiet) {
    UUID user = currentUserId();
    if (!Objects.equals(displayedUser, user)) {
      displayedUser = user;
      displayed = List.of();
      displayedRequests = List.of();
      afterPoll = null;
      tableModel.setRowCount(0);
      requestButtons.clear();
      requestRows.removeAll();
      requestPane.setVisible(false);
      usernameField.setText("");
      messageLabel.setText("Loading friends...");
    }
    if (!busy) {
      start(user, () -> controller.loadFriends(user), false, quiet);
    }
  }

  private void submitAddFriend() {
    if (!addFriendButton.isEnabled()) {
      return;
    }
    UUID user = currentUserId();
    String username = usernameField.getText();
    run(user, () -> controller.addFriend(user, username), true);
  }

  private void submitRemoveSelected() {
    int index = table.getSelectedRow();
    if (index >= 0 && index < displayed.size()) {
      UUID user = currentUserId();
      UUID other = displayed.get(index).getUserId();
      run(user, () -> controller.removeFriend(user, other), false);
    }
  }

  private void run(UUID user, Runnable operation, boolean clearUsername) {
    if (!Objects.equals(user, currentUserId())) {
      return;
    }
    if (polling && afterPoll == null) {
      afterPoll = () -> run(user, operation, clearUsername);
      setControlsEnabled(false);
    } else if (!busy) {
      start(user, operation, clearUsername, false);
    }
  }

  private void start(UUID user, Runnable operation, boolean clearUsername, boolean quiet) {
    busy = true;
    polling = quiet;
    if (!quiet) {
      setControlsEnabled(false);
    }
    String submitted = usernameField.getText();
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        operation.run();
        return null;
      }

      @Override
      protected void done() {
        busy = false;
        polling = false;
        final Runnable next = afterPoll;
        afterPoll = null;
        setControlsEnabled(true);
        if (!Objects.equals(user, currentUserId())) {
          if (isShowing()) {
            refresh();
          }
          return;
        }
        refreshFromViewModel();
        if (clearUsername
            && viewModel.getErrorMessage().isEmpty()
            && usernameField.getText().equals(submitted)) {
          usernameField.setText("");
        }
        if (next != null) {
          next.run();
        }
      }
    }.execute();
  }

  private void renderRequests() {
    requestButtons.clear();
    requestRows.removeAll();
    UUID user = displayedUser;
    displayedRequests = viewModel.getRequests();
    updateAddButton();
    for (FriendsList.Request request : displayedRequests) {
      JPanel row = new JPanel(new BorderLayout());
      row.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 8));
      row.setBackground(Color.WHITE);
      PlayerProfile other = request.getOtherPlayer();
      JLabel name = new JLabel(other.getDisplayName() + "  @" + other.getUsername());
      name.putClientProperty("html.disable", Boolean.TRUE);
      row.add(name, BorderLayout.CENTER);
      JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
      actions.setOpaque(false);
      if (request.isIncoming()) {
        JButton accept = new JButton("Accept");
        AtlasTheme.primary(accept);
        accept.addActionListener(
            e -> run(user, () -> controller.acceptRequest(user, request.getId()), false));
        requestButtons.add(accept);
        actions.add(accept);
      }
      JButton dismiss = new JButton(request.isIncoming() ? "Reject" : "Cancel");
      dismiss.addActionListener(
          e -> run(user, () -> controller.dismissRequest(user, request.getId()), false));
      requestButtons.add(dismiss);
      actions.add(dismiss);
      row.add(actions, BorderLayout.EAST);
      requestRows.add(row);
    }
    requestPane.setPreferredSize(
        new Dimension(0, Math.min(140, requestRows.getPreferredSize().height + 4)));
    requestPane.setVisible(requestRows.getComponentCount() > 0);
    requestRows.revalidate();
    requestRows.repaint();
  }

  private void refreshFromViewModel() {
    if (viewModel.getErrorMessage().isEmpty()) {
      int index = table.getSelectedRow();
      UUID selected = index >= 0 ? displayed.get(index).getUserId() : null;
      displayed = viewModel.getFriends();
      tableModel.setRowCount(0);
      for (FriendRow row : displayed) {
        tableModel.addRow(new Object[] {row.getDisplayName(), "@" + row.getUsername()});
        if (row.getUserId().equals(selected)) {
          int last = tableModel.getRowCount() - 1;
          table.setRowSelectionInterval(last, last);
        }
      }
      renderRequests();
    }

    if (!viewModel.getErrorMessage().isEmpty()) {
      messageLabel.setForeground(AtlasTheme.ERROR);
      messageLabel.setText(viewModel.getErrorMessage());
    } else if (!viewModel.getStatusMessage().isEmpty()) {
      messageLabel.setForeground(AtlasTheme.GREEN);
      messageLabel.setText(viewModel.getStatusMessage());
    } else if (!viewModel.getEmptyMessage().isEmpty()) {
      messageLabel.setForeground(AtlasTheme.MUTED);
      messageLabel.setText(viewModel.getEmptyMessage());
    } else {
      messageLabel.setForeground(AtlasTheme.MUTED);
      messageLabel.setText(viewModel.getFriends().size() + " friend(s).");
    }
  }

  private UUID currentUserId() {
    return userSession.currentUser().map(PlayerProfile::getUserId).orElse(null);
  }

  private void updateAddButton() {
    String name = usernameField.getText().trim();
    boolean pending =
        displayedRequests.stream()
            .anyMatch(request -> request.getOtherPlayer().getUsername().equalsIgnoreCase(name));
    boolean friends = displayed.stream().anyMatch(row -> row.getUsername().equalsIgnoreCase(name));
    addFriendButton.setEnabled((!busy || (polling && afterPoll == null)) && !pending && !friends);
  }

  private void setControlsEnabled(boolean enabled) {
    for (JButton button : requestButtons) {
      button.setEnabled(enabled);
    }
    updateAddButton();
    refreshButton.setEnabled(enabled);
    removeButton.setEnabled(enabled && table.getSelectedRow() >= 0);
  }
}
