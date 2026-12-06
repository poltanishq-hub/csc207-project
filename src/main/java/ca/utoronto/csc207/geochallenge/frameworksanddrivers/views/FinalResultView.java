package ca.utoronto.csc207.geochallenge.frameworksanddrivers.views;

import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.AtlasTheme;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.ScoreCellRenderer;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.ResultViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * The final summary screen (total score and five-row breakdown). Displays what is in the
 * ResultViewModel and forwards button clicks.
 */
public class FinalResultView extends JPanel implements PropertyChangeListener {
  /** Holds the presenter output displayed by this screen. */
  private final ResultViewModel viewModel;

  /** Heading displayed above the screen's contents. */
  private final JLabel titleLabel = new JLabel("Daily Challenge Results", SwingConstants.CENTER);

  /** Displays the player's total points and maximum daily score. */
  private final JLabel totalLabel = new JLabel("", SwingConstants.CENTER);

  /** Displays feedback about the current operation. */
  private final JLabel messageLabel = new JLabel("", SwingConstants.CENTER);

  /** Holds the values displayed in the table. */
  private final DefaultTableModel tableModel;

  /**
   * Opens comparisons for the day on which this result was scored.
   *
   * @param viewModel supplies the presentation state for this screen
   * @param challengeDate date that identifies the daily challenge
   * @param onLeaderboard action that opens the leaderboard for the completed challenge date
   * @param onHome action that returns to the home screen
   */
  public FinalResultView(
      ResultViewModel viewModel,
      LocalDate challengeDate,
      Consumer<LocalDate> onLeaderboard,
      Runnable onHome) {
    this(viewModel, () -> onLeaderboard.accept(challengeDate), onHome);
  }

  /**
   * Displays the completed challenge and forwards navigation actions.
   *
   * @param viewModel the data to display
   * @param onLeaderboard what to do when "Leaderboard" is clicked (the app wiring decides)
   * @param onHome what to do when "Home" is clicked
   */
  public FinalResultView(ResultViewModel viewModel, Runnable onLeaderboard, Runnable onHome) {
    this.viewModel = viewModel;
    this.viewModel.addPropertyChangeListener(this); // informs of data change

    // At the top of the screen (title and total)
    AtlasTheme.page(this);
    titleLabel.setHorizontalAlignment(SwingConstants.LEADING);
    totalLabel.setHorizontalAlignment(SwingConstants.LEADING);
    messageLabel.setHorizontalAlignment(SwingConstants.LEADING);
    titleLabel.setForeground(Color.WHITE);
    titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));
    AtlasTheme.heading(totalLabel, 42);
    totalLabel.setForeground(Color.WHITE);
    messageLabel.setForeground(Color.WHITE);

    JPanel topPanel = new JPanel(new BorderLayout());
    topPanel.setBackground(AtlasTheme.INK);
    topPanel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
    topPanel.add(titleLabel, BorderLayout.NORTH);
    topPanel.add(totalLabel, BorderLayout.CENTER);
    topPanel.add(messageLabel, BorderLayout.SOUTH);

    // Middle of the screen (table of final results of all the rounds)
    String[] columns = {"Round", "Target", "Your guess", "Distance", "Points"};
    // Overriding isCellEditable so the player cannot type into the table.
    tableModel =
        new DefaultTableModel(columns, 0) {
          @Override
          public boolean isCellEditable(int row, int column) {
            return false;
          }
        };

    final JTable table = new JTable(tableModel);

    // Bottom of the screen (buttons for leaderboard, home)
    JButton leaderboardButton = new JButton("Leaderboard");
    JButton homeButton = new JButton("Home");
    leaderboardButton.addActionListener(e -> onLeaderboard.run());
    homeButton.addActionListener(e -> onHome.run());

    AtlasTheme.primary(leaderboardButton);
    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
    buttonPanel.add(leaderboardButton);
    buttonPanel.add(homeButton);

    // Combining the layout
    setLayout(new BorderLayout(12, 14));
    add(topPanel, BorderLayout.NORTH);
    table.getColumnModel().getColumn(0).setPreferredWidth(55);
    table.getColumnModel().getColumn(1).setPreferredWidth(230);
    table.getColumnModel().getColumn(2).setPreferredWidth(130);
    table.getColumnModel().getColumn(4).setCellRenderer(new ScoreCellRenderer(5000));
    add(AtlasTheme.tablePane(table), BorderLayout.CENTER);
    add(buttonPanel, BorderLayout.SOUTH);
  }

  /** Called when the View Model fires a change. */
  @Override
  public void propertyChange(PropertyChangeEvent evt) {
    if (ResultViewModel.RESULT_CHANGED.equals(evt.getPropertyName())) {
      // Swing components must only be changed on the Event Dispatch Thread.
      // invokeLater makes sure refresh() runs there, even if the data
      // was loaded on a background thread.
      SwingUtilities.invokeLater(this::refresh);
    }
  }

  /** Copies everything from View Model onto the screen. */
  private void refresh() {
    titleLabel.setText("Daily Challenge Results  " + viewModel.getDate());
    if (viewModel.getTotalScore().isEmpty()) {
      totalLabel.setText("");
    } else {
      totalLabel.setText(viewModel.getTotalScore() + " / " + viewModel.getMaxScore());
    }

    messageLabel.setText(viewModel.getMessage());

    // Clear the old rows, then add a row for each round.
    tableModel.setRowCount(0);
    for (ResultViewModel.RoundRow row : viewModel.getRows()) {
      tableModel.addRow(
          new Object[] {
            row.getRoundNumber(),
            row.getTargetName(),
            row.getGuess(),
            row.getDistance(),
            row.getPoints()
          });
    }
  }
}
