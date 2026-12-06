package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;

/** Shared two-column layout for the sign-in and registration screens. */
final class AccountForm extends JPanel {
  private final JPanel fields = new JPanel(new GridBagLayout());
  private int row;

  AccountForm(String title) {
    super(new GridLayout(1, 2));
    CoverPhotoPanel photo = new CoverPhotoPanel();
    photo.setBorder(BorderFactory.createEmptyBorder(30, 30, 36, 30));
    JPanel captions = new JPanel(new GridLayout(0, 1));
    captions.setOpaque(false);
    for (String word : new String[] {"GeoGuessr", "Daily Challenge"}) {
      JLabel heading = new JLabel(word);
      AtlasTheme.heading(heading, 40);
      heading.setForeground(Color.WHITE);
      captions.add(heading);
    }
    photo.add(captions, BorderLayout.SOUTH);
    add(photo);

    JPanel sheet = new JPanel(new GridBagLayout());
    sheet.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
    GridBagConstraints centered = new GridBagConstraints();
    centered.weightx = 1;
    centered.fill = GridBagConstraints.HORIZONTAL;
    sheet.add(fields, centered);
    JScrollPane scroll =
        new JScrollPane(
            sheet,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.setBorder(null);
    scroll.setMinimumSize(new Dimension(0, 0));
    scroll.getVerticalScrollBar().setUnitIncrement(16);
    add(scroll);

    JLabel heading = new JLabel(title);
    AtlasTheme.heading(heading, 30);
    addRow(heading, 0, 12);
  }

  void field(String name, JTextField input) {
    JLabel label = new JLabel(name);
    label.setFont(label.getFont().deriveFont(Font.BOLD));
    label.setLabelFor(input);
    addRow(label, 6, 3);
    addRow(input, 0, 4);
  }

  void actions(JComponent feedback, JButton submit, JButton alternate) {
    addRow(feedback, 3, 3);
    AtlasTheme.primary(submit);
    addRow(submit, 7, 0);
    addRow(alternate, 6, 0);
  }

  private void addRow(JComponent child, int above, int below) {
    GridBagConstraints c = new GridBagConstraints();
    c.gridx = 0;
    c.gridy = row++;
    c.weightx = 1;
    c.fill = GridBagConstraints.HORIZONTAL;
    c.insets = new Insets(above, 0, below, 0);
    fields.add(child, c);
  }
}
