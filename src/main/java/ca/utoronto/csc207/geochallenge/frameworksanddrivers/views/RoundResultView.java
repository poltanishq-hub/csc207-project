package ca.utoronto.csc207.geochallenge.frameworksanddrivers.views;

import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.AtlasTheme;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Observes the round view model and displays the result of a guess or timeout. */
public class RoundResultView extends JPanel implements PropertyChangeListener {

  /** Holds the presenter output displayed by this screen. */
  private final RoundViewModel viewModel;

  /** Displays the round number in the standalone reveal. */
  private final JLabel roundLabel = new JLabel("", SwingConstants.CENTER);

  /** Displays the revealed target name. */
  private final JLabel targetLabel = new JLabel("");

  /** Displays the player's coordinates or missed-guess text. */
  private final JLabel guessLabel = new JLabel("");

  /** Displays the distance from the player's guess to the image. */
  private final JLabel distanceLabel = new JLabel("");

  /** Displays the score awarded for the round. */
  private final JLabel pointsLabel = new JLabel("");

  /** Invokes the standalone reveal's continuation action. */
  private final JButton nextButton = new JButton("Next round");

  /**
   * Displays the reveal details alongside the game's map and navigation controls.
   *
   * @param viewModel supplies the presentation state for this screen
   */
  public RoundResultView(RoundViewModel viewModel) {
    super(new BorderLayout());
    this.viewModel = viewModel;

    setBackground(Color.WHITE);
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AtlasTheme.LINE),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)));
    JPanel details = new JPanel(new GridLayout(0, 1, 0, 7));
    details.setOpaque(false);
    AtlasTheme.heading(pointsLabel, 28);
    pointsLabel.setForeground(AtlasTheme.GREEN);
    details.add(pointsLabel);
    details.add(targetLabel);
    details.add(guessLabel);
    details.add(distanceLabel);
    JPanel content = new JPanel(new BorderLayout());
    content.setOpaque(false);
    content.add(details, BorderLayout.NORTH);
    add(content, BorderLayout.CENTER);
    viewModel.addPropertyChangeListener(this);
  }

  /**
   * Standalone reveal with its own heading and navigation button.
   *
   * @param viewModel supplies the presentation state for this screen
   * @param onNextRound action invoked when the player continues from the standalone reveal
   */
  public RoundResultView(RoundViewModel viewModel, Runnable onNextRound) {
    this(viewModel);
    AtlasTheme.heading(roundLabel, 30);
    AtlasTheme.primary(nextButton);
    add(roundLabel, BorderLayout.PAGE_START);
    nextButton.addActionListener(e -> onNextRound.run());
    JPanel buttons = new JPanel(new FlowLayout());
    buttons.setOpaque(false);
    buttons.add(nextButton);
    add(buttons, BorderLayout.SOUTH);
  }

  /** Called automatically when the view model fires a change. */
  @Override
  public void propertyChange(PropertyChangeEvent evt) {
    if (RoundViewModel.ROUND_CHANGED.equals(evt.getPropertyName())) {
      // Swing components must only be changed on the Event Dispatch Thread.
      if (SwingUtilities.isEventDispatchThread()) {
        refresh();
      } else {
        SwingUtilities.invokeLater(this::refresh);
      }
    }
  }

  /** Copies everything from the view model onto the screen. */
  private void refresh() {
    roundLabel.setText(viewModel.getRoundLabel());
    targetLabel.setText("Actual location: " + viewModel.getTargetName());
    guessLabel.setText("Your guess: " + viewModel.getGuess());
    distanceLabel.setText("Distance: " + viewModel.getDistance());
    pointsLabel.setText("Points: " + viewModel.getPoints());
    nextButton.setText(viewModel.getNextButtonText());
  }
}
