package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.views;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.RoundViewModel;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/**
 * Observes the round view model and displays the result of a guess or timeout.
 */
public class RoundResultView extends JPanel implements PropertyChangeListener {

    private final RoundViewModel viewModel;

    private final JLabel roundLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel targetLabel = new JLabel("");
    private final JLabel guessLabel = new JLabel("");
    private final JLabel distanceLabel = new JLabel("");
    private final JLabel pointsLabel = new JLabel("");
    private final JButton nextButton = new JButton("Next round");

    /** Displays the reveal details alongside the game's map and navigation controls. */
    public RoundResultView(RoundViewModel viewModel) {
        super(new BorderLayout());
        this.viewModel = viewModel;

        JPanel details = new JPanel(new GridLayout(0, 1, 0, 6));
        details.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        details.add(targetLabel);
        details.add(guessLabel);
        details.add(distanceLabel);
        details.add(pointsLabel);
        JPanel content = new JPanel(new BorderLayout());
        content.add(details, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        viewModel.addPropertyChangeListener(this);
    }

    /** Standalone reveal with its own heading and navigation button. */
    public RoundResultView(RoundViewModel viewModel, Runnable onNextRound) {
        this(viewModel);
        roundLabel.setFont(roundLabel.getFont().deriveFont(Font.BOLD, 22f));
        add(roundLabel, BorderLayout.PAGE_START);
        nextButton.addActionListener(e -> onNextRound.run());
        JPanel buttons = new JPanel(new FlowLayout());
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
