package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.AuthController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RegisterViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

/** Swing account-registration panel. */
public final class RegisterView extends JPanel {
  /** Handles player actions originating from this screen. */
  private final AuthController controller;

  /** Opens the destination selected by the player. */
  private final AppNavigator navigator;

  /** Holds the presenter output displayed by this screen. */
  private final RegisterViewModel viewModel;

  /** Input for a player's public username. */
  private final JTextField usernameField = new JTextField(24);

  /** Input for the name displayed to other players. */
  private final JTextField displayNameField = new JTextField(24);

  /** Input for the email address used to authenticate. */
  private final JTextField emailField = new JTextField(24);

  /** Input for the player's password. */
  private final JPasswordField passwordField = new JPasswordField(24);

  /** Submits the new account details. */
  private final JButton registerButton = new JButton("Create account");

  /** Returns to the sign-in form. */
  private final JButton loginButton = new JButton("Back to log in");

  /** Displays registration errors and field-specific guidance. */
  private final JTextArea errorMessage = new JTextArea();

  /**
   * Builds the account registration form and binds its field feedback.
   *
   * @param controller controller that handles actions from this screen
   * @param navigator handles navigation between application screens
   * @param viewModel supplies the presentation state for this screen
   */
  public RegisterView(
      AuthController controller, AppNavigator navigator, RegisterViewModel viewModel) {
    super(new BorderLayout());
    this.controller = Objects.requireNonNull(controller, "Controller is required.");
    this.navigator = Objects.requireNonNull(navigator, "Navigator is required.");
    this.viewModel = Objects.requireNonNull(viewModel, "View model is required.");

    buildLayout();
    bindActions();
    viewModel.addPropertyChangeListener(event -> refreshFromViewModel());
    refreshFromViewModel();
  }

  private void buildLayout() {
    setBorder(BorderFactory.createEmptyBorder(24, 160, 24, 160));

    final JPanel form = new JPanel(new GridBagLayout());
    GridBagConstraints constraints = new GridBagConstraints();
    constraints.insets = new Insets(5, 6, 5, 6);
    constraints.fill = GridBagConstraints.HORIZONTAL;
    constraints.weightx = 1.0;

    addRow(form, constraints, 0, "Username", usernameField);
    addRow(form, constraints, 1, "Display name", displayNameField);
    addRow(form, constraints, 2, "Email", emailField);
    addRow(form, constraints, 3, "Password", passwordField);

    errorMessage.setEditable(false);
    errorMessage.setFocusable(false);
    errorMessage.setBorder(BorderFactory.createEmptyBorder());
    errorMessage.setOpaque(false);
    errorMessage.setLineWrap(true);
    errorMessage.setWrapStyleWord(true);
    errorMessage.setFont(UIManager.getFont("Label.font"));
    errorMessage.setForeground(new Color(170, 0, 0));
    errorMessage.getAccessibleContext().setAccessibleName("Registration feedback");
    constraints.gridx = 0;
    constraints.gridy = 4;
    constraints.gridwidth = 2;
    form.add(errorMessage, constraints);

    JPanel actions = new JPanel(new GridLayout(2, 1, 6, 6));
    actions.add(registerButton);
    actions.add(loginButton);
    constraints.gridy = 5;
    form.add(actions, constraints);

    add(form, BorderLayout.CENTER);
  }

  private static void addRow(
      JPanel panel,
      GridBagConstraints constraints,
      int row,
      String labelText,
      java.awt.Component field) {
    constraints.gridy = row;
    constraints.gridx = 0;
    constraints.gridwidth = 1;
    constraints.weightx = 0.0;
    panel.add(new JLabel(labelText), constraints);
    constraints.gridx = 1;
    constraints.weightx = 1.0;
    panel.add(field, constraints);
  }

  private void bindActions() {
    registerButton.addActionListener(event -> submitRegistration());
    loginButton.addActionListener(event -> navigator.show(AppScreen.LOGIN));
  }

  private void submitRegistration() {
    final String username = usernameField.getText();
    final String displayName = displayNameField.getText();
    final String email = emailField.getText();
    final char[] password = passwordField.getPassword();
    passwordField.setText("");
    setBusy(true);

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.register(username, displayName, email, password);
        return null;
      }

      @Override
      protected void done() {
        setBusy(false);
      }
    }.execute();
  }

  private void setBusy(boolean busy) {
    usernameField.setEnabled(!busy);
    displayNameField.setEnabled(!busy);
    emailField.setEnabled(!busy);
    passwordField.setEnabled(!busy);
    registerButton.setEnabled(!busy);
    loginButton.setEnabled(!busy);
  }

  private void refreshFromViewModel() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refreshFromViewModel);
      return;
    }
    final String message = viewModel.getErrorMessage();
    errorMessage.setText(message);
    errorMessage.setVisible(!message.isBlank());
  }
}
