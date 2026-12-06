package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.AuthController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LoginViewModel;
import java.awt.BorderLayout;
import java.util.Objects;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Swing login panel. It forwards user actions to the controller and displays view-model state. */
public final class LoginView extends JPanel {
  /** Handles player actions originating from this screen. */
  private final AuthController controller;

  /** Opens the destination selected by the player. */
  private final AppNavigator navigator;

  /** Holds the presenter output displayed by this screen. */
  private final LoginViewModel viewModel;

  /** Input for the email address used to authenticate. */
  private final JTextField emailField = new JTextField(24);

  /** Input for the player's password. */
  private final JPasswordField passwordField = new JPasswordField(24);

  /** Submits the credentials entered on the sign-in form. */
  private final JButton loginButton = new JButton("Log in");

  /** Opens the new-account form. */
  private final JButton registerButton = new JButton("Create an account");

  /** Displays sign-in feedback from the presenter. */
  private final JLabel errorLabel = new JLabel(" ");

  /**
   * Builds the sign-in form and binds it to the controller and login feedback.
   *
   * @param controller controller that handles actions from this screen
   * @param navigator handles navigation between application screens
   * @param viewModel supplies the presentation state for this screen
   */
  public LoginView(AuthController controller, AppNavigator navigator, LoginViewModel viewModel) {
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
    AccountForm form = new AccountForm("Welcome back");
    form.field("Email", emailField);
    form.field("Password", passwordField);
    errorLabel.setForeground(AtlasTheme.ERROR);
    form.actions(errorLabel, loginButton, registerButton);
    add(form, BorderLayout.CENTER);
  }

  private void bindActions() {
    loginButton.addActionListener(event -> submitLogin());
    passwordField.addActionListener(event -> loginButton.doClick(0));
    registerButton.addActionListener(event -> navigator.show(AppScreen.REGISTER));
  }

  private void submitLogin() {
    final String email = emailField.getText();
    final char[] password = passwordField.getPassword();
    passwordField.setText("");
    setBusy(true);

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.login(email, password);
        return null;
      }

      @Override
      protected void done() {
        setBusy(false);
      }
    }.execute();
  }

  private void setBusy(boolean busy) {
    emailField.setEnabled(!busy);
    passwordField.setEnabled(!busy);
    loginButton.setEnabled(!busy);
    registerButton.setEnabled(!busy);
  }

  private void refreshFromViewModel() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refreshFromViewModel);
      return;
    }
    String message = viewModel.getErrorMessage();
    errorLabel.setText(message.isEmpty() ? " " : message);
  }
}
